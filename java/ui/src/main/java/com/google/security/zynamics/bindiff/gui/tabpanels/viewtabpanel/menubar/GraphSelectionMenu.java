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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.menubar;

import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.DeselectLeafsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.DeselectPeripheryAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.DeselectRootsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.InverseSelectionAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.RedoLastSelectionAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectAncestorsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectChildrenAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectNeighboursAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectParentsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectSuccessorsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.UndoLastSelectionAction;
import com.google.security.zynamics.bindiff.utils.GuiUtils;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JSeparator;

public final class GraphSelectionMenu {
  private GraphSelectionMenu() {}

  public static void addActions(JMenu menu, GraphViewCommands controller) {
    int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    final JMenuItem undoLastSelection =
        GuiUtils.buildMenuItem(
            "Undo Selection", 'U', KeyEvent.VK_Z, mask, new UndoLastSelectionAction(controller));

    final JMenuItem redoLastSelection =
        GuiUtils.buildMenuItem(
            "Redo Selection", 'R', KeyEvent.VK_Y, mask, new RedoLastSelectionAction(controller));

    final JMenuItem selectAncestors =
        GuiUtils.buildMenuItem("Select Ancestors", 'A', new SelectAncestorsAction(controller));
    final JMenuItem selectSuccessors =
        GuiUtils.buildMenuItem("Select Successors", 'S', new SelectSuccessorsAction(controller));
    final JMenuItem inverseSelection =
        GuiUtils.buildMenuItem(
            "Invert Selection",
            'I',
            KeyEvent.VK_I,
            mask | InputEvent.SHIFT_DOWN_MASK,
            new InverseSelectionAction(controller));

    final JMenuItem selectNeighbours =
        GuiUtils.buildMenuItem("Select Neighbors", 'N', new SelectNeighboursAction(controller));
    final JMenuItem deselectPeriphery =
        GuiUtils.buildMenuItem("Deselect Periphery", 'D', new DeselectPeripheryAction(controller));
    final JMenuItem selectParents =
        GuiUtils.buildMenuItem("Select Parents", 'P', new SelectParentsAction(controller));
    final JMenuItem selectChildren =
        GuiUtils.buildMenuItem("Select Children", 'C', new SelectChildrenAction(controller));
    final JMenuItem deselectRoots =
        GuiUtils.buildMenuItem("Deselect Roots", 'R', new DeselectRootsAction(controller));

    final JMenuItem deselectLeafs =
        GuiUtils.buildMenuItem("Deselect Leafs", 'L', new DeselectLeafsAction(controller));

    menu.add(undoLastSelection);
    menu.add(redoLastSelection);
    menu.addSeparator();
    menu.add(selectAncestors);
    menu.add(selectSuccessors);
    menu.add(inverseSelection);
    menu.add(new JSeparator());
    menu.add(selectNeighbours);
    menu.add(deselectPeriphery);
    menu.add(new JSeparator());
    menu.add(selectParents);
    menu.add(selectChildren);
    menu.add(deselectRoots);
    menu.add(deselectLeafs);
  }
}
