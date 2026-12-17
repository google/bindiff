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

package com.google.security.zynamics.bindiff.graph;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.GraphImage;
import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.ImageFormat;
import java.awt.Color;
import java.awt.Dimension;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import javax.imageio.ImageIO;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public final class GraphImageWriteTest {
  @Rule public final TemporaryFolder folder = new TemporaryFolder();

  private Path root() {
    return folder.getRoot().toPath();
  }

  private void assertEntries(int count) throws IOException {
    try (var entries = Files.list(root())) {
      assertEquals(count, entries.count());
    }
  }

  @Test
  public void replacesExistingImageAndRemovesTemporary() throws IOException {
    Path target = root().resolve("image.png");
    Files.write(target, new byte[] {1, 2, 3});
    GraphImage image =
        new GraphImage(
            new Dimension(4, 3),
            graphics -> {
              graphics.setColor(Color.RED);
              graphics.fillRect(0, 0, 1, 1);
            });
    image.write(target.toString(), ImageFormat.PNG);
    var decoded = ImageIO.read(target.toFile());
    assertEquals(4, decoded.getWidth());
    assertEquals(3, decoded.getHeight());
    assertEquals(Color.RED.getRGB(), decoded.getRGB(0, 0));
    assertEntries(1);
  }

  @Test
  public void replacingOneNameDoesNotModifyOtherLinksToTheOldImage() throws IOException {
    Path original = root().resolve("original.png");
    byte[] contents = {1, 2, 3};
    Files.write(original, contents);
    Path target = Files.createLink(root().resolve("copy.png"), original);
    GraphImage image = new GraphImage(new Dimension(4, 3), graphics -> {});
    image.write(target.toString(), ImageFormat.PNG);
    assertArrayEquals(contents, Files.readAllBytes(original));
    assertEquals(4, ImageIO.read(target.toFile()).getWidth());
    assertEntries(2);
  }

  @Test
  public void failedPaintPreservesDestinationAndRemovesTemporary() throws IOException {
    Path target = root().resolve("image.png");
    byte[] original = {1, 2, 3};
    Files.write(target, original);
    var failure = new UncheckedIOException(new IOException("controlled paint failure"));
    GraphImage image =
        new GraphImage(
            new Dimension(4, 3),
            graphics -> {
              throw failure;
            });
    assertSame(
        failure,
        assertThrows(
            UncheckedIOException.class, () -> image.write(target.toString(), ImageFormat.PNG)));
    assertArrayEquals(original, Files.readAllBytes(target));
    assertEntries(1);
  }

  @Test
  public void failedSecondPaintPreservesAllDestinationsAndRemovesTemporaries() throws IOException {
    Path first = root().resolve("first.png");
    Path second = root().resolve("second.png");
    byte[] original = {1, 2, 3};
    Files.write(first, original);
    var failure = new UncheckedIOException(new IOException("controlled paint failure"));
    var images = new LinkedHashMap<Path, GraphImage>();
    images.put(first, new GraphImage(new Dimension(4, 3), graphics -> {}));
    images.put(
        second,
        new GraphImage(
            new Dimension(4, 3),
            graphics -> {
              throw failure;
            }));

    assertSame(
        failure,
        assertThrows(
            UncheckedIOException.class, () -> GraphImage.writeAll(images, ImageFormat.PNG)));
    assertArrayEquals(original, Files.readAllBytes(first));
    assertEntries(1);
  }

  @Test
  public void failedPublicationRemovesTemporary() throws IOException {
    Path target = root().resolve("image.png");
    GraphImage image =
        new GraphImage(
            new Dimension(4, 3),
            graphics -> {
              try {
                Files.createDirectory(target);
              } catch (IOException e) {
                throw new UncheckedIOException(e);
              }
            });
    assertThrows(IOException.class, () -> image.write(target.toString(), ImageFormat.PNG));
    assertEntries(1);
    assertTrue(Files.isDirectory(target));
  }

  @Test
  public void rejectedEncodingPreservesDestinationAndRemovesTemporary() throws IOException {
    Path target = root().resolve("image.png");
    byte[] original = {1, 2, 3};
    Files.write(target, original);
    GraphImage image =
        new GraphImage(
            new Dimension(0, 3),
            graphics -> {
              throw new AssertionError("Invalid dimensions must be rejected before painting");
            });
    assertThrows(IOException.class, () -> image.write(target.toString(), ImageFormat.PNG));
    assertArrayEquals(original, Files.readAllBytes(target));
    assertEntries(1);
  }

  @Test
  public void rejectsInvalidTargets() throws IOException {
    GraphImage image = new GraphImage(new Dimension(4, 3), graphics -> {});
    assertThrows(IOException.class, () -> image.write(root().toString(), ImageFormat.PNG));
    assertThrows(
        IOException.class,
        () -> image.write(root().resolve("missing/image.png").toString(), ImageFormat.PNG));
    assertEntries(0);
  }

  @Test
  public void rejectsSymbolicLinkWithoutChangingItsTarget() throws IOException {
    Path original = root().resolve("original");
    byte[] contents = {1, 2, 3};
    Files.write(original, contents);
    Path link = root().resolve("link.png");
    try {
      Files.createSymbolicLink(link, original);
    } catch (IOException | UnsupportedOperationException | SecurityException e) {
      Assume.assumeNoException(e);
    }
    GraphImage image = new GraphImage(new Dimension(4, 3), graphics -> {});
    assertThrows(IOException.class, () -> image.write(link.toString(), ImageFormat.PNG));
    assertTrue(Files.isSymbolicLink(link));
    assertArrayEquals(contents, Files.readAllBytes(original));
    assertEntries(2);
  }
}
