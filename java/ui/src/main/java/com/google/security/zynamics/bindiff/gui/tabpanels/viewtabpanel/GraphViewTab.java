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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel;

import com.google.security.zynamics.bindiff.enums.EDiffViewMode;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettingsChangedListenerAdapter;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.menubar.WindowMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphPanelLayout;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.viewpanel.CNormalViewPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.viewpanel.CombinedViewPanel;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.diff.DiffListener;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import com.google.security.zynamics.zylib.gui.CMessageBox;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/** The graph area of a view tab. Switching modes preserves each pane's camera and splitters. */
public abstract class GraphViewTab extends TabPanel {
  private static final long serialVersionUID = 1L;

  private static final ImageIcon CALLGRAPHS_ICON =
      ResourceUtils.getImageIcon("data/tabicons/callgraphs-tab.png");

  private static final ImageIcon FLOWGRAPHS_IDENTICAL_MATCHED_ICON =
      ResourceUtils.getImageIcon("data/tabicons/flowgraphs-identical-matched-tab.png");
  private static final ImageIcon FLOWGRAPHS_INSTRUCTION_CHANGED_ONLY_ICON =
      ResourceUtils.getImageIcon("data/tabicons/flowgraphs-changed-instructions-only-tab.png");
  private static final ImageIcon FLOWGRAPHS_STRUTURAL_CHANGED_ICON =
      ResourceUtils.getImageIcon("data/tabicons/flowgraphs_structural-changed-tab.png");

  private static final ImageIcon FLOWGRAPH_PRIMARY_UNMATCHED_ICON =
      ResourceUtils.getImageIcon("data/tabicons/flowgraph-primary-unmatched-tab.png");
  private static final ImageIcon FLOWGRAPH_SECONDARY_UNMATCHED_ICON =
      ResourceUtils.getImageIcon("data/tabicons/flowgraph-secondary-unmatched-tab.png");

  private ViewData viewData;
  private final CardLayout modes = new CardLayout();
  private final JPanel cards = new JPanel(modes);
  private GraphSettings settings;
  private Runnable release;
  private Consumer<GraphViewTab> removeTab;
  private GraphPanelLayout[] panels;
  private CNormalViewPanel normal;
  private CombinedViewPanel combined;
  private WindowMenu windowMenu;
  private final GraphSettingsChangedListenerAdapter listener =
      new GraphSettingsChangedListenerAdapter() {
        @Override
        public void focusSideChanged(GraphSettings settings) {
          for (var panel : panels) {
            panel.setFocusBorder(settings);
          }
        }

        @Override
        public void graphSyncChanged(GraphSettings settings) {
          focusSideChanged(settings);
        }

        @Override
        public void diffViewModeChanged(GraphSettings settings) {
          modes.show(cards, settings.getDiffViewMode().name());
          windowMenu.setCombinedView(settings.getDiffViewMode() == EDiffViewMode.COMBINED_VIEW);
        }
      };

  protected GraphViewTab(ViewData view) {
    viewData = Objects.requireNonNull(view);
  }

  public final ViewData getView() {
    return viewData;
  }

  @Override
  public String getTitle() {
    return viewData.getViewName();
  }

  public Diff getDiff() {
    return viewData.getDiff();
  }

  @Override
  public Icon getIcon() {
    if (viewData.isCallGraphView()) {
      return CALLGRAPHS_ICON;
    }
    if (viewData.isFlowGraphView()) {
      final FlowGraphViewData flowGraphView = (FlowGraphViewData) viewData;
      if (flowGraphView.isMatched()) {
        if (flowGraphView.isMatchedIdentical()) {
          return FLOWGRAPHS_IDENTICAL_MATCHED_ICON;
        }
        if (flowGraphView.isChangedOnlyInstructions()) {
          return FLOWGRAPHS_INSTRUCTION_CHANGED_ONLY_ICON;
        }
        if (flowGraphView.isChangedStructural()) {
          return FLOWGRAPHS_STRUTURAL_CHANGED_ICON;
        }
      } else {
        if (flowGraphView.getRawGraph(ESide.PRIMARY) == null) {
          return FLOWGRAPH_SECONDARY_UNMATCHED_ICON;
        }
        if (flowGraphView.getRawGraph(ESide.SECONDARY) == null) {
          return FLOWGRAPH_PRIMARY_UNMATCHED_ICON;
        }
      }
    }
    return null;
  }

  public abstract GraphViewCommands getController();

