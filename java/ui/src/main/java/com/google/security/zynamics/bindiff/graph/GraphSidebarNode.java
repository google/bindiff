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

package com.google.security.zynamics.bindiff.graph;

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.EMatchType;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.builders.GraphPresentation;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SingleViewNode;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.graphnodetree.sorter.ISortableTreeNode;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedFunction;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import java.util.HashMap;
import java.util.Map;
import javax.swing.Icon;

/** Sidebar identity stays in model order even when the displayed list is sorted. */
final class GraphSidebarNode implements ISortableTreeNode {
  private static final Map<String, Icon> ICONS = new HashMap<>();
  final CombinedViewNode pair;
  final IViewNode<?> node;
  final String name;

  GraphSidebarNode(CombinedViewNode pair, IViewNode<?> node) {
    this.pair = pair;
    this.node = node;
    name =
        node == pair
            ? label(pair.getRawNode(ESide.PRIMARY))
                + " / "
                + label(pair.getRawNode(ESide.SECONDARY))
            : label((SingleViewNode) node);
  }

  Icon icon() {
    String kind;
    switch (getMatchState()) {
      case PRIMARY_UNMATCHED:
        kind = "primary-unmatched";
        break;
      case SECONDRAY_UNMATCHED:
        kind = "secondary-unmatched";
        break;
      default:
        if (pair instanceof RawCombinedFunction) {
          switch (getMatchType()) {
            case STRUCTURAL_CHANGED:
              kind = "structural-changed";
              break;
            case INSTRUCTIONS_CHANGED:
              kind = "instructions-changed";
              break;
            default:
              kind = "matched";
          }
        } else {
          kind = getMatchType() == EMatchType.IDENTICAL ? "matched" : "changed";
        }
    }
    String state = isSelected() ? "-selected" : !isVisible() ? "-invisible" : "";
    String file =
        pair instanceof RawCombinedFunction
            ? kind + (kind.endsWith("-changed") ? "-function" : "-functions") + state
            : kind + state + "-basicblock";
    return ICONS.computeIfAbsent(
        file, key -> ResourceUtils.getImageIcon("data/treeicons/" + key + ".png"));
  }

  String status() {
    String match;
    switch (getMatchState()) {
      case PRIMARY_UNMATCHED:
        match = "Primary unmatched";
        break;
      case SECONDRAY_UNMATCHED:
        match = "Secondary unmatched";
        break;
      default:
        switch (getMatchType()) {
          case STRUCTURAL_CHANGED:
            match = "Structural changes";
            break;
          case INSTRUCTIONS_CHANGED:
            match = "Instruction changes";
            break;
          default:
            match = "Identical";
        }
    }
    return match + (isSelected() ? ", selected" : "") + (isVisible() ? "" : ", hidden");
  }

  private static String label(SingleViewNode node) {
    if (node == null) {
      return "-";
    }
    return node instanceof RawFunction
        ? GraphPresentation.getFunctionLabel((RawFunction) node)
        : node.getAddress().toHexString();
  }

  @Override
  public IAddress getAddress() {
    return node == pair ? null : ((SingleViewNode) node).getAddress();
  }

  @Override
  public IAddress getAddress(ESide side) {
    return node == pair || node == pair.getRawNode(side) ? pair.getAddress(side) : null;
  }

  @Override
  public String getFunctionName() {
    return node instanceof RawFunction ? ((RawFunction) node).getName() : null;
  }

  @Override
  public EFunctionType getFunctionType() {
    if (!(pair instanceof RawCombinedFunction)) {
      return null;
    }
    return node == pair
        ? ((RawCombinedFunction) pair).getFunctionType()
        : ((RawFunction) node).getFunctionType();
  }

  @Override
  public EMatchState getMatchState() {
    return pair.getMatchState();
  }

  @Override
  public EMatchType getMatchType() {
    if (getMatchState() != EMatchState.MATCHED) {
      return EMatchType.UNUMATCHED;
    }
    if (pair instanceof RawCombinedFunction) {
      var function = ((RawCombinedFunction) pair).getRawNode(ESide.PRIMARY);
      if (function.isChangedStructuralMatch()) {
        return EMatchType.STRUCTURAL_CHANGED;
      }
      return function.isChangedInstructionsOnlyMatch()
          ? EMatchType.INSTRUCTIONS_CHANGED
          : EMatchType.IDENTICAL;
    }
    var block = (RawCombinedBasicBlock) pair;
    var match = block.getBasicblockMatch();
    return match != null
            && match.getSizeOfMatchedInstructions()
                == block.getRawNode(ESide.PRIMARY).getSizeOfInstructions()
            && match.getSizeOfMatchedInstructions()
                == block.getRawNode(ESide.SECONDARY).getSizeOfInstructions()
        ? EMatchType.IDENTICAL
        : EMatchType.INSTRUCTIONS_CHANGED;
  }

  @Override
  public boolean isSelected() {
    return node.isSelected();
  }

  @Override
  public boolean isVisible() {
    return node.isVisible();
  }
}
