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

package com.google.security.zynamics.bindiff.project.diff;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewTab;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import java.io.File;

/** Exercise the metadata step of Save As without reading or writing project files. */
public final class ViewOwnershipTest {
  private ViewOwnershipTest() {}

  public static void checkSaveAs(GraphViewTab tab, FlowGraphViewData view) {
    Diff before = view.getDiff();
    var graph = view.getCombinedRawGraph();
    var primary = view.getAddress(ESide.PRIMARY);
    var secondary = view.getAddress(ESide.SECONDARY);
    var other = new FlowGraphViewData(before, graph);
    before.getViewManager().addView(other);

    var target = new File("Renamed.BinDiff");
    var stranger = new Diff(before.getMetadata(), target, new File("P"), new File("S"), true);
    Diff after =
        before.copyFunctionDiff(
            before.getMetadata(), target, new File("A.BinExport"), new File("B.BinExport"));
    String originalName = view.getViewName();
    try {
      stranger.transferView(view, after);
      throw new AssertionError("A different diff accepted the view");
    } catch (IllegalArgumentException expected) {
      if (view.getDiff() != before
          || !view.getViewName().equals(originalName)
          || before.getViewManager().getFlowGraphViewsData().size() != 2) {
        throw new AssertionError("Rejected Save As mutated the view");
      }
    }
    before.transferView(view, after);
    if (before == after
        || tab.getDiff() != after
        || !tab.getTitle().equals("Renamed")
        || !after.getMatchesDatabase().equals(target)
        || tab.getView() != view
        || view.getCombinedRawGraph() != graph
        || other.getDiff() != before
        || before.getViewManager().getFlowGraphViewData(primary, secondary) != other
        || after.getViewManager().getFlowGraphViewData(primary, secondary) != view
        || before.getViewManager().getFlowGraphViewsData().size() != 1
        || after.getViewManager().getFlowGraphViewsData().size() != 1) {
      throw new AssertionError("Save As must move only the selected view, without rebuilding it");
    }
    before.getViewManager().removeView(other);
  }
}
