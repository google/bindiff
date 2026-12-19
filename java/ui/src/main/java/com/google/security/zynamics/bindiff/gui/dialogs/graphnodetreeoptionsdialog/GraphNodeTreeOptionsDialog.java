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

package com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.enums.ESortByCriterion;
import com.google.security.zynamics.bindiff.graph.filter.enums.EMatchStateFilter;
import com.google.security.zynamics.bindiff.graph.filter.enums.ESelectionFilter;
import com.google.security.zynamics.bindiff.graph.filter.enums.ESideFilter;
import com.google.security.zynamics.bindiff.graph.filter.enums.EVisibilityFilter;
import com.google.security.zynamics.bindiff.gui.dialogs.BaseDialog;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabpanels.FilteringTabPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabpanels.SearchingTabPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabpanels.SortingTabPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.graphnodetree.sorter.ISortableTreeNode;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.graphnodetree.sorter.TreeNodeMultiSorter;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;

public class GraphNodeTreeOptionsDialog extends BaseDialog {

  /** Per-pane controls, retained across invocations of the modal dialog. */
  public static final class Options extends JTabbedPane {
    private final SearchingTabPanel searchingPanel;
    private final FilteringTabPanel filteringPanel;
    private final SortingTabPanel sortingPanel;
    private final boolean calls;
    private final boolean combined;

    public Options(boolean calls, boolean combined) {
      this.calls = calls;
      this.combined = combined;
      searchingPanel = new SearchingTabPanel(combined);
      filteringPanel = new FilteringTabPanel(combined, calls);
      sortingPanel = new SortingTabPanel(combined, calls);
      addTab("Search", searchingPanel);
      addTab("Filter", filteringPanel);
      addTab("Sort", sortingPanel);
    }

    public void resetFilters() {
      filteringPanel.setDefaults();
    }

    private void resetTab() {
      switch (getSelectedIndex()) {
        case 0:
          searchingPanel.setDefaults();
          break;
        case 1:
          resetFilters();
          break;
        case 2:
          sortingPanel.setDefaults();
          break;
      }
    }

    public boolean edit(Window parent, String title) {
      searchingPanel.storeInitialSettings();
      filteringPanel.storeInitialSettings();
      sortingPanel.storeInitialSettings();
      var dialog = new GraphNodeTreeOptionsDialog(parent, title, this);
      try {
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return dialog.ok;
      } finally {
        if (!dialog.ok) {
          searchingPanel.restoreInitialSettings();
          filteringPanel.restoreInitialSettings();
          sortingPanel.restoreInitialSettings();
        }
        dialog.remove(this);
        dialog.dispose();
      }
    }

    public boolean getCaseSensitive() {
      return searchingPanel.getCaseSensitive();
    }

    public boolean getHighlightGraphNodes() {
      return searchingPanel.getHighlightGraphNodes();
    }

    public boolean getPrimarySide() {
      return searchingPanel.getPrimarySide();
    }

    public boolean getRegEx() {
      return searchingPanel.getRegEx();
    }

    public boolean getSecondarySide() {
      return searchingPanel.getSecondarySide();
    }

    public boolean getUseTemporaryResult() {
      return searchingPanel.getUseTemporaryResult();
    }

    public Predicate<ISortableTreeNode> nodeFilter() {
      return filteringPanel.nodeFilter();
    }

    public boolean hasFilters() {
      return filteringPanel.getStartAddress().toLong() != 0
          || filteringPanel.getEndAddress().toLong() != -1
          || filteringPanel.getMatchStateFilter() != EMatchStateFilter.NONE
          || filteringPanel.getSideFilter() != ESideFilter.NONE
          || filteringPanel.getSelectionFilter() != ESelectionFilter.NONE
          || filteringPanel.getVisibilityFilter() != EVisibilityFilter.NONE;
    }

    public boolean usesSelection() {
      return filteringPanel.getSelectionFilter() != ESelectionFilter.NONE
          || sortsBy(ESortByCriterion.SELECTION);
    }

    public boolean usesVisibility() {
      return filteringPanel.getVisibilityFilter() != EVisibilityFilter.NONE
          || sortsBy(ESortByCriterion.VISIBILITY);
    }

    private boolean sortsBy(ESortByCriterion criterion) {
      for (int i = 0; i < TreeNodeMultiSorter.MAX_DEPTH; i++) {
        if (sortingPanel.getSortByCriterion(i) == criterion) {
          return true;
        }
      }
      return false;
    }

    public Comparator<ISortableTreeNode> comparator() {
      var sorter = new TreeNodeMultiSorter();
      for (int i = 0; i < TreeNodeMultiSorter.MAX_DEPTH; i++) {
        sorter.setCriterion(
            sortingPanel.getSortByCriterion(i), sortingPanel.getSortOrder(i), i, false);
      }
      // The tree sorter returns its least significant criterion first for successive stable sorts.
      var order =
          calls
              ? (combined
                  ? sorter.getCombinedFunctionTreeNodeComparatorList()
                  : sorter.getSingleFunctionTreeNodeComparatorList())
              : (combined
                  ? sorter.getCombinedBasicBlockTreeNodeComparatorList()
                  : sorter.getSingleBasicBlockTreeNodeComparatorList());
      return order.stream().reduce((later, earlier) -> earlier.thenComparing(later)).orElse(null);
    }
  }

  private boolean ok;

  private GraphNodeTreeOptionsDialog(Window parent, String title, Options options) {
    super(checkNotNull(parent), title);
    setIconImages(
        List.of(
            ResourceUtils.getImageIcon(Constants.APP_ICON_PATH_16X16).getImage(),
            ResourceUtils.getImageIcon(Constants.APP_ICON_PATH_32X32).getImage(),
            ResourceUtils.getImageIcon(Constants.APP_ICON_PATH_48X48).getImage()));
    var reset = new JButton("Set Defaults");
    reset.addActionListener(event -> options.resetTab());
    var accept = new JButton("OK");
    accept.addActionListener(
        event -> {
          if (options
                  .filteringPanel
                  .getStartAddress()
                  .compareTo(options.filteringPanel.getEndAddress())
              > 0) {
            options.setSelectedIndex(1);
            JOptionPane.showMessageDialog(this, "Start address must not exceed end address.");
            return;
          }
          if (!options.getPrimarySide() && !options.getSecondarySide()) {
            options.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "Select at least one side to search.");
            return;
          }
          ok = true;
          setVisible(false);
        });
    var cancel = new JButton("Cancel");
    cancel.addActionListener(event -> setVisible(false));
    var actions = new JPanel(new GridLayout(1, 2, 5, 5));
    actions.add(accept);
    actions.add(cancel);
    var bar = new JPanel(new BorderLayout());
    bar.setBorder(new EmptyBorder(10, 5, 5, 5));
    bar.add(reset, BorderLayout.WEST);
    bar.add(actions, BorderLayout.EAST);
    add(options, BorderLayout.CENTER);
    add(bar, BorderLayout.SOUTH);
    getRootPane().setDefaultButton(accept);
    pack();
    setMinimumSize(getSize());
  }
}
