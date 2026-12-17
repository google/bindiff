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
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.zylib.gui.zygraph.realizers.ECommentPlacement;
import java.awt.BorderLayout;
import java.util.function.Consumer;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Keeps drafts local until the user confirms the edit. */
final class GraphCommentEditor extends JPanel {
  private static final class Entry {
    final String label;
    final String original;
    final Consumer<String> apply;
    String draft;

    Entry(String label, String text, Consumer<String> apply) {
      this.label = label;
      this.original = text;
      this.draft = text;
      this.apply = apply;
    }

    @Override
    public String toString() {
      return label;
    }
  }

  private final JComboBox<Entry> entries = new JComboBox<>();
  private final JTextArea editor = new JTextArea(6, 45);
  private Entry current;

  GraphCommentEditor(RawCombinedBasicBlock block, ESide preferred) {
    super(new BorderLayout(0, 6));
    for (var side : ESide.values()) {
      var raw = block.getRawNode(side);
      if (raw == null) {
        continue;
      }
      String prefix = side == ESide.PRIMARY ? "Primary  " : "Secondary  ";
      var basic =
          new Entry(
              prefix + raw.getAddress().toHexString() + "  Block",
              raw.getComment(),
              raw::setComment);
      entries.addItem(basic);
      if (side == preferred) {
        entries.setSelectedItem(basic);
      }
      for (var instruction : raw) {
        String address = prefix + instruction.getAddress().toHexString();
        for (var placement : ECommentPlacement.values()) {
          String suffix = placement == ECommentPlacement.ABOVE_LINE ? "  Above" : "  End of line";
          entries.addItem(
              new Entry(
                  address + suffix,
                  instruction.getComment(placement),
                  text -> instruction.setComment(text, placement)));
        }
      }
    }
    entries.getAccessibleContext().setAccessibleName("Comment location");
    editor.getAccessibleContext().setAccessibleName("Comment");
    entries.addActionListener(event -> changeLocation());
    changeLocation();
    add(entries, BorderLayout.NORTH);
    add(new JScrollPane(editor), BorderLayout.CENTER);
  }

  private void changeLocation() {
    if (current != null) {
      current.draft = editor.getText();
    }
    current = entries.getItemAt(entries.getSelectedIndex());
    editor.setText(current.draft);
    editor.setCaretPosition(0);
  }

  boolean applyChanges() {
    current.draft = editor.getText();
    boolean changed = false;
    for (int i = 0; i < entries.getItemCount(); i++) {
      var entry = entries.getItemAt(i);
      if (!entry.draft.equals(entry.original)) {
        entry.apply.accept(entry.draft);
        changed = true;
      }
    }
    return changed;
  }
}