  public final void installGraphViews(
      GraphSettings settings,
      GraphPanelLayout primary,
      GraphPanelLayout secondary,
      GraphPanelLayout combined,
      Runnable release) {
    if (normal != null) {
      throw new IllegalStateException("Graph views already installed");
    }
    this.release = Objects.requireNonNull(release);
    this.settings = Objects.requireNonNull(settings);
    ESide missingSide = null;
    if (viewData.isFlowGraphView()) {
      if (viewData.getAddress(ESide.PRIMARY) == null) {
        missingSide = ESide.PRIMARY;
      } else if (viewData.getAddress(ESide.SECONDARY) == null) {
        missingSide = ESide.SECONDARY;
      }
    }
    if (missingSide != null) {
      settings.setFocusSide(missingSide == ESide.PRIMARY ? ESide.SECONDARY : ESide.PRIMARY);
    }
    panels = new GraphPanelLayout[] {primary, secondary, combined};
    normal = new CNormalViewPanel(primary, secondary, missingSide);
    this.combined = new CombinedViewPanel(combined);
    windowMenu = new WindowMenu(normal, this.combined, settings, missingSide == null);
    cards.add(normal, EDiffViewMode.NORMAL_VIEW.name());
    cards.add(this.combined, EDiffViewMode.COMBINED_VIEW.name());
    add(cards, BorderLayout.CENTER);
    listener.focusSideChanged(settings);
    listener.diffViewModeChanged(settings);
    settings.addListener(listener);
  }

  /** Size of the combined canvas, even before the combined card has been shown. */
  public Dimension combinedCanvasSize() {
    Dimension viewport = combined.getGraphComponentSize();
    if (viewport.width > 0 && viewport.height > 0) {
      return viewport;
    }
    return new Dimension(
        (int) Math.round(normal.getWidth() * (1 - GraphPanelLayout.COMBINED_MAIN_DIVIDER_WIDTH)),
        normal.getHeight());
  }

  protected final WindowMenu getWindowMenu() {
    return windowMenu;
  }

  public CNormalViewPanel getNormalViewPanel() {
    return normal;
  }

  public CombinedViewPanel getCombinedViewPanel() {
    return combined;
  }

  final void registerView(Consumer<GraphViewTab> removeTab) {
    getDiff().getViewManager().addView(viewData);
    this.removeTab = removeTab;
  }

  public final boolean isFunctionDiffTab() {
    return viewData.isFlowGraphView()
        && (viewData.isSingleFunctionDiffView() || getDiff().isFunctionDiff());
  }

  public boolean hasChanged() {
    return false;
  }

  protected boolean saveChanges() {
    return !hasChanged();
  }

  /** Only the active tab may show its auxiliary windows. */
  public void setTabActive(boolean active) {}

  public final boolean requestClose() {
    if (removeTab == null) {
      return false;
    }
    if (!hasChanged()) {
      return closeView(false);
    }
    if (getParent() instanceof JTabbedPane) {
      ((JTabbedPane) getParent()).setSelectedComponent(this);
    }
    int answer =
        CMessageBox.showYesNoCancelQuestion(
            SwingUtilities.getWindowAncestor(this),
            String.format("'%s' has been modified. Save?", viewData.getViewName()));
    return (answer == JOptionPane.YES_OPTION || answer == JOptionPane.NO_OPTION)
        && closeView(answer == JOptionPane.YES_OPTION);
  }

  public final boolean closeView(boolean save) {
    if (removeTab == null) {
      return false;
    }
    if (save && !saveChanges()) {
      return false;
    }
    Diff diff = getDiff();
    boolean calls = viewData.isCallGraphView();
    detach(removeTab);
    if (calls && !diff.getViewManager().containsView(null, null)) {
      diff.getCallGraph(ESide.PRIMARY).resetVisibilityAndSelection();
      diff.getCallGraph(ESide.SECONDARY).resetVisibilityAndSelection();
    }
    for (DiffListener listener : diff.getListener()) {
      listener.closedView(diff);
    }
    return true;
  }

  /** Detach the model before removing the component can notify tab-change listeners. */
  final void detach(Consumer<GraphViewTab> removeTab) {
    if (viewData == null) {
      return;
    }
    unregisterView();
    try {
      removeTab.accept(this);
    } finally {
      dispose();
    }
  }

  private void unregisterView() {
    if (removeTab != null) {
      getDiff().getViewManager().removeView(viewData);
      removeTab = null;
    }
  }

  public void dispose() {
    unregisterView();
    if (settings != null) {
      settings.removeListener(listener);
      settings = null;
      var cleanup = release;
      release = null;
      viewData = null;
      cleanup.run();
    }
  }
}
