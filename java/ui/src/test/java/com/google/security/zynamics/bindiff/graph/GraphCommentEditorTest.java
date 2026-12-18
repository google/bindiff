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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawInstruction;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.gui.zygraph.realizers.ECommentPlacement;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.TreeMap;
import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.Test;

public final class GraphCommentEditorTest {
  private static RawBasicBlock block(ESide side, String comment) {
    var instruction =
        new RawInstruction(new CAddress(2), "nop", 3, new byte[0], new long[0], List.of());
    instruction.setComment("before", ECommentPlacement.ABOVE_LINE);
    var instructions = new TreeMap<IAddress, RawInstruction>();
    instructions.put(instruction.getAddress(), instruction);
    var block =
        new RawBasicBlock(
            new CAddress(1), "function", new CAddress(1), instructions, side, EMatchState.MATCHED);
    block.setComment(comment);
    return block;
  }

  private static JTextArea text(GraphCommentEditor editor) {
    return (JTextArea) ((JScrollPane) editor.getComponent(1)).getViewport().getView();
  }

  private static void select(GraphCommentEditor editor, int index) {
    ((JComboBox<?>) editor.getComponent(0)).setSelectedIndex(index);
  }

  private static void key(Component target, int code, int modifiers) {
    var event =
        new KeyEvent(target, KeyEvent.KEY_PRESSED, 1L, modifiers, code, KeyEvent.CHAR_UNDEFINED);
    assertTrue("shortcut should be handled", SwingUtilities.processKeyBindings(event));
  }

  @Test
  public void historiesAndCaretsAreIndependentAcrossLocations() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var left = block(ESide.PRIMARY, "original block");
          var right = block(ESide.SECONDARY, "other block");
          var pair = new RawCombinedBasicBlock(left, right, null, new CAddress(1), new CAddress(1));
          var panel = new GraphCommentEditor(pair, ESide.PRIMARY);
          var area = text(panel);
          int ctrl = InputEvent.CTRL_DOWN_MASK;

