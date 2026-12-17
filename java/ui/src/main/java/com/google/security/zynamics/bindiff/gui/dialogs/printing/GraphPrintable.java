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
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import javax.swing.SwingUtilities;

final class GraphPrintable implements Printable {
  private final GraphImage graph;
  private final GraphImage viewport;
  private final GraphPrintOptions options;

  GraphPrintable(GraphImage graph, GraphImage viewport, GraphPrintOptions options) {
    this.graph = java.util.Objects.requireNonNull(graph);
    this.viewport = java.util.Objects.requireNonNull(viewport);
    this.options = java.util.Objects.requireNonNull(options);
  }

  @Override
  public int print(Graphics graphics, PageFormat format, int pageIndex) throws PrinterException {
    if (pageIndex < 0 || pageIndex >= options.pageCount()) {
      return NO_SUCH_PAGE;
    }
    if (SwingUtilities.isEventDispatchThread()) {
      return paintPage((Graphics2D) graphics, format, pageIndex);
    }
    // Printer callbacks may arrive off the EDT. The print job itself must not block the EDT.
    FutureTask<Integer> task =
        new FutureTask<>(() -> paintPage((Graphics2D) graphics, format, pageIndex));
    SwingUtilities.invokeLater(task);
    boolean interrupted = false;
    try {
      while (true) {
        try {
          int result = task.get();
          if (interrupted) {
            throw failure(new InterruptedException());
          }
          return result;
        } catch (InterruptedException e) {
          // The callback owns graphics until the EDT has finished using it.
          interrupted = true;
        }
      }
    } catch (ExecutionException e) {
      throw failure(e.getCause());
    } finally {
      if (interrupted) {
        Thread.currentThread().interrupt();
      }
    }
  }

  private static PrinterException failure(Throwable cause) {
    PrinterException result = new PrinterException("Could not paint graph page.");
    result.initCause(cause);
    return result;
  }

  private int paintPage(Graphics2D graphics, PageFormat format, int pageIndex)
      throws PrinterException {
    double width = format.getImageableWidth();
    double height = format.getImageableHeight();
    double header = options.title.isEmpty() ? 0 : (double) options.fontSize + 8;
    double footer = options.coordinates ? 16 : 0;
    double contentHeight = height - header - footer;
    if (!(width > 0 && contentHeight > 0)) {
      throw new PrinterException("The imageable page area is too small for these options.");
    }
    Graphics2D g = (Graphics2D) graphics.create();
    try {
      g.translate(format.getImageableX(), format.getImageableY());
      g.clip(new Rectangle2D.Double(0, 0, width, height));
      if (header > 0) {
        Graphics2D title = (Graphics2D) g.create();
        try {
          title.clip(new Rectangle2D.Double(0, 0, width, header));
          title.setColor(options.barColor);
          title.fill(new Rectangle2D.Double(0, 0, width, header));
          title.setColor(options.textColor);
          title.setFont(new Font(Font.DIALOG, Font.PLAIN, options.fontSize));
          title.drawString(options.title, 4, (float) (header - 4));
        } finally {
          title.dispose();
        }
      }
      if (options.coordinates) {
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.DIALOG, Font.PLAIN, 10));
        g.drawString(
            (pageIndex / options.columns + 1) + ", " + (pageIndex % options.columns + 1),
            2,
            (float) (height - 3));
      }
      GraphImage image = options.viewport ? viewport : graph;
      int imageWidth = image.getWidth();
      int imageHeight = image.getHeight();
      if (imageWidth <= 0 || imageHeight <= 0) {
        throw new PrinterException("Cannot print an empty graph canvas.");
      }
      double totalWidth = width * options.columns;
      double totalHeight = contentHeight * options.rows;
      double scale = Math.min(totalWidth / imageWidth, totalHeight / imageHeight);
      double x = (totalWidth - imageWidth * scale) / 2 - (pageIndex % options.columns) * width;
      double y =
          (totalHeight - imageHeight * scale) / 2 - (pageIndex / options.columns) * contentHeight;
      Graphics2D content = (Graphics2D) g.create();
      try {
        content.clip(new Rectangle2D.Double(0, header, width, contentHeight));
        content.translate(x, header + y);
        content.scale(scale, scale);
        content.clip(new Rectangle2D.Double(0, 0, imageWidth, imageHeight));
        content.setRenderingHint(
            RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        image.paint(content);
      } finally {
        content.dispose();
      }
      return PAGE_EXISTS;
    } finally {
      g.dispose();
    }
  }
}
