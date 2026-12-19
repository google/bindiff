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

import com.google.security.zynamics.bindiff.BinDiffProtos.Config.UiPreferences.GraphLayoutOptions;
import com.google.security.zynamics.bindiff.config.GraphViewSettingsConfigItem;
import com.google.security.zynamics.bindiff.enums.ECircularLayoutStyle;
import com.google.security.zynamics.bindiff.enums.EGraphLayout;
import com.google.security.zynamics.bindiff.enums.ELayoutOrientation;
import com.google.security.zynamics.bindiff.enums.EOrthogonalLayoutStyle;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettingsChangedListenerAdapter;
import com.yworks.yfiles.layout.LayoutOrientation;
import com.yworks.yfiles.layout.circular.CircularLayout;
import com.yworks.yfiles.layout.circular.PartitioningPolicy;
import com.yworks.yfiles.layout.hierarchical.HierarchicalLayout;
import com.yworks.yfiles.layout.hierarchical.RoutingStyle;
import com.yworks.yfiles.layout.orthogonal.OrthogonalLayout;
import com.yworks.yfiles.layout.orthogonal.TreeSubstructureStyle;
import java.util.ArrayList;
import java.util.List;

final class SwingSettingsTest {
  private static final class Preferences extends GraphViewSettingsConfigItem {
    final GraphLayoutOptions.Builder builder = GraphLayoutOptions.newBuilder();

    @Override
    protected GraphLayoutOptions getGraphLayoutOptions() {
      return builder.build();
    }

    @Override
    protected GraphLayoutOptions.Builder getGraphLayoutOptionsBuilder() {
      return builder;
    }
  }

  static GraphSettings settings() {
    var preferences = new Preferences();
    preferences.setHierarchicalMinimumLayerDistance(73);
    preferences.setHierarchicalMinimumNodeDistance(29);
    preferences.setOrthogonalMinimumNodeDistance(24);
    preferences.setCircularMinimumNodeDistance(21);
    preferences.setAnimationSpeed(7);
    preferences.setZoomSensitivity(5);
    preferences.setScrollSensitivity(5);
    return new GraphSettings(preferences);
  }

  static void run() {
    var failures = new ArrayList<String>();
    var settings = settings();
    var layout = settings.getLayoutSettings();
    if (layout.getMinimumHierarchicLayerDistance() != 73
        || layout.getMinimumHierarchicNodeDistance() != 29) {
      failures.add("layer and node distances crossed");
    }
    var changes = new ArrayList<Boolean>();
    var remaining = new ArrayList<Boolean>();
    var transientListener =
        new GraphSettingsChangedListenerAdapter() {
          @Override
          public void showScrollbarsChanged(GraphSettings source) {
            changes.add(source.getShowScrollbars());
          }
        };
    settings.addListener(transientListener);
    var survivor =
        new GraphSettingsChangedListenerAdapter() {
          @Override
          public void showScrollbarsChanged(GraphSettings source) {
            remaining.add(source.getShowScrollbars());
          }
        };
    settings.addListener(survivor);
    settings.setShowScrollbars(true);
    settings.removeListener(transientListener);
    settings.setShowScrollbars(false);
    settings.removeListener(survivor);
    java.lang.ref.Reference.reachabilityFence(transientListener);
    if (!changes.equals(List.of(true)) || !remaining.equals(List.of(true, false))) {
      failures.add("wrong listener callbacks " + changes + " vs " + remaining);
    }
    layout.setAnimateLayout(false);
    if (layout.getAnimateLayout()) {
      failures.add("temporary animation disable ignored");
    }
    layout.setAnimateLayout(true);
    if (!layout.getAnimateLayout()) {
      failures.add("animation not restored");
    }
    var noAnimation = new GraphSettings(new Preferences()).getLayoutSettings();
    noAnimation.setAnimateLayout(true);
    if (noAnimation.getAnimateLayout()) {
      failures.add("zero speed was enabled");
    }
    layout.setHierarchicOrientation(ELayoutOrientation.HORIZONTAL);
    layout.setHierarchicalOrthogonalEdgeRouting(true);
    var hierarchy = (HierarchicalLayout) SwingGraphLayout.create(layout, true);
    if (hierarchy.getMinimumLayerDistance() != 73
        || hierarchy.getNodeDistance() != 29
        || hierarchy.getLayoutOrientation() != LayoutOrientation.LEFT_TO_RIGHT
        || hierarchy.getDefaultNodeDescriptor().getLayerAlignment() != 0
        || hierarchy.getDefaultEdgeDescriptor().getRoutingStyleDescriptor().getDefaultRoutingStyle()
            != RoutingStyle.ORTHOGONAL) {
      failures.add("hierarchical mapping");
    }
    layout.setDefaultGraphLayout(EGraphLayout.ORTHOGONAL);
    layout.setOrthogonalLayoutStyle(EOrthogonalLayoutStyle.TREE);
    var ortho = (OrthogonalLayout) SwingGraphLayout.create(layout, false);
    if (ortho.getGridSpacing() != 24
        || ortho.getTreeSubstructureStyle() != TreeSubstructureStyle.ASPECT_RATIO
        || ortho.getLayoutOrientation() != LayoutOrientation.TOP_TO_BOTTOM) {
      failures.add("orthogonal mapping");
    }
    layout.setDefaultGraphLayout(EGraphLayout.CIRCULAR);
    var policies =
        List.of(
            PartitioningPolicy.BCC_COMPACT,
            PartitioningPolicy.BCC_ISOLATED,
            PartitioningPolicy.SINGLE_CYCLE);
    for (var style : ECircularLayoutStyle.values()) {
      layout.setCircularLayoutStyle(style);
      var circular = (CircularLayout) SwingGraphLayout.create(layout, false);
      if (circular.getPartitioningPolicy() != policies.get(style.ordinal())
          || circular.getPartitionDescriptor().getMinimumNodeDistance() != 21
          || circular.getBackboneLayout().getMinimumEdgeLength() != 21) {
        failures.add("circular mapping " + style);
      }
    }
    if (!failures.isEmpty()) {
      throw new AssertionError(failures);
    }
  }
}
