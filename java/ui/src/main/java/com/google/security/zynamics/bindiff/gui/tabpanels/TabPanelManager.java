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

package com.google.security.zynamics.bindiff.gui.tabpanels;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.gui.components.MaterialChromeTabbedPaneUI;
import com.google.security.zynamics.bindiff.gui.components.closeablebuttontab.ICloseTabButtonListener;
import com.google.security.zynamics.bindiff.gui.components.closeablebuttontab.TabButtonComponent;
import com.google.security.zynamics.bindiff.gui.tabpanels.projecttabpanel.WorkspaceTabPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewOpener;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewTab;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.ViewTabPanelInitializer;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.userview.CallGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

public final class TabPanelManager implements Iterable<TabPanel>, GraphViewOpener {
  private static final Color WORKSPACE_TAB_COLOR = Color.WHITE;
  private static final Color SINGLE_FUNCTION_DIFF_VIEWS_TAB_COLOR = Color.WHITE;

  private final ColorSlot[] colorSlots = {
    ColorSlot.make(Colors.DIFF_A_VIEW_TABS_COLOR),
    ColorSlot.make(Colors.DIFF_B_VIEW_TABS_COLOR),
    ColorSlot.make(Colors.DIFF_C_VIEW_TABS_COLOR),
    ColorSlot.make(Colors.DIFF_D_VIEW_TABS_COLOR)
  };

  private final ICloseTabButtonListener closeTabListener =
      button -> ((GraphViewTab) button.getTabPanel()).requestClose();

  private final InternalTabListener tabListener = new InternalTabListener();

  private final Consumer<TabPanel> selectionChanged;

  private final JTabbedPane tabbedPane = new JTabbedPane();

  private final List<TabPanel> tabPanels = new ArrayList<>();

  private final Workspace workspace;

  public TabPanelManager(Workspace workspace, Consumer<TabPanel> selectionChanged) {
    this.selectionChanged = checkNotNull(selectionChanged);
    this.workspace = checkNotNull(workspace);

    tabbedPane.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
    tabbedPane.setFocusable(false);
    tabbedPane.setUI(new MaterialChromeTabbedPaneUI());

    addListener();
  }

  private void addListener() {
    tabbedPane.addChangeListener(tabListener);
  }

  private Color registerTabColor(GraphViewTab tab) {
    if (tab.isFunctionDiffTab()) {
      return SINGLE_FUNCTION_DIFF_VIEWS_TAB_COLOR;
    }

    Diff diff = tab.getDiff();
    ColorSlot available = null;
    for (ColorSlot slot : colorSlots) {
      if (slot.diff == diff) {
        return slot.color;
      }
      if (slot.diff == null && available == null) {
        available = slot;
      }
    }
    if (available == null) {
      return Colors.GRAY240;
    }
    available.diff = diff;
    return available.color;
  }

  private void unregisterTabColor(final Diff diff) {
    for (final GraphViewTab panel : getViewTabPanels()) {
      if (panel.getDiff() == diff) {
        return;
      }
    }

    for (final ColorSlot slot : colorSlots) {
      if (slot.diff == diff) {
        slot.diff = null;
      }
    }
  }

  @Override
  public void openCallGraph(
      CallGraphViewData view, IAddress primaryAddress, Consumer<String> progress)
      throws GraphCreationException {
    var tab = GraphTabFactory.create(this, workspace, view, null);
    ViewTabPanelInitializer.openCallGraph(
        tab, primaryAddress, progress, this::addTab, this::removeTab, this::selectTab);
  }

  @Override
  public void openFlowGraph(
      FlowGraphViewData view, FunctionMatchData match, Consumer<String> progress)
      throws GraphCreationException {
    var tab = GraphTabFactory.create(this, workspace, view, match);
    ViewTabPanelInitializer.open(
        tab, progress, this::addTab, this::removeTab, () -> selectTab(tab));
  }

