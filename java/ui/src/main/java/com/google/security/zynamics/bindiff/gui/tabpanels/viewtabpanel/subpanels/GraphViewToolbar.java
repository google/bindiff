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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels;

import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.CircularGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.FitGraphContentAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.HierarchicalGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.InverseSelectionAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.OrthogonalGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectAncestorsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectSuccessorsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SwitchToCombinedViewModeAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SwitchToNormalViewModeAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.ZoomToSelectedAction;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import java.awt.Color;
import java.awt.Insets;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JToolBar;

/** Graph controls shared by call and flow tabs. */
public final class GraphViewToolbar {
  private GraphViewToolbar() {}

  public static JToolBar viewModes(GraphSettings settings) {
    var bar = group();
    add(
        bar,
        new SwitchToNormalViewModeAction(settings),
        "view_mode_normal",
        "Switch to Normal View Mode");
    add(
        bar,
        new SwitchToCombinedViewModeAction(settings),
        "view_mode_combined",
        "Switch to Combined View Mode");
    return bar;
  }

  public static JToolBar layouts(GraphViewCommands commands) {
    var bar = group();
    add(
        bar,
        new HierarchicalGraphLayoutAction(commands),
        "hierarchic_layout",
        "Switch to Hierarchical Layout");
    add(
        bar,
        new OrthogonalGraphLayoutAction(commands),
        "orthogonal_layout",
        "Switch to Orthogonal Layout");
    add(
        bar,
        new CircularGraphLayoutAction(commands),
        "circular_layout",
        "Switch to Circular Layout");
    return bar;
  }

  public static JToolBar fit(GraphViewCommands commands) {
    var bar = group();
    add(bar, new FitGraphContentAction(commands), "fit_graph_to_panel", "Fit Graph Content");
    add(bar, new ZoomToSelectedAction(commands), "zoom_selected", "Zoom to Selected");
    return bar;
  }

  public static JToolBar selection(GraphViewCommands commands, Runnable criteria, Runnable reset) {
    var bar = group();
    add(bar, new SelectAncestorsAction(commands), "select_ancestors", "Select Ancestors");
    add(bar, new SelectSuccessorsAction(commands), "select_successors", "Select Successors");
    add(bar, new InverseSelectionAction(commands), "invert_selection", "Invert Selection");
    add(bar, null, "select_by_criteria", "Select by Criteria")
        .addActionListener(e -> criteria.run());
    add(bar, null, "default_window_layout", "Reset Window Layout")
        .addActionListener(e -> reset.run());
    return bar;
  }

  public static JToolBar toggles(
      JCheckBoxMenuItem layout,
      JCheckBoxMenuItem proximity,
      JCheckBoxMenuItem freeze,
      JCheckBoxMenuItem sync) {
    var bar = group();
    toggle(bar, layout, "autolayout");
    toggle(bar, proximity, "proximity_browsing");
    var lock = toggle(bar, freeze, "proximity_browsing_freeze");
    lock.setEnabled(proximity.isSelected());
    proximity.addItemListener(e -> lock.setEnabled(proximity.isSelected() && freeze.isEnabled()));
    toggle(bar, sync, "synchron_graphs");
    return bar;
  }

  private static JButton toggle(JToolBar bar, JCheckBoxMenuItem item, String name) {
    var button = add(bar, null, name + "_off", item.getText());
    String path = "data/toolbaricons/" + name + "_on";
    button.setSelectedIcon(ResourceUtils.getImageIcon(path + "_up.png"));
    button.setRolloverSelectedIcon(ResourceUtils.getImageIcon(path + "_hover.png"));
    button.setSelected(item.isSelected());
    item.addItemListener(e -> button.setSelected(item.isSelected()));
    item.addPropertyChangeListener("enabled", e -> button.setEnabled(item.isEnabled()));
    button.addActionListener(e -> item.doClick(0));
    return button;
  }

  static JToolBar group() {
    var bar = new JToolBar();
    bar.setFloatable(false);
    bar.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 1, 0, 0, Color.WHITE),
            BorderFactory.createMatteBorder(0, 0, 0, 1, Color.GRAY)));
    return bar;
  }

  private static JButton add(JToolBar bar, Action action, String name, String tip) {
    var button = new JButton(action);
    bar.add(button);
    button.setMargin(new Insets(0, 0, 0, 0));
    button.setRolloverEnabled(true);
    String path = "data/toolbaricons/" + name;
    button.setIcon(ResourceUtils.getImageIcon(path + "_up.png"));
    button.setRolloverIcon(ResourceUtils.getImageIcon(path + "_hover.png"));
    button.setPressedIcon(ResourceUtils.getImageIcon(path + "_down.png"));
    button.setToolTipText(tip);
    return button;
  }
}
