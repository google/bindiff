// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     https://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.google.security.zynamics.bindiff.graph;

import com.google.security.zynamics.bindiff.enums.ELayoutOrientation;
import com.google.security.zynamics.bindiff.enums.EOrthogonalLayoutStyle;
import com.google.security.zynamics.bindiff.graph.settings.GraphLayoutSettings;
import com.google.security.zynamics.zylib.types.common.ICancelableCommand;
import com.yworks.yfiles.geometry.RectD;
import com.yworks.yfiles.graph.LayoutUtilities;
import com.yworks.yfiles.layout.ILayoutAlgorithm;
import com.yworks.yfiles.layout.LayoutGraphAdapter;
import com.yworks.yfiles.layout.LayoutOrientation;
import com.yworks.yfiles.layout.circular.CircularLayout;
import com.yworks.yfiles.layout.circular.PartitionStyle;
import com.yworks.yfiles.layout.circular.PartitioningPolicy;
import com.yworks.yfiles.layout.graph.LayoutAbortController;
import com.yworks.yfiles.layout.hierarchical.HierarchicalLayout;
import com.yworks.yfiles.layout.hierarchical.RoutingStyle;
import com.yworks.yfiles.layout.hierarchical.RoutingStyleDescriptor;
import com.yworks.yfiles.layout.orthogonal.OrthogonalLayout;
import com.yworks.yfiles.layout.orthogonal.TreeSubstructureStyle;
import com.yworks.yfiles.view.IAnimation;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** A single layout request. Only the detached calculation may run outside the EDT. */
final class SwingGraphLayout implements ICancelableCommand {
  private final Map<SwingGraphView, Long> revisions = new IdentityHashMap<>();
  private final List<LayoutGraphAdapter> adapters = new ArrayList<>();
  private final ILayoutAlgorithm algorithm;
  private LayoutGraphAdapter combined;
  private final LayoutAbortController abort = new LayoutAbortController();
  private boolean complete;

  SwingGraphLayout(
      Collection<SwingGraphView> panes, List<SwingGraphView> targets, ILayoutAlgorithm algorithm) {
    this(panes, targets, algorithm, null);
  }

  SwingGraphLayout(
      Collection<SwingGraphView> panes,
      List<SwingGraphView> targets,
      ILayoutAlgorithm algorithm,
      SwingGraphView linkedCombined) {
    SwingGraphView.requireEdt();
    this.algorithm = algorithm;
    for (var pane : panes) {
      revisions.put(pane, pane.layoutRevision());
    }
    for (var target : targets) {
      var graph = target.canvas.getGraph();
      if (graph.getNodes().size() != 0) {
        var adapter = new LayoutGraphAdapter(graph);
        adapter.setCopyingStylesEnabled(true);
        adapter.initialize();
        if (target == linkedCombined && algorithm instanceof HierarchicalLayout) {
          combined = adapter;
          CombinedPortSelector.configure(adapter, (HierarchicalLayout) algorithm);
        }
        adapter.getLayoutGraph().getContext().setLayoutAbortController(abort);
        adapters.add(adapter);
      }
    }
  }

  @Override
  public void execute() {
    for (var adapter : adapters) {
      if (wasCanceled()) {
        return;
      }
      if (adapter == combined) {
        CombinedPortSelector.apply(adapter.getLayoutGraph(), (HierarchicalLayout) algorithm);
      } else {
        algorithm.applyLayout(adapter.getLayoutGraph());
      }
    }
    complete = true;
  }

  @Override
  public void cancel() {
    abort.cancel();
  }

  @Override
  public boolean wasCanceled() {
    return abort.isCancelRequested();
  }

  // Validate every pane before changing any of them, including both synchronized sides.
  private boolean takeResult() {
    SwingGraphView.requireEdt();
    if (!complete || wasCanceled()) {
      return false;
    }
    complete = false;
    for (var entry : revisions.entrySet()) {
      if (entry.getKey().layoutRevision() != entry.getValue()) {
        return false;
      }
    }
    return true;
  }

