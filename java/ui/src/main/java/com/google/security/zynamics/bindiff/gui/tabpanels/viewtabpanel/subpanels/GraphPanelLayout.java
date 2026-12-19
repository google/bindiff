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

import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.resources.Colors;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.border.BevelBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.TitledBorder;

/** Split-pane arrangement shared by the graph views, independent of their rendering library. */
public class GraphPanelLayout extends JPanel {
  private static final long serialVersionUID = 1L;

  public static double COMBINED_MAIN_DIVIDER_WIDTH = 0.15;
  public static double PRIMARY_MAIN_DIVIDER_WIDTH = 0.30;
  public static double SECONDRAY_MAIN_DIVIDER_WIDTH = 0.70;

  public static double OVERVIEW_DIVIDER_HEIGHT = 0.25;
  public static double NODETREE_DIVIDER_WIDTH = 0.75;

  protected final EGraph graphType;

  private final GraphSplitter mainSplitter = new GraphSplitter(JSplitPane.HORIZONTAL_SPLIT);
  private final GraphSplitter overviewSplitter = new GraphSplitter(JSplitPane.VERTICAL_SPLIT);
  private final GraphSplitter treeSplitter = new GraphSplitter(JSplitPane.VERTICAL_SPLIT);
  private final JPanel canvasHolder = new JPanel(new BorderLayout());
  private final JPanel overviewHolder = new JPanel(new BorderLayout());

  protected GraphPanelLayout(final EGraph graphType) {
    super(new BorderLayout());
    this.graphType = graphType;
  }

  public static GraphPanelLayout create(
      EGraph graphType, Component canvas, Component overview, Component tree, Component history) {
    GraphPanelLayout panel = new GraphPanelLayout(graphType);
    panel.installComponents(canvas, overview, tree, history);
    return panel;
  }

  private static final class GraphSplitter extends JSplitPane {
    private boolean pendingReset;

    GraphSplitter(int orientation) {
      super(orientation);
      setBorder(new EmptyBorder(0, 0, 0, 0));
      setMinimumSize(new Dimension(0, 0));
      setOneTouchExpandable(true);
      setContinuousLayout(true);
      setDoubleBuffered(true);
    }

    void reset(double fraction) {
      setResizeWeight(fraction);
      pendingReset = true;
      revalidate();
    }

    @Override
    public void doLayout() {
      // Each nested divider needs its own usable size before Swing can place it proportionally.
      int span = getOrientation() == HORIZONTAL_SPLIT ? getWidth() : getHeight();
      if (pendingReset && span > getDividerSize()) {
        pendingReset = false;
        setDividerLocation(getResizeWeight());
        setLastDividerLocation(getDividerLocation());
      }
      super.doLayout();
    }
  }

  private static JPanel wrap(Component content) {
    JPanel panel = new JPanel(new BorderLayout());
    panel.add(content, BorderLayout.CENTER);
    return panel;
  }

  protected final void installComponents(
      Component canvas, Component overview, Component tree, Component history) {
    JPanel treePanel = wrap(tree == null ? new JPanel() : tree);
    treePanel.setBorder(new TitledBorder(""));
    treeSplitter.setTopComponent(treePanel);
    treeSplitter.setBottomComponent(history);
    replaceGraph(canvas, overview);
    overviewSplitter.setTopComponent(overviewHolder);
    overviewSplitter.setBottomComponent(treeSplitter);
    if (graphType == EGraph.PRIMARY_GRAPH || graphType == EGraph.COMBINED_GRAPH) {
      mainSplitter.setLeftComponent(overviewSplitter);
      mainSplitter.setRightComponent(canvasHolder);
    } else {
      mainSplitter.setLeftComponent(canvasHolder);
      mainSplitter.setRightComponent(overviewSplitter);
    }

    resetDefaultPerspective();
    add(mainSplitter, BorderLayout.CENTER);
  }

  public final void setFocusBorder(final GraphSettings settings) {
    if (settings.isAsync()) {
      if (settings.getFocus() == ESide.PRIMARY && graphType == EGraph.PRIMARY_GRAPH
          || settings.getFocus() == ESide.SECONDARY && graphType == EGraph.SECONDARY_GRAPH) {
        setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED));
        getMainSplitter().setBorder(BorderFactory.createLineBorder(Colors.GRAY64, 3));
      } else {
        setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED));
        final LineBorder innerBorder = new LineBorder(Colors.GRAY64, 1);
        final LineBorder outerBorder = new LineBorder(Colors.GRAY192, 2);
        getMainSplitter().setBorder(BorderFactory.createCompoundBorder(outerBorder, innerBorder));
      }
    } else {
      setBorder(new EmptyBorder(0, 0, 0, 0));
      getMainSplitter().setBorder(new EmptyBorder(0, 0, 0, 0));
    }
  }

  /** Replace edited graph content without moving the splitters or losing sidebar settings. */
  public final void replaceGraph(Component canvas, Component overview) {
    canvasHolder.removeAll();
    overviewHolder.removeAll();
    canvasHolder.add(canvas, BorderLayout.CENTER);
    overviewHolder.add(overview, BorderLayout.CENTER);
    revalidate();
    repaint();
  }

  public Dimension getGraphComponentSize() {
    if (graphType == EGraph.COMBINED_GRAPH || graphType == EGraph.PRIMARY_GRAPH) {
      return mainSplitter.getRightComponent().getSize();
    }

    return mainSplitter.getLeftComponent().getSize();
  }

  public int getMainDividerLoction() {
    return mainSplitter.getDividerLocation();
  }

  public JSplitPane getMainSplitter() {
    return mainSplitter;
  }

  private double defaultWidth() {
    if (graphType == EGraph.COMBINED_GRAPH) {
      return COMBINED_MAIN_DIVIDER_WIDTH;
    }
    return graphType == EGraph.PRIMARY_GRAPH
        ? PRIMARY_MAIN_DIVIDER_WIDTH
        : SECONDRAY_MAIN_DIVIDER_WIDTH;
  }

  public void resetDefaultPerspective() {
    mainSplitter.reset(defaultWidth());
    treeSplitter.reset(NODETREE_DIVIDER_WIDTH);
    overviewSplitter.reset(OVERVIEW_DIVIDER_HEIGHT);
  }

  public void setLastMainDividerPositionAndDefaulResizeWeights(final int lastPosition) {
    mainSplitter.setDividerLocation(lastPosition);
    mainSplitter.setResizeWeight(defaultWidth());
  }

  public void setMainDividerLocationAndResizeWeight(final double position) {
    mainSplitter.setResizeWeight(position);
    mainSplitter.setDividerLocation(position);
  }

  public void toggleGraphsPerspective() {
    if (graphType == EGraph.PRIMARY_GRAPH || graphType == EGraph.COMBINED_GRAPH) {
      if (mainSplitter.getDividerLocation() == 0.) {
        mainSplitter.setDividerLocation(mainSplitter.getLastDividerLocation());
      } else {
        mainSplitter.setDividerLocation(0.);
      }
    } else if (graphType == EGraph.SECONDARY_GRAPH) {
      if (mainSplitter.getRightComponent().getSize().width == 0.) {
        mainSplitter.setDividerLocation(mainSplitter.getLastDividerLocation());
      } else {
        mainSplitter.setDividerLocation(1.);
      }
    }
  }
}
