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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels;

import com.yworks.yfiles.graph.Graph;
import com.yworks.yfiles.graph.IGraph;
import com.yworks.yfiles.view.GraphComponent;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JPanel;

/** A separate read-only camera on the live layout graph, for the optional debug window. */
public final class SuperGraphPanel extends JPanel {
  private static final long serialVersionUID = 1L;
  private final GraphComponent preview = new GraphComponent();

  public SuperGraphPanel() {
    super(new BorderLayout());
    preview.setInputMode(null);
    add(preview, BorderLayout.CENTER);
    setPreferredSize(new Dimension(640, 480));
  }

  public void showGraph(IGraph graph) {
    if (preview.getGraph() != graph) {
      preview.setGraph(graph);
      if (graph.getNodes().size() > 0 && preview.getWidth() > 0 && preview.getHeight() > 0) {
        preview.fitGraphBounds();
      }
    }
  }

  public void detach() {
    preview.setGraph(new Graph());
  }
}
