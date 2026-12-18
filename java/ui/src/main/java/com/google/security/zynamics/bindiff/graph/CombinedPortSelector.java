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

import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.graph.edges.CombinedViewEdge;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.yworks.yfiles.geometry.PointD;
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.graph.IGraph;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.layout.EdgePortCandidates;
import com.yworks.yfiles.layout.LayoutGraphAdapter;
import com.yworks.yfiles.layout.LayoutOrientation;
import com.yworks.yfiles.layout.LayoutPortCandidate;
import com.yworks.yfiles.layout.PortCandidateType;
import com.yworks.yfiles.layout.PortSides;
import com.yworks.yfiles.layout.graph.Edge;
import com.yworks.yfiles.layout.graph.LayoutGraph;
import com.yworks.yfiles.layout.graph.Node;
import com.yworks.yfiles.layout.hierarchical.HierarchicalLayout;
import com.yworks.yfiles.layout.hierarchical.HierarchicalLayoutContext;
import com.yworks.yfiles.layout.hierarchical.HierarchicalLayoutNodeType;
import com.yworks.yfiles.layout.hierarchical.PortCandidateSelector;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;

/** Spaces combined edges on their actual node face after the layout resolves back edges. */
final class CombinedPortSelector extends PortCandidateSelector {
  static void configure(LayoutGraphAdapter adapter, HierarchicalLayout layout) {
    boolean horizontal = layout.getLayoutOrientation() == LayoutOrientation.LEFT_TO_RIGHT;
    // Read the live model on the EDT, before handing off the detached layout.
    var graph = adapter.getOriginalGraph();
    var data = layout.createLayoutData(graph);
    var sources = new IdentityHashMap<IEdge, EdgePortCandidates>();
    var targets = new IdentityHashMap<IEdge, EdgePortCandidates>();
    for (var edge : graph.getEdges()) {
      if (edge.getSourceNode() != edge.getTargetNode()) {
        sources.put(edge, candidates(edge, edge.getSourceNode(), horizontal));
        targets.put(edge, candidates(edge, edge.getTargetNode(), horizontal));
      } else if (horizontal) {
        // Leave the left and right faces to ordinary links, including reversed jumps.
        sources.put(edge, new EdgePortCandidates().addFreeCandidate(PortSides.TOP));
        targets.put(edge, new EdgePortCandidates().addFreeCandidate(PortSides.TOP));
      }
    }
    if (horizontal) {
      for (var exit : graph.getNodes()) {
        var bypass = outerBypass(graph, exit);
        if (bypass == null) {
          continue;
        }
        // Order the entire bypass at the join. Swapping ports after sequencing would cross
        // the inner paths. Layout order runs bottom to top for horizontal graphs.
        var order = data.getSequenceConstraints();
        var side = ((RawCombinedBasicBlock) exit.getTag()).getMatchState();
        for (var inner : graph.inEdgesAt(exit)) {
          if (inner == bypass || graph.outDegree(inner.getSourceNode()) != 2) {
            continue;
          }
          // Parallel jumps to the same exit do not span a nested branch.
          if (graph.outEdgesAt(inner.getSourceNode()).stream()
              .allMatch(jump -> jump.getTargetNode() == exit)) {
            continue;
          }
          if (side == EMatchState.PRIMARY_UNMATCHED) {
            order.placeEdgeBeforeEdge(bypass, inner);
          } else {
            order.placeEdgeBeforeEdge(inner, bypass);
          }
        }
      }
    }
    data.getPorts().setSourcePortCandidates(sources);
    data.getPorts().setTargetPortCandidates(targets);
    adapter.applyLayoutData(data);
  }

  // A matched entry can jump directly to a one-sided exit shared by several inner paths.
  private static IEdge outerBypass(IGraph graph, INode exit) {
    if (!(exit.getTag() instanceof RawCombinedBasicBlock)
        || graph.outDegree(exit) != 0
        || graph.inDegree(exit) < 3) {
      return null;
    }
    var side = ((RawCombinedBasicBlock) exit.getTag()).getMatchState();
    if (side == EMatchState.MATCHED) {
      return null;
    }
    IEdge bypass = null;
    for (var edge : graph.inEdgesAt(exit)) {
      var source = edge.getSourceNode();
      if (graph.inDegree(source) != 0) {
        continue;
      }
      if (bypass != null
          || graph.outDegree(source) != 2
          || ((CombinedViewNode) source.getTag()).getMatchState() != EMatchState.MATCHED) {
        return null;
      }
      // A mixed-side split already has distinct source bands.
      for (var jump : graph.outEdgesAt(source)) {
        if (((CombinedViewEdge<?>) jump.getTag()).getMatchState() != side) {
          return null;
        }
      }
      bypass = edge;
    }
    return bypass;
  }

