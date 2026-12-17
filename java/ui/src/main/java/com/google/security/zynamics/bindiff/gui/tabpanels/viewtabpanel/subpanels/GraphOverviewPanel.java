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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels;

import static com.google.common.base.Preconditions.checkNotNull;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.TitledBorder;

public class GraphOverviewPanel extends JPanel {
  private static final long serialVersionUID = 1L;

  public GraphOverviewPanel(final JComponent overview) {
    super(new BorderLayout());

    checkNotNull(overview);

    setBorder(new TitledBorder(""));

    final JPanel borderPanel = new JPanel(new BorderLayout());
    borderPanel.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

    overview.setPreferredSize(new Dimension(200, 200));
    overview.setMinimumSize(new Dimension(0, 0)); // Allow the splitter to collapse and reopen.
    borderPanel.add(overview, BorderLayout.CENTER);

    add(borderPanel, BorderLayout.CENTER);
  }
}
