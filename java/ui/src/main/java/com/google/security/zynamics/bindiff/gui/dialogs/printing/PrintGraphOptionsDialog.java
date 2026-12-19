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

package com.google.security.zynamics.bindiff.gui.dialogs.printing;

import com.google.security.zynamics.bindiff.gui.dialogs.BaseDialog;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

/** Edits a copy of the print options; cancelling leaves the preview unchanged. */
public class PrintGraphOptionsDialog extends BaseDialog {
  private final JTextField rows = new JTextField(5);
  private final JTextField columns = new JTextField(5);
  private final JTextField title = new JTextField(16);
  private final JTextField fontSize = new JTextField(5);
  private final JComboBox<String> area = new JComboBox<>(new String[] {"Graph", "View"});
  private final JCheckBox coordinates = new JCheckBox("Show poster coordinates");
  private final JButton textColor = new JButton("Text color");
  private final JButton barColor = new JButton("Title bar color");
  private Color text;
  private Color bar;
  private GraphPrintOptions result;

  PrintGraphOptionsDialog(Window parent, GraphPrintOptions options, boolean hasViewport) {
    super(parent, "Print Options");
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    rows.setText(Integer.toString(options.rows));
    columns.setText(Integer.toString(options.columns));
    title.setText(options.title);
    fontSize.setText(Integer.toString(options.fontSize));
    area.setSelectedIndex(hasViewport && options.viewport ? 1 : 0);
    area.setEnabled(hasViewport);
    coordinates.setSelected(options.coordinates);
    text = options.textColor;
    bar = options.barColor;
    textColor.addActionListener(
        e -> {
          Color chosen = JColorChooser.showDialog(this, "Text color", text);
          if (chosen != null) {
            text = chosen;
            showColor(textColor, text);
          }
        });
    barColor.addActionListener(
        e -> {
          Color chosen = JColorChooser.showDialog(this, "Title bar color", bar);
          if (chosen != null) {
            bar = chosen;
            showColor(barColor, bar);
          }
        });
    showColor(textColor, text);
    showColor(barColor, bar);
    JPanel general = new JPanel(new GridLayout(0, 2, 6, 6));
    general.add(new JLabel("Poster rows"));
    general.add(rows);
    general.add(new JLabel("Poster columns"));
    general.add(columns);
    general.add(new JLabel("Clip area"));
    general.add(area);
    general.add(coordinates);
    JPanel titlePanel = new JPanel(new GridLayout(0, 2, 6, 6));
    titlePanel.add(new JLabel("Title"));
    titlePanel.add(title);
    titlePanel.add(new JLabel("Font size"));
    titlePanel.add(fontSize);
    titlePanel.add(textColor);
    titlePanel.add(barColor);
    JTabbedPane tabs = new JTabbedPane();
    tabs.addTab("General", general);
    tabs.addTab("Title", titlePanel);
    JButton ok = new JButton("OK");
    JButton cancel = new JButton("Cancel");
    ok.addActionListener(e -> accept());
    cancel.addActionListener(e -> dispose());
    JPanel buttons = new JPanel();
    buttons.add(ok);
    buttons.add(cancel);
    JPanel panel = new JPanel(new BorderLayout(8, 8));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    panel.add(tabs, BorderLayout.CENTER);
    panel.add(buttons, BorderLayout.SOUTH);
    add(panel);
    getRootPane().setDefaultButton(ok);
    pack();
    setLocationRelativeTo(parent);
  }

  private static void showColor(JButton button, Color color) {
    button.setBackground(color);
    button.setOpaque(true);
    int brightness = color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114;
    button.setForeground(brightness < 128000 ? Color.WHITE : Color.BLACK);
  }

  private void accept() {
    try {
      result =
          new GraphPrintOptions(
              Integer.parseInt(rows.getText().trim()),
              Integer.parseInt(columns.getText().trim()),
              area.getSelectedIndex() == 1,
              coordinates.isSelected(),
              title.getText(),
              text,
              bar,
              Integer.parseInt(fontSize.getText().trim()));
      dispose();
    } catch (IllegalArgumentException e) {
      JOptionPane.showMessageDialog(
          this,
          e instanceof NumberFormatException ? "Enter positive whole numbers." : e.getMessage(),
          "Print Options",
          JOptionPane.WARNING_MESSAGE);
    }
  }

  GraphPrintOptions result() {
    return result;
  }
}