  private static EdgePortCandidates candidates(IEdge edge, INode node, boolean horizontal) {
    double halfHeight = node.getLayout().getHeight() / 2;
    if (!horizontal) {
      return new EdgePortCandidates()
          .addFixedCandidate(PortSides.TOP, new PointD(0, -halfHeight))
          .addFixedCandidate(PortSides.BOTTOM, new PointD(0, halfHeight));
    }
    double halfWidth = node.getLayout().getWidth() / 2;
    var state = ((CombinedViewEdge<?>) edge.getTag()).getMatchState();
    double y = 0;
    if (state != EMatchState.MATCHED
        && ((CombinedViewNode) node.getTag()).getMatchState() == EMatchState.MATCHED) {
      double third = node.getLayout().getHeight() / 3;
      y = state == EMatchState.PRIMARY_UNMATCHED ? third : -third;
    }
    return new EdgePortCandidates()
        .addFixedCandidate(PortSides.LEFT, new PointD(-halfWidth, y))
        .addFixedCandidate(PortSides.RIGHT, new PointD(halfWidth, y));
  }

  static void apply(LayoutGraph graph, HierarchicalLayout layout) {
    // The synchronized panes also use this algorithm, but not these port constraints.
    var core = layout.getCore();
    var previous = core.getPortCandidateSelector();
    try {
      core.setPortCandidateSelector(new CombinedPortSelector());
      layout.applyLayout(graph);
    } finally {
      core.setPortCandidateSelector(previous);
    }
  }

  @Override
  public void selectAfterSequencing(LayoutGraph graph, HierarchicalLayoutContext context) {
    super.selectAfterSequencing(graph, context);
    for (var node : graph.getNodes()) {
      if (context.getNodeContext(node).getType() == HierarchicalLayoutNodeType.REGULAR) {
        distribute(node, context, true);
        distribute(node, context, false);
      }
    }
  }

  // Long jumps are split at layer boundaries. Compare the original neighbors,
  // not the intermediate nodes on each route.
  private static boolean hasReciprocalLinks(
      List<Edge> edges, Node node, HierarchicalLayoutContext context) {
    var directions = new IdentityHashMap<Node, Boolean>();
    for (var edge : edges) {
      var data = context.getEdgeContext(edge);
      var original = data.getAssociatedEdge();
      var neighbor = (original == null ? edge : original).opposite(node);
      boolean reversed = data.isReversed();
      var previous = directions.put(neighbor, reversed);
      if (previous != null && previous != reversed) {
        return true;
      }
    }
    return false;
  }

  private static void distribute(Node node, HierarchicalLayoutContext context, boolean source) {
    var side = source ? PortSides.BOTTOM : PortSides.TOP;
    var groups = new HashMap<Integer, List<Edge>>();
    for (var edge : source ? node.getOutEdges() : node.getInEdges()) {
      var data = context.getEdgeContext(edge);
      var port =
          source ? data.getSelectedSourcePortCandidate() : data.getSelectedTargetPortCandidate();
      if (port != null && port.getType() == PortCandidateType.FIXED_OFFSET && port.isOnSide(side)) {
        // The layout engine rotates horizontal graphs into top-to-bottom coordinates.
        int region = (int) Math.signum(port.getOffset().getX());
        groups.computeIfAbsent(region, unused -> new ArrayList<>()).add(edge);
      }
    }

    double third = node.getLayout().getWidth() / 3;
    double y = node.getLayout().getHeight() / 2 * (source ? 1 : -1);
    Comparator<Edge> sequence =
        Comparator.comparingInt(edge -> context.getNodeContext(edge.opposite(node)).getPosition());
    // Keep links that also have a center-band companion close to that band.
    var shared = Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
    if (groups.size() > 1) {
      for (var edge : groups.getOrDefault(0, List.of())) {
        shared.add(edge.opposite(node));
      }
    }
    groups.forEach(
        (region, edges) -> {
          if (edges.size() < 2) {
            return;
          }
          // Moving a return edge to the outside at only one end crosses its forward link.
          if (region == 0 || hasReciprocalLinks(edges, node, context)) {
            edges.sort(sequence);
          } else {
            // Mirror the priority of back edges and shared links, not destination order.
            Comparator<Edge> reversed =
                Comparator.comparing(edge -> context.getEdgeContext(edge).isReversed());
            var order = reversed.thenComparing(edge -> !shared.contains(edge.opposite(node)));
            edges.sort((region < 0 ? order.reversed() : order).thenComparing(sequence));
          }
          double step = third / (edges.size() + 1);
          for (int i = 0; i < edges.size(); i++) {
            var edge = edges.get(i);
            var data = context.getEdgeContext(edge);
            var offset = new PointD((region - .5) * third + (i + 1) * step, y);
            var port = LayoutPortCandidate.createFixed(side, offset);
            if (source) {
              data.setSelectedSourcePortCandidate(port);
              edge.setSourcePortOffset(offset);
            } else {
              data.setSelectedTargetPortCandidate(port);
              edge.setTargetPortOffset(offset);
            }
          }
        });
  }
}
