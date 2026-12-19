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

package com.google.security.zynamics.bindiff.gui.dialogs;

import java.io.IOException;
import java.nio.file.Files;

/** Validation must not create, truncate or replace any output. */
public final class ExportViewDialogTest {
  private ExportViewDialogTest() {}

  public static void run() throws IOException {
    if (!"ns__foo_T___a_b".equals(ExportViewDialog.imageBaseName("ns::foo<T>/\\a:b"))) {
      throw new AssertionError("Function title contains invalid filename characters");
    }
    var directory = Files.createTempDirectory("bindiff-export");
    var first = directory.resolve("primary.png");
    var other = directory.resolve("secondary.png");
    try {
      Files.writeString(first, "existing");
      if (!ExportViewDialog.validDestinations(first.toFile(), other.toFile())
          || ExportViewDialog.validDestinations(other.toFile(), other.toFile())
          || ExportViewDialog.validDestinations(
              first.toFile(), directory.resolve("./primary.png").toFile())
          || ExportViewDialog.validDestinations(directory.toFile())
          || ExportViewDialog.validDestinations(directory.resolve("missing/image.png").toFile())
          || Files.exists(other)
          || !Files.readString(first).equals("existing")) {
        throw new AssertionError("Invalid or destructive export destination validation");
      }
    } finally {
      Files.deleteIfExists(other);
      Files.deleteIfExists(first);
      Files.delete(directory);
    }
  }
}
