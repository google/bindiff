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

package com.google.security.zynamics.bindiff.graph.backgroundrendering;

import com.google.common.base.Joiner;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.userview.CallGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.resources.Fonts;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;

/** Paints graph labels in canvas coordinates, independently of the graph renderer. */
public final class GraphTitlePainter {
  private static final int MARGIN = 15;

  private final boolean rightAligned;
  private final String title;
  private final Image badge;

  public GraphTitlePainter(final EGraph role, final String title) {
    rightAligned = role == EGraph.SECONDARY_GRAPH;
    this.title = title;
    final String imageName =
        role == EGraph.PRIMARY_GRAPH ? "primary" : rightAligned ? "secondary" : "combined";
    badge = ResourceUtils.getImage("data/graphview/" + imageName + ".png");
  }

  public static String buildTitle(final ViewData viewData, final EGraph type) {
    if (viewData instanceof FlowGraphViewData) {
      final FlowGraphViewData data = (FlowGraphViewData) viewData;
      IAddress address;
      final Joiner joiner = Joiner.on(" ").skipNulls();
      switch (type) {
        case PRIMARY_GRAPH:
          address = data.getAddress(ESide.PRIMARY);
          return address == null ? "" : address + " " + data.getFunctionName(ESide.PRIMARY);
        case SECONDARY_GRAPH:
          address = data.getAddress(ESide.SECONDARY);
          return address == null ? "" : data.getFunctionName(ESide.SECONDARY) + " " + address;
        case COMBINED_GRAPH:
          final IAddress primaryAddress = data.getAddress(ESide.PRIMARY);
          final String primaryName = data.getFunctionName(ESide.PRIMARY);
          final IAddress secondaryAddress = data.getAddress(ESide.SECONDARY);
          final String secondaryName = data.getFunctionName(ESide.SECONDARY);
          return joiner.join(
              primaryAddress,
              primaryName,
              primaryAddress == null || secondaryAddress == null ? "" : "   vs   ",
              secondaryAddress,
              secondaryName);
        default:
      }
    } else if (viewData instanceof CallGraphViewData) {
      final CallGraphViewData data = (CallGraphViewData) viewData;
      switch (type) {
        case PRIMARY_GRAPH:
          return data.getImageName(ESide.PRIMARY);
        case SECONDARY_GRAPH:
          return data.getImageName(ESide.SECONDARY);
        case COMBINED_GRAPH:
          return String.format(
              "%s vs %s", data.getImageName(ESide.PRIMARY), data.getImageName(ESide.SECONDARY));
        default:
      }
    }
    return "";
  }

  /** Paints at 100% canvas scale without changing the caller's graphics state. */
  public void paint(final Graphics2D graphics, final int canvasWidth) {
    final Graphics2D g = (Graphics2D) graphics.create();
    try {
      final Font bold = Fonts.BOLD_FONT;
      final Font font = new Font(bold.getName(), Font.BOLD, bold.getSize());
      g.setFont(font);
      g.setColor(Color.GRAY.darker());
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      final int right = canvasWidth - MARGIN;
      final int titleX =
          rightAligned
              ? right
                  - Math.max(
                      MARGIN,
                      (int) bold.getStringBounds(title, g.getFontRenderContext()).getWidth())
              : MARGIN;
      g.drawString(title, titleX, 15);
      if (badge != null) {
        g.drawImage(badge, rightAligned ? right - badge.getWidth(null) : MARGIN, 20, null);
      }
    } finally {
      g.dispose();
    }
  }
}
