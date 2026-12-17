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

package com.google.security.zynamics.bindiff.graph.listeners;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Tracks the active side for the lifetime of the canvas, not the enclosing window. */
public final class SingleViewFocusListener extends MouseAdapter implements AutoCloseable {
  private final Component canvas;
  private final ESide side;
  private final GraphSettings settings;

  public SingleViewFocusListener(Component canvas, ESide side, GraphSettings settings) {
    this.canvas = canvas;
    this.side = side;
    this.settings = settings;
    canvas.addMouseListener(this);
  }

  @Override
  public void mouseReleased(MouseEvent event) {
    settings.setFocusSide(side);
  }

  @Override
  public void close() {
    canvas.removeMouseListener(this);
  }
}
