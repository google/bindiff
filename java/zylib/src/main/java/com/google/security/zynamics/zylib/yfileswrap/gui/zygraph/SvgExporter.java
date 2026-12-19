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

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.RenderedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.apache.batik.svggen.DefaultExtensionHandler;
import org.apache.batik.svggen.ImageHandlerBase64Encoder;
import org.apache.batik.svggen.SVGGraphics2D;
import org.apache.batik.svggen.SVGGraphics2DIOException;

final class SvgExporter {
  private SvgExporter() {}

  // Use the JDK PNG writer for embedded title images without Batik's optional codec module.
  private static final class PngEncoder extends ImageHandlerBase64Encoder {
    @Override
    public void encodeImage(RenderedImage image, OutputStream output)
        throws SVGGraphics2DIOException {
      try {
        if (!ImageIO.write(image, "png", output)) {
          throw new IOException("No PNG writer available");
        }
      } catch (IOException e) {
        throw new SVGGraphics2DIOException(e);
      }
    }
  }

  static void write(String filename, Dimension size, Consumer<Graphics2D> paint)
      throws IOException {
    if (size.width <= 0 || size.height <= 0) {
      throw new IOException("Cannot export an empty graph canvas");
    }
    final SVGGraphics2D svg;
    try {
      var builder = DocumentBuilderFactory.newDefaultInstance().newDocumentBuilder();
      svg =
          new SVGGraphics2D(
              builder.newDocument(), new PngEncoder(), new DefaultExtensionHandler(), false);
    } catch (ParserConfigurationException e) {
      throw new IOException("Could not create SVG document", e);
    }
    try {
      svg.setSVGCanvasSize(size);
      svg.setClip(0, 0, size.width, size.height);
      paint.accept(svg);
      try (var writer = Files.newBufferedWriter(Path.of(filename))) {
        svg.stream(writer);
      }
    } finally {
      svg.dispose();
    }
  }
}
