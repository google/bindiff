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
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;
import javax.swing.undo.UndoManager;

/** Keeps drafts local until the user confirms the edit. */
final class GraphCommentEditor extends JPanel {
  private static final class Entry {
    final String label;
    String applied;
    final Consumer<String> apply;
    PlainDocument document;
    UndoManager undo;
    int dot;
    int mark;

    Entry(String label, String text, Consumer<String> apply) {
      this.label = label;
      this.applied = text;
      this.apply = apply;
    }

    PlainDocument document() {
      if (document == null) {
        document = new PlainDocument();
        try {
          document.insertString(0, applied, null);
        } catch (BadLocationException impossible) {
          throw new IllegalStateException(impossible);
        }
        undo = new UndoManager();
        undo.setLimit(100);
        document.addUndoableEditListener(undo);
      }
      return document;
    }

    String text() {
      if (document == null) {
        return applied;
      }
      try {
        return document.getText(0, document.getLength());
      } catch (BadLocationException impossible) {
        throw new IllegalStateException(impossible);
      }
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
    bindHistory();
    entries.addActionListener(event -> changeLocation());
    changeLocation();
    add(entries, BorderLayout.NORTH);
    add(new JScrollPane(editor), BorderLayout.CENTER);
  }

  private void bindHistory() {
    var undo =
        new AbstractAction() {
          @Override
          public void actionPerformed(ActionEvent event) {
            if (current != null && current.undo != null && current.undo.canUndo()) {
              current.undo.undo();
            }
          }
        };
    var redo =
        new AbstractAction() {
          @Override
          public void actionPerformed(ActionEvent event) {
            if (current != null && current.undo != null && current.undo.canRedo()) {
              current.undo.redo();
            }
          }
        };
    for (int modifier : new int[] {InputEvent.CTRL_DOWN_MASK, InputEvent.META_DOWN_MASK}) {
      bindHistoryKey(KeyStroke.getKeyStroke(KeyEvent.VK_Z, modifier), "comment-undo", undo);
      bindHistoryKey(
          KeyStroke.getKeyStroke(KeyEvent.VK_Z, modifier | InputEvent.SHIFT_DOWN_MASK),
          "comment-redo",
          redo);
    }
    bindHistoryKey(
        KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), "comment-redo", redo);
  }

  private void bindHistoryKey(KeyStroke key, String name, AbstractAction action) {
    editor.getInputMap().put(key, name);
    editor.getActionMap().put(name, action);
    getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(key, name);
    getActionMap().put(name, action);
  }

  private void changeLocation() {
    var next = entries.getItemAt(entries.getSelectedIndex());
    if (next == current) {
      return;
    }
    if (current != null) {
      current.dot = editor.getCaret().getDot();
      current.mark = editor.getCaret().getMark();
    }
    current = next;
    if (current != null) {
      editor.setDocument(current.document());
      editor.getCaret().setDot(current.mark);
      editor.getCaret().moveDot(current.dot);
    }
  }

  boolean applyChanges() {
    boolean changed = false;
    for (int i = 0; i < entries.getItemCount(); i++) {
      var entry = entries.getItemAt(i);
      var text = entry.text();
      if (!text.equals(entry.applied)) {
        entry.apply.accept(text);
        entry.applied = text;
        changed = true;
      }
    }
    return changed;
  }
}
