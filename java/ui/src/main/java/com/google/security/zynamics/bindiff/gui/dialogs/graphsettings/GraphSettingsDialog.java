// Copyright 2011-2024 Google LLC
//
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

package com.google.security.zynamics.bindiff.gui.dialogs.graphsettings;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.graph.settings.GraphLayoutSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphMouseSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.gui.dialogs.BaseDialog;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.CircularLayoutPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.ControlsPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.EdgesPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.HierarchicalLayoutPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.MiscPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.OrthogonalLayoutPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.ProximityBrowsingPanel;
import com.google.security.zynamics.zylib.gui.CMessageBox;
import com.google.security.zynamics.zylib.gui.CPanelTwoButtons;
import com.google.security.zynamics.zylib.gui.GuiHelper;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;

public class GraphSettingsDialog extends BaseDialog implements ActionListener {
  private final Options options;

  public GraphSettingsDialog(Window parent, GraphSettings settings) {
    super(parent, "Graph View Settings");
    options = new Options(settings);
    var panel = new JPanel(new BorderLayout());
    panel.setBorder(new EmptyBorder(1, 1, 1, 1));
    panel.add(options, BorderLayout.CENTER);
    panel.add(new CPanelTwoButtons(this, "Ok", "Cancel"), BorderLayout.SOUTH);
    add(panel, BorderLayout.CENTER);
    setMinimumSize(new Dimension(630, 282));
    pack();
    GuiHelper.centerChildToParent(parent, this, true);
  }

  @Override
  public void actionPerformed(ActionEvent event) {
    if ("Ok".equals(event.getActionCommand()) && !options.applySettings()) {
      CMessageBox.showWarning(
          this,
          "Use positive whole numbers for layout distances, a nonnegative warning threshold,"
              + " and an animation speed from 0 to 10.");
      return;
    }
    dispose();
  }

  static final class Options extends JTabbedPane {
    private final GraphSettings settings;
    private final HierarchicalLayoutPanel hierarchicalLayoutPanel;
    private final OrthogonalLayoutPanel orthogonalLayoutPanel;
    private final CircularLayoutPanel circularLayoutPanel;
    private final ControlsPanel controlsPanel;
    private final EdgesPanel edgesPanel;
    private final ProximityBrowsingPanel browsing;
    private final MiscPanel miscPanel;

    Options(GraphSettings settings) {
      this.settings = checkNotNull(settings);
      hierarchicalLayoutPanel =
          new HierarchicalLayoutPanel(
              "Hierarchical Layout", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);
      orthogonalLayoutPanel =
          new OrthogonalLayoutPanel(
              "Orthogonal Layout", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);
      circularLayoutPanel =
          new CircularLayoutPanel(
              "Circular Layout", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);
      controlsPanel =
          new ControlsPanel("Controls", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);

      edgesPanel = new EdgesPanel("Edges", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);
      browsing =
          new ProximityBrowsingPanel(
              "Proximity Browsing", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);
      miscPanel = new MiscPanel("Miscellaneous", ESettingsDialogType.GRAPH_VIEW_SETTINGS, settings);

      addTab("Hierarchical", hierarchicalLayoutPanel);
      addTab("Orthogonal", orthogonalLayoutPanel);
      addTab("Circular", circularLayoutPanel);
      addTab("Controls", controlsPanel);
      addTab("Edges", edgesPanel);
      addTab("Browsing", browsing);
      addTab("Miscellaneous", miscPanel);
    }

    boolean applySettings() {
      // Read all fields before publishing any changes to the live graph listeners.
      final int layer, node, grid, spacing, warning, animationSpeed;
      try {
        layer = hierarchicalLayoutPanel.getMinimumLayerDistance();
        node = hierarchicalLayoutPanel.getMinimumNodeDistance();
        grid = orthogonalLayoutPanel.getMinimumNodeDistance();
        spacing = circularLayoutPanel.getMinimumNodeDistance();
        warning = browsing.getVisibilityWarningThreshold();
        animationSpeed = miscPanel.getAnimationSpeed();
      } catch (NumberFormatException invalidDistance) {
        return false;
      }
      if (layer < 1
          || node < 1
          || grid < 1
          || spacing < 1
          || warning < 0
          || animationSpeed < 0
          || animationSpeed > 10) {
        return false;
      }
      final GraphLayoutSettings layoutSettings = settings.getLayoutSettings();
      layoutSettings.setHierarchicalOrthogonalEdgeRouting(
          hierarchicalLayoutPanel.getOrthogonalEdgeRouting());
      layoutSettings.setHierarchicOrientation(hierarchicalLayoutPanel.getLayoutOrientation());
      layoutSettings.setMinimumHierarchicLayerDistance(layer);
      layoutSettings.setMinimumHierarchicNodeDistance(node);

      layoutSettings.setOrthogonalLayoutStyle(orthogonalLayoutPanel.getOrthogonalLayoutStyle());
      layoutSettings.setOrthogonalLayoutOrientation(
          orthogonalLayoutPanel.getOrthogonalOrientation());
      layoutSettings.setMinimumOrthogonalNodeDistance(grid);

      layoutSettings.setCircularLayoutStyle(circularLayoutPanel.getCircularLayoutStyle());
      layoutSettings.setMinimumCircularNodeDistance(spacing);

      settings.setDrawBends(edgesPanel.getDrawBends());
      settings.setShowScrollbars(controlsPanel.getShowScrollbars());
      settings.getDisplaySettings().setAnimationSpeed(animationSpeed);
      final GraphMouseSettings mouseSettings = settings.getMouseSettings();
      mouseSettings.setMouseWheelAction(controlsPanel.getMouseWheelBehavior());
      mouseSettings.setZoomSensitivity(controlsPanel.getZoomSensitivity());
      mouseSettings.setScrollSensitivity(controlsPanel.getScrollSensitivity());

      layoutSettings.setVisibilityWarningThreshold(warning);
      settings
          .getProximitySettings()
          .setProximityBrowsingDepths(
              browsing.getProximityBrowsingParentDepth(),
              browsing.getProximityBrowsingChildDepth());
      return true;
    }
  }
}
