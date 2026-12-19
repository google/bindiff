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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.viewpanel;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphPanelLayout;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.border.EmptyBorder;

public class CNormalViewPanel extends JPanel {
  private final double defaultDividerLocation;

  private final JSplitPane mainSplitter = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
  private final GraphPanelLayout primaryPanel;
  private final GraphPanelLayout secondaryPanel;
  private boolean dividerInitialized;

  public CNormalViewPanel(GraphPanelLayout primary, GraphPanelLayout secondary, ESide missingSide) {
    super(new BorderLayout());
    primaryPanel = primary;
    secondaryPanel = secondary;
    defaultDividerLocation = missingSide == null ? 0.5 : missingSide == ESide.PRIMARY ? 0.0 : 1.0;
    if (missingSide != null) {
      // Focus borders would otherwise reopen the absent pane by a few pixels on resize.
      var absent = missingSide == ESide.PRIMARY ? primary : secondary;
      absent.setMinimumSize(new Dimension(0, 0));
    }

    mainSplitter.setBorder(new EmptyBorder(0, 0, 0, 0));
    mainSplitter.setLeftComponent(primaryPanel);
    mainSplitter.setRightComponent(secondaryPanel);
    mainSplitter.setMinimumSize(new Dimension(0, 0));
    mainSplitter.setOneTouchExpandable(true);
    mainSplitter.setDoubleBuffered(true);
    mainSplitter.setContinuousLayout(true);
    mainSplitter.setResizeWeight(defaultDividerLocation);
    add(mainSplitter, BorderLayout.CENTER);
  }

  @Override
  public void doLayout() {
    super.doLayout();
    // A proportional location set before the splitter has a width becomes negative.
    if (!dividerInitialized && mainSplitter.getWidth() > mainSplitter.getDividerSize()) {
      mainSplitter.setDividerLocation(defaultDividerLocation);
      mainSplitter.setLastDividerLocation(mainSplitter.getDividerLocation());
      dividerInitialized = true;
    }
  }

  public void resetDefaultPerspective() {
    primaryPanel.resetDefaultPerspective();
    secondaryPanel.resetDefaultPerspective();
    mainSplitter.setResizeWeight(defaultDividerLocation);
    mainSplitter.setDividerLocation(defaultDividerLocation);
  }

  public void toggleGraphsPerspective() {
    primaryPanel.toggleGraphsPerspective();
    secondaryPanel.toggleGraphsPerspective();
  }

  public void togglePrimaryPerspective() {
    if (mainSplitter.getRightComponent().getSize().width == 0.) {
      resetDefaultPerspective();
    } else {
      primaryPanel.setMainDividerLocationAndResizeWeight(0.2);
      mainSplitter.setResizeWeight(1.0);
      mainSplitter.setDividerLocation(1.0);
    }
  }

  public void toggleSecondaryPerspective() {
    if (mainSplitter.getDividerLocation() != 0) {
      secondaryPanel.setMainDividerLocationAndResizeWeight(0.8);
      mainSplitter.setResizeWeight(0.0);
      mainSplitter.setDividerLocation(0.0);
    } else {
      resetDefaultPerspective();
    }
  }
}
