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

import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.GraphImage;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;

/** Offscreen checks; call run() on the EDT. */
public final class GraphPrintTest {
  private GraphPrintTest() {}

  private static void check(boolean value, String message) {
    if (!value) {
      throw new AssertionError(message);
    }
  }

  private static PageFormat format() {
    Paper paper = new Paper();
    paper.setSize(120, 100);
    paper.setImageableArea(10, 10, 100, 80);
    PageFormat format = new PageFormat();
    format.setPaper(paper);
    return format;
  }

  private static BufferedImage render(GraphPrintable printer, PageFormat format, int page)
      throws Exception {
    BufferedImage image = new BufferedImage(120, 100, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = image.createGraphics();
    try {
      g.setColor(Color.WHITE);
      g.fillRect(0, 0, 120, 100);
      int result = printer.print(g, format, page);
      check(
          result == (page >= 0 && page < 4 ? Printable.PAGE_EXISTS : Printable.NO_SUCH_PAGE),
          "page status");
    } finally {
      g.dispose();
    }
    return image;
  }

  public static BufferedImage renderPage(
      GraphImage graph, GraphImage viewport, boolean viewportOnly) throws Exception {
    GraphPrintOptions options =
        new GraphPrintOptions(1, 1, viewportOnly, false, "", Color.BLACK, Color.GRAY, 13);
    return render(new GraphPrintable(graph, viewport, options), format(), 0);
  }

  public static void runOffEdt() throws Exception {
    check(!SwingUtilities.isEventDispatchThread(), "simulate a printer thread");
    GraphImage graph =
        new GraphImage(
            new Dimension(100, 80),
            g -> {
              check(SwingUtilities.isEventDispatchThread(), "printer callback must paint on EDT");
              g.setColor(Color.BLUE);
              g.fillRect(0, 0, 100, 80);
            });
    GraphPrintable printer = new GraphPrintable(graph, graph, GraphPrintOptions.DEFAULT);
    check(render(printer, format(), 0).getRGB(50, 50) == Color.BLUE.getRGB(), "printed content");
    GraphImage empty =
        new GraphImage(
            new Dimension(),
            g -> {
              throw new AssertionError("empty");
            });
    try {
      render(new GraphPrintable(empty, graph, GraphPrintOptions.DEFAULT), format(), 0);
      throw new AssertionError("empty print job");
    } catch (java.awt.print.PrinterException expected) {
      check(
          expected.getCause() instanceof java.awt.print.PrinterException,
          "page failure propagated");
    }
  }

  public static void run() throws Exception {
    check(SwingUtilities.isEventDispatchThread(), "must run on EDT");
    AtomicInteger calls = new AtomicInteger();
    GraphImage graph =
        new GraphImage(
            new Dimension(200, 160),
            g -> {
              check(SwingUtilities.isEventDispatchThread(), "paint on EDT");
              calls.incrementAndGet();
              g.setColor(Color.RED);
              g.fillRect(0, 0, 100, 80);
              g.setColor(Color.BLUE);
              g.fillRect(100, 80, 100, 80);
            });
    GraphImage viewport =
        new GraphImage(
            new Dimension(200, 160),
            g -> {
              g.setColor(Color.GREEN);
              g.fillRect(0, 0, 200, 160);
            });
    GraphPrintOptions options =
        new GraphPrintOptions(2, 2, false, false, "", Color.BLACK, Color.GRAY, 13);
    GraphPrintable printer = new GraphPrintable(graph, viewport, options);
    PageFormat format = format();
    BufferedImage first = render(printer, format, 0);
    BufferedImage last = render(printer, format, 3);
    check(first.getRGB(20, 20) == Color.RED.getRGB(), "first tile");
    check(last.getRGB(90, 80) == Color.BLUE.getRGB(), "last tile");
    check(first.getRGB(9, 20) == Color.WHITE.getRGB(), "page clipping");
    render(printer, format, -1);
    render(printer, format, 4);
    check(calls.get() == 2, "invalid pages do not paint");
    GraphPrintOptions decorated =
        new GraphPrintOptions(2, 2, true, true, "Title", Color.BLUE, Color.YELLOW, 12);
    BufferedImage titled = render(new GraphPrintable(graph, viewport, decorated), format, 0);
    check(titled.getRGB(100, 12) == Color.YELLOW.getRGB(), "title bar");
    check(titled.getRGB(65, 40) == Color.GREEN.getRGB(), "viewport");
    GraphImage wide =
        new GraphImage(
            new Dimension(20, 10),
            g -> {
              g.setColor(Color.RED);
              g.fillRect(-100, -100, 220, 220);
            });
    GraphPrintable centered = new GraphPrintable(wide, viewport, options);
    BufferedImage centeredPage = render(centered, format, 0);
    check(centeredPage.getRGB(20, 39) == Color.WHITE.getRGB(), "centered top margin");
    check(centeredPage.getRGB(20, 41) == Color.RED.getRGB(), "centered content");
    check(centeredPage.getRGB(9, 41) == Color.WHITE.getRGB(), "imageable clipping");
    Graphics2D graphics = centeredPage.createGraphics();
    try {
      graphics.translate(3, 4);
      graphics.setColor(Color.MAGENTA);
      java.awt.geom.AffineTransform transform = graphics.getTransform();
      centered.print(graphics, format, 0);
      check(graphics.getTransform().equals(transform), "graphics transform preserved");
      check(graphics.getColor().equals(Color.MAGENTA), "graphics color preserved");
    } finally {
      graphics.dispose();
    }
    for (int n : new int[] {0, -1}) {
      try {
        new GraphPrintOptions(n, 1, false, false, "", Color.BLACK, Color.GRAY, 13);
        throw new AssertionError("invalid rows");
      } catch (IllegalArgumentException expected) {
        // Expected.
      }
      try {
        new GraphPrintOptions(1, n, false, false, "", Color.BLACK, Color.GRAY, 13);
        throw new AssertionError("invalid columns");
      } catch (IllegalArgumentException expected) {
        // Expected.
      }
      try {
        new GraphPrintOptions(1, 1, false, false, "", Color.BLACK, Color.GRAY, n);
        throw new AssertionError("invalid font size");
      } catch (IllegalArgumentException expected) {
        // Expected.
      }
    }
    try {
      new GraphPrintOptions(Integer.MAX_VALUE, 2, false, false, "", Color.BLACK, Color.GRAY, 13);
      throw new AssertionError("page count overflow");
    } catch (IllegalArgumentException expected) {
      // Expected.
    }
  }
}
