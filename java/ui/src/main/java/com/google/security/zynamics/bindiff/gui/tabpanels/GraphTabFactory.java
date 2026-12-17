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

package com.google.security.zynamics.bindiff.gui.tabpanels;

import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.graph.SwingGraphTab;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewTab;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.ViewTabPanelInitializer;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import java.util.function.BiConsumer;

final class GraphTabFactory {
  private GraphTabFactory() {}

  static GraphViewTab create(
      TabPanelManager manager, Workspace workspace, ViewData view, FunctionMatchData match)
      throws GraphCreationException {
    BiConsumer<IAddress, IAddress> openFlowGraph =
        (primary, secondary) -> {
          var diff = view.getDiff();
          var existing = manager.getTabPanel(primary, secondary, diff);
          if (existing != null) {
            manager.selectTab(existing);
          } else {
            manager
                .getWorkspaceTabPanel()
                .getController()
                .openFlowGraphView(workspace.getWindow(), diff, primary, secondary);
          }
        };
    return ViewTabPanelInitializer.onEdt(
        () -> new SwingGraphTab(workspace, view, match, openFlowGraph));
  }
}
