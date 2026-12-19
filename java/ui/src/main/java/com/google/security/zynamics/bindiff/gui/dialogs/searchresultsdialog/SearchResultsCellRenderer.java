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

import com.google.security.zynamics.bindiff.graph.searchers.SearchResult;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.bindiff.resources.Fonts;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.TableCellRenderer;

/** Render the match as plain text even when the source label looks like HTML. */
public final class SearchResultsCellRenderer extends JTextField implements TableCellRenderer {
  public SearchResultsCellRenderer() {
    setEditable(false);
    setFont(Fonts.NORMAL_FONT);
    setBorder(BorderFactory.createEmptyBorder(1, 4, 1, 4));
    setSelectionColor(Colors.SEARCH_HIGHLIGHT_COLOR);
    setSelectedTextColor(java.awt.Color.BLACK);
  }

  @Override
  public Component getTableCellRendererComponent(
      JTable table, Object value, boolean selected, boolean focus, int row, int column) {
    var hit = (SearchResult) value;
    setBackground(selected ? table.getSelectionBackground() : table.getBackground());
    setForeground(selected ? table.getSelectionForeground() : table.getForeground());
    setText(hit.getText());
    select(hit.getPosition(), hit.getPosition() + hit.getLength());
    getCaret().setSelectionVisible(true);
    return this;
  }
}