  public void addTab(final TabPanel tab) {
    tabbedPane.addTab(tab.getTitle(), tab);

    final int pos = tabbedPane.getTabCount() - 1;

    final TabButtonComponent tabButtonComponent;
    final Color tabColor;

    if (!(tab instanceof GraphViewTab)) {
      tabButtonComponent = new TabButtonComponent(tabbedPane, tab, tab.getIcon(), false);
      tabColor = WORKSPACE_TAB_COLOR;
    } else {
      tabColor = registerTabColor((GraphViewTab) tab);

      tabButtonComponent = new TabButtonComponent(tabbedPane, tab, tab.getIcon(), true);
      tabButtonComponent.addListener(closeTabListener);
    }

    tabbedPane.setTabComponentAt(pos, tabButtonComponent);
    tabbedPane.setBackgroundAt(pos, tabColor);

    tabPanels.add(tab);
  }

  public JTabbedPane getTabbedPane() {
    return tabbedPane;
  }

  public GraphViewTab getTabPanel(
      final IAddress priFunctionAddr, final IAddress secFunctionAddr, final Diff diff) {
    for (final TabPanel panel : tabPanels) {
      if (panel instanceof GraphViewTab) {
        final ViewData view = ((GraphViewTab) panel).getView();

        if (view.getDiff() == diff && view.hasAddresses(priFunctionAddr, secFunctionAddr)) {
          return (GraphViewTab) panel;
        }
      }
    }

    return null;
  }

  public List<GraphViewTab> getViewTabPanels() {
    final List<GraphViewTab> viewTabPanels = new ArrayList<>();

    for (final TabPanel panel : tabPanels) {
      if (panel instanceof GraphViewTab) {
        viewTabPanels.add((GraphViewTab) panel);
      }
    }

    return viewTabPanels;
  }

  public List<GraphViewTab> getViewTabPanels(final boolean isFunctionDiff) {
    final List<GraphViewTab> viewTabPanels = new ArrayList<>();

    for (final TabPanel panel : tabPanels) {
      if (panel instanceof GraphViewTab
          && ((GraphViewTab) panel).getDiff().isFunctionDiff() == isFunctionDiff) {
        viewTabPanels.add((GraphViewTab) panel);
      }
    }

    return viewTabPanels;
  }

  public WorkspaceTabPanel getWorkspaceTabPanel() {
    return (WorkspaceTabPanel) tabbedPane.getComponentAt(0);
  }

  @Override
  public Iterator<TabPanel> iterator() {
    return tabPanels.iterator();
  }

  public void removeListener() {
    tabbedPane.removeChangeListener(tabListener);
  }

  public void removeTab(final TabPanel tab) {
    tabPanels.remove(tab);
    // Startup may fail before insertion or while the tab header is being created.
    try {
      tabbedPane.remove(tab);
    } finally {
      if (tab instanceof GraphViewTab) {
        unregisterTabColor(((GraphViewTab) tab).getDiff());
      }
    }
  }

  public void selectTab(final TabPanel tabPanel) {
    tabbedPane.setSelectedComponent(tabPanel);
  }

  public void selectTabPanel(
      final IAddress priFunctionAddr, final IAddress secFunctionAddr, final Diff diff) {
    final GraphViewTab panel = getTabPanel(priFunctionAddr, secFunctionAddr, diff);
    if (panel != null) {
      selectTab(panel);
    }
  }

  /** A background save must update its own header even if another tab was selected. */
  public static void refreshTab(GraphViewTab tab) {
    if (tab.getParent() instanceof JTabbedPane) {
      var pane = (JTabbedPane) tab.getParent();
      int index = pane.indexOfComponent(tab);
      pane.setTitleAt(index, tab.getTitle());
      var header = pane.getTabComponentAt(index);
      if (header instanceof TabButtonComponent) {
        ((TabButtonComponent) header).setIcon(tab.getIcon());
      }
    }
  }

  private static final class ColorSlot {
    protected final Color color;

    protected Diff diff;

    private ColorSlot(final Color color) {
      this.color = checkNotNull(color);
      this.diff = null;
    }

    protected static ColorSlot make(final Color color) {
      return new ColorSlot(color);
    }
  }

  private class InternalTabListener implements ChangeListener {
    @Override
    public void stateChanged(final ChangeEvent changeEvent) {
      final TabPanel tabPanel = (TabPanel) tabbedPane.getSelectedComponent();

      if (tabPanel != null) {
        selectionChanged.accept(tabPanel);
      }
      for (TabPanel tab : tabPanels) {
        if (tab instanceof GraphViewTab) {
          ((GraphViewTab) tab).setTabActive(tab == tabPanel);
        }
      }
    }
  }
}
