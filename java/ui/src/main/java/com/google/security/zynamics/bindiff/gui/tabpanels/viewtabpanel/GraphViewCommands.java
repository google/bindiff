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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel;

import com.google.security.zynamics.bindiff.enums.EDiffViewMode;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.EGraphLayout;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.graph.helpers.GraphSelector;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Pair;
import java.util.Set;

/** Operations used by the view loaders, menu and toolbar, independent of the graph renderer. */
public interface GraphViewCommands {
  static EGraph activeView(GraphSettings settings, ViewData data) {
    if (settings.getDiffViewMode() == EDiffViewMode.COMBINED_VIEW) {
      return EGraph.COMBINED_GRAPH;
    }
    if (data != null && data.isFlowGraphView()) {
      if (data.getRawGraph(ESide.PRIMARY) == null) {
        return EGraph.SECONDARY_GRAPH;
      }
      if (data.getRawGraph(ESide.SECONDARY) == null) {
        return EGraph.PRIMARY_GRAPH;
      }
    }
    return settings.getFocus() == ESide.PRIMARY ? EGraph.PRIMARY_GRAPH : EGraph.SECONDARY_GRAPH;
  }

  static EGraph selectionTarget(GraphSettings settings, ViewData data) {
    return settings.isSync() ? EGraph.COMBINED_GRAPH : activeView(settings, data);
  }

  void changeSelection(GraphSelector action);

  void undoSelection();

  void redoSelection();

  /** Replace the call graph selection using both addresses, including one-sided functions. */
  void selectFunctions(Set<Pair<IAddress, IAddress>> functions);

  enum SearchOption {
    REGEX,
    CASE_SENSITIVE,
    VISIBLE_ONLY,
    SELECTED_ONLY
  }

  void setSearchOption(SearchOption option, boolean enabled);

  void showSearchResults();

  void clearSearch();

  void setCaretIntoSearchField();

  void setCaretIntoJumpToAddressField(ESide side);

  void configureViews();

  /** Called on the loader thread. Renderers must dispatch live canvas updates to Swing. */
  void applyInitialLayout() throws GraphCreationException;

  void centerInitialGraphs();

  /** Focus the primary function requested by the call-graph loader, if present. */
  void focusCallGraph(IAddress primaryAddress);

  void doLayout(EGraphLayout layout);

  void fitGraphContentToView();

  void zoom(boolean zoomIn);

  void zoomToSelectedNodes();
}
