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

package com.google.security.zynamics.zylib.yfileswrap.gui.zygraph;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.MemoryCacheImageOutputStream;

public enum ImageFormat {
  PNG,
  JPEG,
  GIF,
  SVG;

  void write(String filename, Dimension size, Consumer<Graphics2D> paint) throws IOException {
    if (this == SVG) {
      SvgExporter.write(filename, size, paint);
      return;
    }
    int width = size.width;
    int height = size.height;
    // Reserve at most a quarter of the heap for the four-byte canvas.
    long pixels = (long) width * height;
    int maxSide = this == JPEG ? 65500 : 65535;
    if (width <= 0
        || height <= 0
        || (this != PNG && Math.max(width, height) > maxSide)
        || pixels > Integer.MAX_VALUE - 8
        || pixels > Runtime.getRuntime().maxMemory() / (4 * Integer.BYTES)) {
      throw new IOException("Invalid or oversized image dimensions: " + width + " x " + height);
    }

    var writers = ImageIO.getImageWritersByFormatName(name());
    if (!writers.hasNext()) {
      throw new IOException("No image writer available for " + this);
    }
    boolean transparent = this == GIF;
    var image =
        new BufferedImage(
            width, height, transparent ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
    var graphics = image.createGraphics();
    try {
      if (!transparent) {
        graphics.setBackground(Color.WHITE);
        graphics.clearRect(0, 0, width, height);
      }
      graphics.setClip(0, 0, width, height);
      graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      paint.accept(graphics);
    } finally {
      graphics.dispose();
    }

    if (transparent) {
      // GIF has one transparent palette index. The JDK otherwise drops every
      // antialiased pixel with partial coverage, including entire thin edges.
      flattenPartialAlpha(image);
    }
    var writer = writers.next();
    try {
      var params = writer.getDefaultWriteParam();
      if (this == JPEG) {
        params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        params.setCompressionQuality(0.9f);
      }
      try (var stream = Files.newOutputStream(Path.of(filename));
          var output = new MemoryCacheImageOutputStream(stream)) {
        writer.setOutput(output);
        writer.write(null, new IIOImage(image, null, null), params);
      }
    } finally {
      writer.dispose();
    }
  }

  private static void flattenPartialAlpha(BufferedImage image) {
    int[] row = new int[image.getWidth()];
    for (int y = 0; y < image.getHeight(); y++) {
      image.getRGB(0, y, row.length, 1, row, 0, row.length);
      for (int x = 0; x < row.length; x++) {
        int alpha = row[x] >>> 24;
        if (alpha != 0 && alpha != 255) {
          // Composite against the default white canvas, leaving empty pixels clear.
          int rgb = 0;
          for (int shift = 0; shift < 24; shift += 8) {
            int channel = (row[x] >>> shift) & 0xff;
            rgb |= (255 - ((255 - channel) * alpha + 127) / 255) << shift;
          }
          row[x] = 0xff000000 | rgb;
        }
      }
      image.setRGB(0, y, row.length, 1, row, 0, row.length);
    }
  }
}
