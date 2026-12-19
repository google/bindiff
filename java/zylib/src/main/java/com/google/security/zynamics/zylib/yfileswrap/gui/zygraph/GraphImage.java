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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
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
    writeAll(Map.of(Path.of(filename), this), format);
  }

  /** Stages every image before publishing each destination by name. */
  public static void writeAll(Map<Path, GraphImage> images, ImageFormat format) throws IOException {
    final Map<Path, GraphImage> targets = new LinkedHashMap<>();
    final var names = new HashSet<Path>();
    for (var entry : images.entrySet()) {
      final Path target = entry.getKey().toAbsolutePath();
      if (target.getParent() == null) {
        throw new IOException("Invalid image destination: " + target);
      }
      checkTarget(target);
      if (!names.add(target.getParent().toRealPath().resolve(target.getFileName()))) {
        throw new IOException("Duplicate image destination: " + target);
      }
      targets.put(target, Objects.requireNonNull(entry.getValue()));
    }

    final Map<Path, Path> staged = new LinkedHashMap<>();
    try {
      for (var entry : targets.entrySet()) {
        final Path temporary =
            Files.createTempFile(entry.getKey().getParent(), ".bindiff-", ".tmp");
        staged.put(entry.getKey(), temporary);
        final GraphImage image = entry.getValue();
        format.write(temporary.toString(), image.size, image::paint);
      }
      for (var target : targets.keySet()) {
        checkTarget(target);
      }
      final var pending = staged.entrySet().iterator();
      while (pending.hasNext()) {
        final var entry = pending.next();
        checkTarget(entry.getKey());
        move(entry.getValue(), entry.getKey());
        pending.remove();
      }
    } catch (IOException | RuntimeException | Error failure) {
      for (var temporary : staged.values()) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException | RuntimeException | Error cleanup) {
          if (cleanup != failure) {
            failure.addSuppressed(cleanup);
          }
        }
      }
      throw failure;
    }
  }

  private static void move(Path temporary, Path target) throws IOException {
    try {
      Files.move(
          temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } catch (AtomicMoveNotSupportedException e) {
      Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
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
