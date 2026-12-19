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

package com.google.security.zynamics.bindiff.gui.dialogs.searchresultsdialog;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.searchers.SearchResult;
import com.google.security.zynamics.bindiff.resources.Fonts;
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/** Non-modal results for the current tab. Each row names the original side and line. */
public final class SearchResultsDialog extends JDialog {
  public SearchResultsDialog(Window owner, JTable table) {
    super(owner, "Search Results");
    add(new JScrollPane(table));
    setSize(new Dimension(680, 400));
    setLocationRelativeTo(owner);
  }

  public static JTable createTable(List<SearchResult> hits, Consumer<SearchResult> navigate) {
    var table = new JTable(new Results(hits));
    table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
    table.setRowHeight(table.getFontMetrics(Fonts.NORMAL_FONT).getHeight() + 4);
    table.setDefaultRenderer(SearchResult.class, new SearchResultsCellRenderer());
    table.getColumnModel().getColumn(0).setPreferredWidth(90);
    table.getColumnModel().getColumn(1).setPreferredWidth(165);
    table.getColumnModel().getColumn(2).setPreferredWidth(60);
    table.getColumnModel().getColumn(3).setPreferredWidth(335);
    table
        .getSelectionModel()
        .addListSelectionListener(
            event -> {
              int row = table.getSelectedRow();
              if (!event.getValueIsAdjusting() && row >= 0) {
                navigate.accept(hits.get(table.convertRowIndexToModel(row)));
              }
            });
    return table;
  }

  private static final class Results extends AbstractTableModel {
    private static final String[] COLUMNS = {"Side", "Address", "Line", "Match"};
    private final List<SearchResult> hits;

    Results(List<SearchResult> hits) {
      this.hits = hits;
    }

    @Override
    public int getRowCount() {
      return hits.size();
    }

    @Override
    public int getColumnCount() {
      return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
      return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
      return column == 3 ? SearchResult.class : column == 2 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
      var hit = hits.get(row);
      switch (column) {
        case 0:
          return hit.getSide() == ESide.PRIMARY ? "Primary" : "Secondary";
        case 1:
          return hit.getNode().getAddress(hit.getSide()).toHexString();
        case 2:
          return hit.getLine() + 1;
        case 3:
          return hit;
        default:
          throw new IndexOutOfBoundsException();
      }
    }
  }
}
