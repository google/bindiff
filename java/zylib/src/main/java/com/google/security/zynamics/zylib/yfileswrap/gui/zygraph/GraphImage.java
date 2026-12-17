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
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.function.Consumer;

/** A graph drawing in canvas coordinates. Render on the EDT while its owning view is open. */
public final class GraphImage {
  private final Dimension size;
  private final Consumer<Graphics2D> painter;

  public GraphImage(Dimension size, Consumer<Graphics2D> painter) {
    this.size = new Dimension(size);
    this.painter = Objects.requireNonNull(painter);
  }

  public int getWidth() {
    return size.width;
  }

  public int getHeight() {
    return size.height;
  }

  public void paint(Graphics2D graphics) {
    Graphics2D copy = (Graphics2D) graphics.create();
    try {
      copy.clipRect(0, 0, size.width, size.height);
      painter.accept(copy);
    } finally {
      copy.dispose();
    }
  }

  public void write(String filename, ImageFormat format) throws IOException {
    final Path target = Path.of(filename).toAbsolutePath();
    if (target.getParent() == null) {
      throw new IOException("Invalid image destination: " + target);
    }
    checkTarget(target);
    final Path temporary = Files.createTempFile(target.getParent(), ".bindiff-", ".tmp");
    try {
      format.write(temporary.toString(), size, this::paint);
      checkTarget(target);
      try {
        Files.move(
            temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException | RuntimeException | Error failure) {
      try {
        Files.deleteIfExists(temporary);
      } catch (IOException | RuntimeException cleanup) {
        failure.addSuppressed(cleanup);
      }
      throw failure;
    }
  }

  private static void checkTarget(Path target) throws IOException {
    if (Files.isSymbolicLink(target)
        || (Files.exists(target, LinkOption.NOFOLLOW_LINKS)
            && !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS))) {
      throw new IOException("Image destination is not a regular file: " + target);
    }
  }
}
