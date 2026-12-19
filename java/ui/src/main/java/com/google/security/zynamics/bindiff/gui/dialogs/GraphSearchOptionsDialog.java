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

package com.google.security.zynamics.bindiff.gui.dialogs;

import java.awt.Component;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Edits a copy of the Search menu state; cancel leaves both options and results intact. */
public final class GraphSearchOptionsDialog {
  private GraphSearchOptionsDialog() {}

  public static void show(Component parent, List<JCheckBoxMenuItem> options) {
    var panel = new JPanel(new GridLayout(0, 2, 6, 6));
    var boxes = new ArrayList<JCheckBox>();
    for (var option : options) {
      var box = new JCheckBox(option.getText(), option.isSelected());
      boxes.add(box);
      panel.add(box);
    }
    var defaults = new JButton("Set Defaults");
    defaults.addActionListener(e -> boxes.forEach(box -> box.setSelected(false)));
    panel.add(defaults);
    if (JOptionPane.showConfirmDialog(
            parent,
            panel,
            "Search Options",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE)
        == JOptionPane.OK_OPTION) {
      for (int i = 0; i < options.size(); i++) {
        options.get(i).setSelected(boxes.get(i).isSelected());
      }
    }
  }
}
