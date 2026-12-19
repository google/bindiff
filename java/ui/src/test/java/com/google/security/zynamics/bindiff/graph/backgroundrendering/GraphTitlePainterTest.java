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

import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.resources.Fonts;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.swing.SwingUtilities;

/** Offscreen canvas-coordinate checks for graph titles and their real badges. */
public final class GraphTitlePainterTest {
  private GraphTitlePainterTest() {}

  private static void check(final boolean condition, final String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  private static void verify(
      final EGraph role, final String imageName, final int width, final int scale) {
    final String title = "Sample graph";
    final Image badge = ResourceUtils.getImage("data/graphview/" + imageName + ".png");
    check(badge != null && badge.getWidth(null) > 0, "Missing badge: " + imageName);
    final int pixelWidth = 220 * scale;
    final int pixelHeight = 70 * scale;
    final BufferedImage actual =
        new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
    final BufferedImage expected =
        new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
    final Graphics2D a = actual.createGraphics();
    final Graphics2D b = expected.createGraphics();
    try {
      a.scale(scale, scale);
      b.scale(scale, scale);
      a.translate(3, 2);
      b.translate(3, 2);
      a.clipRect(0, 0, width, 60);
      b.clipRect(0, 0, width, 60);
      a.setColor(Color.RED);
      final AffineTransform transform = a.getTransform();
      final var clip = a.getClip().getBounds();
      final var hints = a.getRenderingHints();
      final Font originalFont = a.getFont();
      new GraphTitlePainter(role, title).paint(a, width);
      check(
          a.getTransform().equals(transform)
              && a.getClip().getBounds().equals(clip)
              && a.getRenderingHints().equals(hints)
              && a.getFont().equals(originalFont)
              && a.getColor().equals(Color.RED),
          "Caller graphics state changed");

      final Font bold = Fonts.BOLD_FONT;
      final Font font = new Font(bold.getName(), Font.BOLD, bold.getSize());
      b.setFont(font);
      b.setColor(Color.GRAY.darker());
      b.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      final boolean right = role == EGraph.SECONDARY_GRAPH;
      final int textX =
          right
              ? width
                  - 15
                  - Math.max(
                      15, (int) bold.getStringBounds(title, b.getFontRenderContext()).getWidth())
              : 15;
      b.drawString(title, textX, 15);
      b.drawImage(badge, right ? width - 15 - badge.getWidth(null) : 15, 20, null);
    } finally {
      a.dispose();
      b.dispose();
    }
    check(
        Arrays.equals(
            actual.getRGB(0, 0, pixelWidth, pixelHeight, null, 0, pixelWidth),
            expected.getRGB(0, 0, pixelWidth, pixelHeight, null, 0, pixelWidth)),
        "Pixels differ: " + role);
  }

  public static void run() {
    check(SwingUtilities.isEventDispatchThread(), "Run on the EDT");
    for (int scale : new int[] {1, 2}) {
      for (int width : new int[] {160, 200}) {
        verify(EGraph.PRIMARY_GRAPH, "primary", width, scale);
        verify(EGraph.SECONDARY_GRAPH, "secondary", width, scale);
        verify(EGraph.COMBINED_GRAPH, "combined", width, scale);
      }
    }
  }
}
