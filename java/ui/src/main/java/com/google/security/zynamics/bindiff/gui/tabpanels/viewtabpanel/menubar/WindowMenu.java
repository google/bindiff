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

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.viewpanel.CNormalViewPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.viewpanel.CombinedViewPanel;
import com.google.security.zynamics.bindiff.utils.GuiUtils;
import java.awt.event.KeyEvent;
import javax.swing.JMenu;
import javax.swing.JMenuItem;

public final class WindowMenu extends JMenu {
  private final JMenuItem primary;
  private final JMenuItem secondary;
  private final JMenuItem reset;
  private final boolean bothSides;

  public WindowMenu(
      CNormalViewPanel normal,
      CombinedViewPanel combined,
      GraphSettings settings,
      boolean bothSides) {
    super("Window");
    setMnemonic('W');
    this.bothSides = bothSides;
    primary =
        add(
            GuiUtils.buildMenuItem(
                "Show/Hide Primary",
                'P',
                KeyEvent.VK_F9,
                0,
                e -> {
                  settings.setFocusSide(ESide.PRIMARY);
                  normal.togglePrimaryPerspective();
                }));
    secondary =
        add(
            GuiUtils.buildMenuItem(
                "Show/Hide Secondary",
                'S',
                KeyEvent.VK_F10,
                0,
                e -> {
                  settings.setFocusSide(ESide.SECONDARY);
                  normal.toggleSecondaryPerspective();
                }));
    add(
        GuiUtils.buildMenuItem(
            "Show/Hide Overviews",
            'G',
            KeyEvent.VK_F11,
            0,
            e -> {
              if (combined.isVisible()) {
                combined.toggleGraphsPerspective();
              } else {
                normal.toggleGraphsPerspective();
              }
            }));
    addSeparator();
    reset =
        add(
            GuiUtils.buildMenuItem(
                "Reset Window Layout",
                'R',
                KeyEvent.VK_F12,
                0,
                e -> {
                  if (combined.isVisible()) {
                    combined.resetDefaultPerspective();
                  } else {
                    normal.resetDefaultPerspective();
                  }
                }));
  }

  public void resetLayout() {
    reset.doClick(0);
  }

  public void setCombinedView(boolean combined) {
    primary.setEnabled(bothSides && !combined);
    secondary.setEnabled(bothSides && !combined);
  }
}
