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

package com.google.security.zynamics.bindiff.utils;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.common.collect.ImmutableList;
import com.google.common.flogger.FluentLogger;
import com.google.common.io.ByteSource;
import com.google.security.zynamics.zylib.io.FileUtils;
import java.awt.Component;
import java.awt.Image;
import java.awt.MediaTracker;
import java.awt.Toolkit;
import java.awt.image.BaseMultiResolutionImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JComponent;

/** Utility class to load images from BinDiff package resources. */
public class ResourceUtils {

  private static final FluentLogger logger = FluentLogger.forEnclosingClass();

  private static final String BINDIFF_PACKAGE = "/com/google/security/zynamics/bindiff/";

  // Blaze/Bazel packages up resource files differently than Maven. Search "ui" and "zylib" as well.
  private static final ImmutableList<String> SEARCH_PATHS =
      ImmutableList.of(
          "",
          "/ui/src/main/resources" + BINDIFF_PACKAGE,
          "/zylib/src/main/resources" + BINDIFF_PACKAGE);

  private ResourceUtils() {}

  private static String absolutePath(final String path) {
    return path.startsWith("/") ? path : BINDIFF_PACKAGE + path;
  }

  public static Image getImage(final String imagePath) {
    return getImage(imagePath, null);
  }

  public static Image getImage(final String imagePath, Component component) {
    URL imageUrl = null;
    URL imageUrl2x = null;
    for (String path : SEARCH_PATHS) {
      // Try to find a 2x scaled version of the image.
      imageUrl = ResourceUtils.class.getResource(absolutePath(path + imagePath));
      imageUrl2x =
          ResourceUtils.class.getResource(
              absolutePath(path + BinDiffFileUtils.removeFileExtension(imagePath))
                  + "@2."
                  + FileUtils.getFileExtension(new File(imagePath)));
      if (imageUrl != null) {
        break;
      }
    }
    if (imageUrl == null) {
      logger.atWarning().log("Image resource not found: \"%s\"", imagePath);
      return null;
    }

    final Toolkit toolkit =
        component != null ? component.getToolkit() : Toolkit.getDefaultToolkit();
    final Image image = toolkit.getImage(imageUrl);
    final Image image2x = imageUrl2x != null ? toolkit.getImage(imageUrl2x) : null;

    // Ensure all resolution variants are loaded. While Swing also uses a MediaTracker to track
    // image load state, it does so inconsistently, sometimes leading to "Invalid Image variant"
    // errors during paint. Waiting for these images should be fast, as they are part of the JAR.
    final MediaTracker mt = new MediaTracker(component != null ? component : new JComponent() {});
    mt.addImage(image, 0);
    if (image2x != null) {
      mt.addImage(image2x, 1);
    }
    try {
      mt.waitForAll();
    } catch (final InterruptedException e) {
      logger.atWarning().withCause(e).log(
          "Interrupted while loading image resource: \"%s\"", imagePath);
    }

    if (image2x == null) {
      return image;
    }
    return new BaseMultiResolutionImage(image, image2x);
  }

  public static ImageIcon getImageIcon(final String imagePath) {
    return getImageIcon(imagePath, null);
  }

  public static ImageIcon getImageIcon(final String imagePath, final Component component) {
    return new ImageIcon(getImage(imagePath, component));
  }

  public static InputStream getResource(final String resourcePath) {
    for (final String path : SEARCH_PATHS) {
      final InputStream stream =
          ResourceUtils.class.getResourceAsStream(absolutePath(path + resourcePath));
      if (stream != null) {
        return stream;
      }
    }
    logger.atWarning().log("Resource not found: \"%s\"", resourcePath);
    return null;
  }

  public static String getResourceAsString(final String resourcePath) throws IOException {
    final InputStream stream = getResource(resourcePath);
    if (stream == null) {
      return null;
    }
    final ByteSource source =
        new ByteSource() {
          @Override
          public InputStream openStream() {
            return stream;
          }
        };
    return source.asCharSource(UTF_8).read();
  }
}
