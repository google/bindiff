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

package com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog;

import static com.google.security.zynamics.bindiff.enums.ESide.PRIMARY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.ConditionCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.indegrees.InDegreeCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.nodecolor.ColorCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.outdegree.OutDegreeCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.recursion.RecursionCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.selection.SelectionCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.text.TextCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.visibility.VisibilityCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.criterion.Criterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.criterion.CriterionExecutor;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressionmodel.CriterionTree;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressionmodel.CriterionTreeNode;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressiontree.ExpressionTreeActionProvider;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressiontree.JCriterionTree;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.operators.AndCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.operators.NotCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.operators.OrCriterion;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCall;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.google.security.zynamics.zylib.gui.ColorPanel.ColorPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.regex.PatternSyntaxException;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.Test;

public final class CriteriaTest {
  private static <T> T control(Container panel, Class<T> type) {
    return control(panel, type, item -> true);
  }

  private static <T> T control(Container panel, Class<T> type, Predicate<T> matches) {
    for (Component child : panel.getComponents()) {
      if (type.isInstance(child) && matches.test(type.cast(child))) {
        return type.cast(child);
      }
      if (child instanceof Container) {
        T result = control((Container) child, type, matches);
        if (result != null) {
          return result;
        }
      }
    }
    return null;
  }

  private static RawFunction node(int address) {
    return new RawFunction(new CAddress(address), "Function", EFunctionType.NORMAL, PRIMARY);
  }

  private static void assertBothStates(
      ConditionCriterion criterion, RawFunction yes, RawFunction no) {
    var before = criterion.predicate();
    assertTrue(before.test(yes));
    assertFalse(before.test(no));
    control(criterion.getCriterionPanel(), JComboBox.class).setSelectedIndex(1);
    var after = criterion.predicate();
    assertFalse(after.test(yes));
    assertTrue(after.test(no));
    assertTrue(before.test(yes));
  }

  @Test
  public void modelConditionsUseCurrentValuesAndCountParallelEdges() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var a = node(1);
          var b = node(2);
          a.setSelected(true);
          b.setVisible(false);
          a.setColor(Color.BLUE);
          b.setColor(Color.GREEN);
          new RawCall(a, a, new CAddress(1), PRIMARY);
          new RawCall(a, b, new CAddress(2), PRIMARY);
          new RawCall(a, b, new CAddress(3), PRIMARY);
          assertBothStates(new SelectionCriterion(), a, b);
          assertBothStates(new VisibilityCriterion(), a, b);
          assertBothStates(new RecursionCriterion(), a, b);