          key(area, KeyEvent.VK_Z, ctrl);
          assertEquals("original block", area.getText());
          area.append(" edited");
          area.setCaretPosition(8);
          area.moveCaretPosition(3);
          select(panel, 1);
          assertEquals("before", area.getText());
          key(area, KeyEvent.VK_Z, ctrl);
          assertEquals("before", area.getText());
          area.append(" instruction");
          select(panel, 2);
          assertEquals("", area.getText());
          key(area, KeyEvent.VK_Z, ctrl);
          assertEquals("", area.getText());
          area.append("end");
          select(panel, 3);
          assertEquals("other block", area.getText());
          area.append(" right");
          select(panel, 0);
          assertEquals("original block edited", area.getText());
          assertEquals(3, area.getCaret().getDot());
          assertEquals(8, area.getCaret().getMark());
          key(area, KeyEvent.VK_Z, ctrl);
          assertEquals("original block", area.getText());
          key(area, KeyEvent.VK_Y, ctrl);
          assertEquals("original block edited", area.getText());
          key(area, KeyEvent.VK_Z, ctrl);
          area.append(" branch");
          key(area, KeyEvent.VK_Z, ctrl | InputEvent.SHIFT_DOWN_MASK);
          assertEquals("original block branch", area.getText());
          select(panel, 1);
          assertEquals("before instruction", area.getText());
          key(area, KeyEvent.VK_Z, InputEvent.META_DOWN_MASK);
          assertEquals("before", area.getText());
          key(area, KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
          assertEquals("before instruction", area.getText());
          assertEquals("original block", left.getComment());
          assertEquals("other block", right.getComment());
          assertEquals(
              "before",
              left.getInstruction(new CAddress(2)).getComment(ECommentPlacement.ABOVE_LINE));

          assertTrue(panel.applyChanges());
          assertEquals("original block branch", left.getComment());
          assertEquals("other block right", right.getComment());
          var instruction = left.getInstruction(new CAddress(2));
          assertEquals("before instruction", instruction.getComment(ECommentPlacement.ABOVE_LINE));
          assertEquals("end", instruction.getComment(ECommentPlacement.BEHIND_LINE));
        });
  }

  @Test
  public void multilineCommandsStayInTheSelectedDraft() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var block = block(ESide.PRIMARY, "abc\ndef");
          var panel =
              new GraphCommentEditor(
                  new RawCombinedBasicBlock(block, null, null, new CAddress(1), null),
                  ESide.PRIMARY);
          var area = text(panel);
          area.setSize(300, 150);
          area.setCaretPosition(4);
          key(area, KeyEvent.VK_BACK_SPACE, 0);
          assertEquals("abcdef", area.getText());
          key(area, KeyEvent.VK_ENTER, 0);
          assertEquals("abc\ndef", area.getText());
          area.setCaretPosition(3);
          key(area, KeyEvent.VK_DELETE, 0);
          assertEquals("abcdef", area.getText());
          key(area, KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
          assertEquals("abc\ndef", area.getText());
          key(area, KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK);
          assertEquals("abc\ndef", area.getSelectedText());
          var local = new java.awt.datatransfer.Clipboard("test");
          var transfer = area.getTransferHandler();
          transfer.exportToClipboard(area, local, javax.swing.TransferHandler.MOVE);
          assertEquals("", area.getText());
          assertTrue(transfer.importData(area, local.getContents(null)));
          assertEquals("abc\ndef", area.getText());
          select(panel, 1);
          assertEquals("before", area.getText());
          assertEquals("abc\ndef", block.getComment());
          assertFalse(panel.applyChanges());
        });
  }

  @Test
  public void repeatedApplyTracksTheLastAppliedDraft() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var block = block(ESide.PRIMARY, "original");
          var panel =
              new GraphCommentEditor(
                  new RawCombinedBasicBlock(block, null, null, new CAddress(1), null),
                  ESide.PRIMARY);
          var area = text(panel);
          area.setText("changed\nsecond line");
          assertTrue(panel.applyChanges());
          assertEquals("changed\nsecond line", block.getComment());
          assertFalse(panel.applyChanges());
          area.setText("original");
          assertTrue(panel.applyChanges());
          assertEquals("original", block.getComment());
          assertFalse(panel.applyChanges());
        });
  }

  @Test
  public void cancelAndLocalShortcutsDoNotChangeModelOrTriggerGraphActions() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var block = block(ESide.PRIMARY, "saved");
          var panel =
              new GraphCommentEditor(
                  new RawCombinedBasicBlock(block, null, null, new CAddress(1), null),
                  ESide.PRIMARY);
          var graph = new JPanel();
          graph.add(panel);
          int[] graphActions = {0};
          var stroke = KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
          graph
              .getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
              .put(stroke, "graph-undo");
          graph
              .getActionMap()
              .put(
                  "graph-undo",
                  new AbstractAction() {
                    @Override
                    public void actionPerformed(ActionEvent event) {
                      graphActions[0]++;
                    }
                  });
          var area = text(panel);
          key(area, KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
          area.append(" draft");
          // The location selector can receive focus too; its shortcut must stay local.
          key(panel.getComponent(0), KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
          assertEquals("saved", area.getText());
          key(area, KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK);
          assertEquals("saved draft", area.getText());
          assertEquals(0, graphActions[0]);
          // Cancel means discarding the editor without calling applyChanges.
          assertEquals("saved", block.getComment());
          var reopened =
              new GraphCommentEditor(
                  new RawCombinedBasicBlock(block, null, null, new CAddress(1), null),
                  ESide.PRIMARY);
          key(text(reopened), KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK);
          assertEquals("saved", text(reopened).getText());
          assertFalse(reopened.applyChanges());
        });
  }
}
