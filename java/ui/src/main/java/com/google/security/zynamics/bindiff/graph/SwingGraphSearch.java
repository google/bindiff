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

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.gui.dialogs.searchresultsdialog.SearchResultsDialog;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.google.security.zynamics.zylib.gui.CHexFormatter;
import com.google.security.zynamics.zylib.gui.comboboxes.memorybox.JMemoryBox;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.regex.PatternSyntaxException;
import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicComboBoxEditor;

/** Tab-local search and jump fields with independent histories. */
final class SwingGraphSearch extends JPanel {
  private final JComboBox<String> mode =
      new JComboBox<>(new String[] {"Search", "Primary address", "Secondary address"});
  private final JPanel fields = new JPanel(new CardLayout());
  private final JTextField[] editors = {
    new JTextField(),
    new JFormattedTextField(new CHexFormatter(16)),
    new JFormattedTextField(new CHexFormatter(16))
  };
  private final Color searchBackground = editors[0].getBackground();
  private SwingGraphViews views;
  private SearchResultsDialog dialog;
  private boolean restoreDialog;

  SwingGraphSearch(SwingGraphViews controller) {
    super(new BorderLayout());
    this.views = controller;
    mode.getAccessibleContext().setAccessibleName("Search mode");
    for (int i = 0; i < editors.length; i++) {
      var field = editors[i];
      var history = new JMemoryBox(50);
      history.setPrototypeDisplayValue("0000000000000000");
      history.setEditor(
          new BasicComboBoxEditor() {
            @Override
            protected JTextField createEditorComponent() {
              return field;
            }
          });
      String name = mode.getItemAt(i);
      field.getAccessibleContext().setAccessibleName(name);
      field.setToolTipText(name);
      fields.add(history, name);
      var background = field.getBackground();
      ESide side = i == 0 ? null : i == 1 ? ESide.PRIMARY : ESide.SECONDARY;
      var navigate =
          new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
              if (views == null) {
                return;
              }
              String query = field.getText();
              if (!query.isEmpty()
                  && (history.getItemCount() == 0 || !query.equals(history.getItemAt(0)))) {
                history.add(query);
                field.setCaretPosition(query.length());
              }
              boolean found;
              if (side == null) {
                try {
                  found =
                      views.findText(
                          query,
                          (event.getModifiers() & ActionEvent.CTRL_MASK) != 0,
                          (event.getModifiers() & ActionEvent.SHIFT_MASK) != 0);
                } catch (PatternSyntaxException invalid) {
                  field.setBackground(Colors.GRAY224);
                  field.setToolTipText("Invalid regular expression: " + invalid.getDescription());
                  return;
                }
              } else {
                found = query.isEmpty() || views.jumpToAddress(side, new CAddress(query, 16));
              }
              field.setBackground(found ? background : Colors.GRAY224);
              field.setToolTipText(found ? name : "No match");
            }
          };
      field.getActionMap().put("navigate", navigate);
      int shift = InputEvent.SHIFT_DOWN_MASK;
      int ctrl = InputEvent.CTRL_DOWN_MASK;
      for (int mask : i == 0 ? new int[] {0, shift, ctrl, shift | ctrl} : new int[] {0}) {
        field.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, mask), "navigate");
      }
    }
    mode.addActionListener(
        event -> {
          ((CardLayout) fields.getLayout()).show(fields, mode.getItemAt(mode.getSelectedIndex()));
          editors[mode.getSelectedIndex()].requestFocusInWindow();
        });
    add(mode, BorderLayout.WEST);
    add(fields, BorderLayout.CENTER);
  }

  void showResults() {
    if (dialog == null) {
      dialog =
          new SearchResultsDialog(
              SwingUtilities.getWindowAncestor(this), views.searchResultsTable());
    }
    dialog.setVisible(true);
    dialog.toFront();
  }

  void setActive(boolean active) {
    if (dialog == null) {
      return;
    }
    if (!active && dialog.isVisible()) {
      restoreDialog = true;
      dialog.setVisible(false);
    } else if (active && restoreDialog) {
      restoreDialog = false;
      dialog.setVisible(true);
    }
  }

  void resetFeedback() {
    if (dialog != null) {
      dialog.dispose();
      dialog = null;
      restoreDialog = false;
    }
    editors[0].setBackground(searchBackground);
    editors[0].setToolTipText(mode.getItemAt(0));
  }

  void clear() {
    editors[0].setText("");
  }

  void focusText() {
    mode.setSelectedIndex(0);
  }

  void focusAddress(ESide side) {
    mode.setSelectedIndex(side == ESide.PRIMARY ? 1 : 2);
  }

  void dispose() {
    resetFeedback();
    views = null;
  }
}
