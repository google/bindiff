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

import com.google.security.zynamics.bindiff.gui.tabpanels.projecttabpanel.actions.ZoomInAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.projecttabpanel.actions.ZoomOutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.CircularGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.FitGraphContentAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.HierarchicalGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.OrthogonalGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.ZoomToSelectedAction;
import com.google.security.zynamics.bindiff.utils.GuiUtils;
import java.awt.Toolkit;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.JMenu;

public final class GraphsMenu extends JMenu {
  public GraphsMenu(GraphViewCommands controller, ActionListener settings) {
    super("Graphs");
    setMnemonic('G');
    int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    int shifted = shortcut | InputEvent.SHIFT_DOWN_MASK;
    add(
        GuiUtils.buildMenuItem(
            "Hierarchical Layout",
            'H',
            KeyEvent.VK_H,
            shifted,
            new HierarchicalGraphLayoutAction(controller)));
    add(
        GuiUtils.buildMenuItem(
            "Orthogonal Layout",
            'L',
            KeyEvent.VK_O,
            shifted,
            new OrthogonalGraphLayoutAction(controller)));
    add(
        GuiUtils.buildMenuItem(
            "Circular Layout",
            'C',
            KeyEvent.VK_C,
            shifted,
            new CircularGraphLayoutAction(controller)));
    addSeparator();
    add(
        GuiUtils.buildMenuItem(
            "Fit Graph", 'F', KeyEvent.VK_M, shifted, new FitGraphContentAction(controller)));
    add(
        GuiUtils.buildMenuItem(
            "Zoom to Selected", 'Z', KeyEvent.VK_S, shifted, new ZoomToSelectedAction(controller)));
    add(
        GuiUtils.buildMenuItem(
            "Zoom in", 'I', KeyEvent.VK_PLUS, shortcut, new ZoomInAction(controller)));
    add(
        GuiUtils.buildMenuItem(
            "Zoom out", 'O', KeyEvent.VK_MINUS, shortcut, new ZoomOutAction(controller)));
    addSeparator();
    add(GuiUtils.buildMenuItem("Graph Settings...", 'G', KeyEvent.VK_F2, 0, settings));
  }
}