  boolean commit() {
    if (!takeResult()) {
      return false;
    }
    adapters.forEach(LayoutGraphAdapter::commitLayoutToOriginalGraph);
    return true;
  }

  RectD bounds(SwingGraphView pane) {
    for (var adapter : adapters) {
      if (adapter.getOriginalGraph() == pane.canvas.getGraph()) {
        return adapter.getLayoutGraph().getBounds();
      }
    }
    return RectD.EMPTY;
  }

  IAnimation animation(Duration duration) {
    if (!takeResult() || adapters.isEmpty()) {
      return null;
    }
    var tracks = new ArrayList<IAnimation>();
    for (var adapter : adapters) {
      tracks.add(
          LayoutUtilities.createLayoutAnimation(adapter.getOriginalGraph(), adapter, duration));
    }
    return IAnimation.createParallelAnimation(tracks);
  }

  static ILayoutAlgorithm create(GraphLayoutSettings settings, boolean aligned) {
    switch (settings.getDefaultGraphLayout()) {
      case HIERARCHICAL:
        var hierarchy = new HierarchicalLayout();
        hierarchy.setLayoutOrientation(orientation(settings.getHierarchicalOrientation()));
        hierarchy.setMinimumLayerDistance(settings.getMinimumHierarchicLayerDistance());
        hierarchy.setNodeDistance(settings.getMinimumHierarchicNodeDistance());
        hierarchy.setEdgeDistance(25);
        hierarchy.setNodeToEdgeDistance(25);
        var descriptor = hierarchy.getDefaultEdgeDescriptor();
        descriptor.setBackLoopRoutingEnabled(true);
        descriptor.setRoutingStyleDescriptor(
            new RoutingStyleDescriptor(
                settings.getHierarchicalOrthogonalEdgeRouting()
                    ? RoutingStyle.ORTHOGONAL
                    : RoutingStyle.POLYLINE));
        if (aligned) {
          hierarchy.getDefaultNodeDescriptor().setLayerAlignment(0);
        }
        return hierarchy;
      case ORTHOGONAL:
        var orthogonal = new OrthogonalLayout();
        orthogonal.setLayoutOrientation(orientation(settings.getOrthogonalLayoutOrientation()));
        // Older saved settings may leave the grid at zero, which Swing 4 rejects.
        orthogonal.setGridSpacing(
            Math.max(1, Math.toIntExact(settings.getMinimumOrthogonalNodeDistance())));
        if (settings.getOrthogonalLayoutStyle() == EOrthogonalLayoutStyle.TREE) {
          orthogonal.setTreeSubstructureStyle(TreeSubstructureStyle.ASPECT_RATIO);
        }
        return orthogonal;
      case CIRCULAR:
        var circular = new CircularLayout();
        switch (settings.getCircularLayoutStyle()) {
          case SINGLE_CYCLE:
            circular.setPartitioningPolicy(PartitioningPolicy.SINGLE_CYCLE);
            break;
          case ISOLATED:
            circular.setPartitioningPolicy(PartitioningPolicy.BCC_ISOLATED);
            break;
          case COMPACT:
            circular.setPartitioningPolicy(PartitioningPolicy.BCC_COMPACT);
            break;
        }
        var partition = circular.getPartitionDescriptor();
        partition.setStyle(PartitionStyle.CYCLE);
        partition.setAutomaticRadius(true);
        partition.setMinimumNodeDistance(settings.getMinimumCircularNodeDistance());
        circular
            .getBackboneLayout()
            .setMinimumEdgeLength(settings.getMinimumCircularNodeDistance());
        return circular;
    }
    throw new IllegalArgumentException("Unknown layout: " + settings.getDefaultGraphLayout());
  }

  private static LayoutOrientation orientation(ELayoutOrientation value) {
    return value == ELayoutOrientation.HORIZONTAL
        ? LayoutOrientation.LEFT_TO_RIGHT
        : LayoutOrientation.TOP_TO_BOTTOM;
  }
}
