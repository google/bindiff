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

import java.awt.Color;

final class GraphPrintOptions {
  static final GraphPrintOptions DEFAULT =
      new GraphPrintOptions(1, 1, false, false, "", Color.BLACK, new Color(192, 192, 192), 13);

  final int rows;
  final int columns;
  final boolean viewport;
  final boolean coordinates;
  final String title;
  final Color textColor;
  final Color barColor;
  final int fontSize;

  GraphPrintOptions(
      int rows,
      int columns,
      boolean viewport,
      boolean coordinates,
      String title,
      Color textColor,
      Color barColor,
      int fontSize) {
    if (rows <= 0 || columns <= 0 || fontSize <= 0) {
      throw new IllegalArgumentException("Rows, columns and font size must be greater than 0.");
    }
    try {
      Math.multiplyExact(rows, columns);
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException("Too many poster pages.", e);
    }
    this.rows = rows;
    this.columns = columns;
    this.viewport = viewport;
    this.coordinates = coordinates;
    this.title = java.util.Objects.requireNonNull(title);
    this.textColor = java.util.Objects.requireNonNull(textColor);
    this.barColor = java.util.Objects.requireNonNull(barColor);
    this.fontSize = fontSize;
  }

  int pageCount() {
    return rows * columns;
  }
}