          var color = new ColorCriterion(() -> List.of(Color.BLUE, Color.GREEN));
          assertTrue(color.predicate().test(a));
          assertFalse(color.predicate().test(b));
          var in = new InDegreeCriterion();
          var out = new OutDegreeCriterion();
          for (var condition : List.of(in, out)) {
            var panel = condition.getCriterionPanel();
            control(panel, JComboBox.class).setSelectedItem("=");
            control(panel, JTextField.class).setText(condition == in ? "2" : "3");
          }
          assertTrue(in.predicate().test(b));
          assertFalse(in.predicate().test(a));
          assertTrue(out.predicate().test(a));
          assertFalse(out.predicate().test(b));
        });
  }

  private static CriterionTreeNode child(
      CriterionTree tree, CriterionTreeNode parent, Criterion criterion) {
    var item = new CriterionTreeNode(criterion);
    tree.appendNode(parent, item);
    return item;
  }

  @Test
  public void refreshPaletteWithoutChangingTheCriterion() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var colors = new AtomicReference<>(List.of(Color.BLUE));
          var choices = new CriteriaFactory(colors::get, node -> "").getConditions();
          var tree = new CriterionTree();
          var ui = new JCriterionTree(tree, choices);
          var actions = new ExpressionTreeActionProvider(ui, tree);
          ui.getModel()
              .setRoot(
                  new com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressiontree
                      .nodes.CriterionTreeNode(tree.getRootCriterion(), choices, actions));
          var content = new JPanel();
          var updater = new DialogUpdater(ui, tree, content, new JButton(), new JButton());
          try {
            var color = (ColorCriterion) choices.get(1).createCriterion();
            ui.setCurrentCriterionPath(ui.getSelectionPath());
            actions.appendCriterion(color);
            assertEquals(Color.BLUE, color.getColor());
            colors.set(List.of(Color.ORANGE));
            updater.refreshSelection();
            assertEquals(Color.BLUE, color.getColor());
            var swatch = control(content, ColorPanel.class, c -> Color.ORANGE.equals(c.getColor()));
            assertNotNull(swatch);
            swatch.dispatchEvent(
                new MouseEvent(
                    swatch, MouseEvent.MOUSE_PRESSED, 1, 0, 1, 1, 1, false, MouseEvent.BUTTON1));
            assertEquals(Color.ORANGE, color.getColor());
          } finally {
            updater.delete();
            ui.delete();
          }
        });
  }

  @Test
  public void validateCompleteExpressionBeforeMatching() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var tree = new CriterionTree();
          assertThrows(IllegalArgumentException.class, () -> CriterionExecutor.compile(tree));
          var all = new CriterionTreeNode(new AndCriterion());
          tree.appendNode(all);
          var either = child(tree, all, new OrCriterion());
          child(tree, either, new SelectionCriterion());
          var text = new TextCriterion(node -> "left\nExample\nright");
          child(tree, either, text);
          var not = child(tree, all, new NotCriterion());
          assertThrows(IllegalArgumentException.class, () -> CriterionExecutor.compile(tree));
          child(tree, not, new RecursionCriterion());

          var field = control(text.getCriterionPanel(), JTextField.class);
          field.setText("EXAMPLE");
          var raw = node(1);
          assertTrue(CriterionExecutor.compile(tree).test(raw));
          var toggles = (JPanel) control(text.getCriterionPanel(), JCheckBox.class).getParent();
          ((JCheckBox) toggles.getComponent(0)).doClick(0);
          assertFalse(CriterionExecutor.compile(tree).test(raw));
          ((JCheckBox) toggles.getComponent(1)).doClick(0);
          field.setText("^Ex.*le$");
          assertTrue(CriterionExecutor.compile(tree).test(raw));
          field.setText("(?=Ex)");
          assertFalse(CriterionExecutor.compile(tree).test(raw));
          raw.setSelected(true);
          assertTrue(CriterionExecutor.compile(tree).test(raw));
          field.setText("[");
          assertThrows(PatternSyntaxException.class, () -> CriterionExecutor.compile(tree));
          assertTrue(raw.isSelected());
        });
  }

  @Test
  public void editConditionsUsingTheDialogTree() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var conditions =
              new CriteriaFactory(() -> List.of(Color.WHITE), node -> "text").getConditions();
          assertEquals(7, conditions.size());
          for (var creator : conditions) {
            var criterion = creator.createCriterion();
            assertNotNull(criterion.getCriterionPanel());
            assertFalse(criterion.getCriterionDescription().isEmpty());
            assertTrue(criterion.getIcon().getIconWidth() > 0);
          }
          var tree = new CriterionTree();
          var ui = new JCriterionTree(tree, conditions);
          var actions = new ExpressionTreeActionProvider(ui, tree);
          var root =
              new com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressiontree
                  .nodes.CriterionTreeNode(tree.getRootCriterion(), conditions, actions);
          ui.getModel().setRoot(root);
          var box = new ConditionBox(conditions);
          var add = new JButton(new AddConditionButtonListener(ui, box, actions));
          var execute = new JButton();
          var updater = new DialogUpdater(ui, tree, new JPanel(), add, execute);
          try {
            assertEquals(0, ui.getLeadSelectionRow());
            assertTrue(add.isEnabled());
            box.setSelectedIndex(6);
            add.doClick(0);
            assertTrue(execute.isEnabled());
            assertFalse(CriterionExecutor.compile(tree).test(node(1)));
            ui.setCurrentCriterionPath(ui.getPathForRow(0));
            actions.insertCriterion(new OrCriterion());
            assertFalse(execute.isEnabled());
            box.setSelectedIndex(5);
            add.doClick(0);
            assertTrue(execute.isEnabled());
            assertTrue(CriterionExecutor.compile(tree).test(node(1)));
            ui.expandRow(1);
            assertEquals(4, ui.getRowCount());
            actions.remove(ui.getSelectionPath());
            assertFalse("one OR operand is incomplete", execute.isEnabled());
            assertEquals("remove only the selected child", 3, ui.getRowCount());
            ui.clearSelection();
            assertFalse("Add requires a parent", add.isEnabled());
            add.doClick(0);
            assertEquals(3, ui.getRowCount());
            actions.removeAll();
            assertFalse(execute.isEnabled());
            assertEquals(0, root.getChildCount());
          } finally {
            updater.delete();
            ui.delete();
          }
        });
  }
}
