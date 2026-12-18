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

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.gui.dialogs.GraphSearchOptionsDialog;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands.SearchOption;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.JumpToAddressAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SearchAction;
import com.google.security.zynamics.bindiff.utils.GuiUtils;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JSeparator;
import javax.swing.JToolBar;

public class SearchMenu extends JMenu {

  private final JMenuItem results;
  private final JMenuItem clear;
  private final List<JCheckBoxMenuItem> options = new ArrayList<>();

  public SearchMenu(final GraphViewCommands controller) {
    super("Search");
    setMnemonic('A');

    final int CTRL_MASK = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    checkNotNull(controller);

    final JMenuItem jumpToPrimaryAddress =
        GuiUtils.buildMenuItem(
            "Jump to Primary Address",
            'P',
            KeyEvent.VK_J,
            CTRL_MASK,
            new JumpToAddressAction(controller, ESide.PRIMARY));

    final JMenuItem jumpToSecondaryAddress =
        GuiUtils.buildMenuItem(
            "Jump to Secondary Address",
            'S',
            KeyEvent.VK_J,
            CTRL_MASK | InputEvent.SHIFT_DOWN_MASK,
            new JumpToAddressAction(controller, ESide.SECONDARY));

    final JMenuItem search =
        GuiUtils.buildMenuItem(
            "Search", 'S', KeyEvent.VK_F, CTRL_MASK, new SearchAction(controller));

    add(search);
    add(new JSeparator());
    add(jumpToPrimaryAddress);
    add(jumpToSecondaryAddress);
    addSeparator();
    addOption(controller, "Regular Expression", SearchOption.REGEX);
    addOption(controller, "Case Sensitive", SearchOption.CASE_SENSITIVE);
    addOption(controller, "Visible Only", SearchOption.VISIBLE_ONLY);
    addOption(controller, "Selected Only", SearchOption.SELECTED_ONLY);
    addSeparator();
    results =
        add(
            GuiUtils.buildMenuItem(
                "Search Results...", 'R', event -> controller.showSearchResults()));
    clear = add(GuiUtils.buildMenuItem("Clear Results", 'C', event -> controller.clearSearch()));
    setResultsAvailable(false);
  }

  private void addOption(GraphViewCommands controller, String name, SearchOption option) {
    var item = new JCheckBoxMenuItem(name);
    item.addItemListener(e -> controller.setSearchOption(option, item.isSelected()));
    options.add(item);
    add(item);
  }

  public JToolBar createToolbar() {
    var bar = new JToolBar();
    bar.setFloatable(false);
    var show = new JButton("Results");
    show.setToolTipText("Search Results");
    var reset = new JButton(ResourceUtils.getImageIcon("data/buttonicons/clear.png"));
    reset.setToolTipText("Clear Search Results");
    var settings = new JButton(ResourceUtils.getImageIcon("data/buttonicons/options.png"));
    settings.setToolTipText("Search Settings");
    for (var button : List.of(show, reset, settings)) {
      button.setMargin(new Insets(1, 3, 1, 3));
      bar.add(button);
    }
    show.addActionListener(e -> results.doClick(0));
    reset.addActionListener(e -> clear.doClick(0));
    settings.addActionListener(e -> GraphSearchOptionsDialog.show(bar, options));
    show.setEnabled(results.isEnabled());
    reset.setEnabled(clear.isEnabled());
    results.addPropertyChangeListener("enabled", e -> show.setEnabled(results.isEnabled()));
    clear.addPropertyChangeListener("enabled", e -> reset.setEnabled(clear.isEnabled()));
    return bar;
  }

  public void setResultsAvailable(boolean available) {
    results.setEnabled(available);
    clear.setEnabled(available);
  }
}
