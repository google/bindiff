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

package com.google.security.zynamics.bindiff.graph.builders;

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.matches.BasicBlockMatchData;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedCall;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedFunction;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import java.awt.Color;

/** Display colors and labels derived from the graph model. */
public final class GraphPresentation {
  private GraphPresentation() {}

  public static String getFunctionLabel(final RawFunction function) {
    return function.getAddress().toHexString() + " " + function.getName();
  }

  private static Color getFunctionBorderColor(
      final RawFunction primary, final RawFunction secondary) {
    if (primary != null
        && secondary != null
        && primary.getFunctionType() != secondary.getFunctionType()) {
      return EFunctionType.MIXED.getColor();
    }
    return (primary != null ? primary : secondary).getFunctionType().getColor();
  }

  public static void colorizeFunctions(final RawCombinedFunction function) {
    final RawFunction primary = function.getRawNode(ESide.PRIMARY);
    final RawFunction secondary = function.getRawNode(ESide.SECONDARY);
    final Color border = getFunctionBorderColor(primary, secondary);
    function.setBorderColor(border);

    final EMatchState state = function.getMatchState();
    if (state == EMatchState.PRIMARY_UNMATCHED) {
      function.setColor(Colors.PRIMARY_BASE);
      primary.setColor(Colors.PRIMARY_BASE);
      primary.setBorderColor(border);
    } else if (state == EMatchState.SECONDRAY_UNMATCHED) {
      function.setColor(Colors.SECONDARY_BASE);
      secondary.setColor(Colors.SECONDARY_BASE);
      secondary.setBorderColor(border);
    } else {
      Color color = Colors.MATCHED_BASE;
      if (function.isChanged()) {
        color =
            primary.isChangedStructuralMatch()
                ? Colors.CHANGED_BASE
                : Colors.INSTRUCTIONS_ONLY_CHANGED_COLOR;
      }
      function.setColor(color);
      primary.setColor(color);
      secondary.setColor(color);
      primary.setBorderColor(border);
      secondary.setBorderColor(border);
    }
  }

  public static void colorizeCalls(final RawCombinedCall call) {
    // Force a color change so reloaded call graphs notify their listeners.
    final EMatchState state = call.getMatchState();
    if (state == EMatchState.PRIMARY_UNMATCHED) {
      final Color color =
          call.isChanged() ? Colors.MIXED_BASE_COLOR : Colors.CALL_PRIMARY_UNMATCHED;
      call.setColor(color);
      call.getPrimaryEdge().setColor(Color.BLACK);
      call.getPrimaryEdge().setColor(color);
    } else if (state == EMatchState.SECONDRAY_UNMATCHED) {
      final Color color =
          call.isChanged() ? Colors.MIXED_BASE_COLOR : Colors.CALL_SECONDRAY_UNMATCHED;
      call.setColor(color);
      call.getSecondaryEdge().setColor(Color.BLACK);
      call.getSecondaryEdge().setColor(color);
    } else {
      call.setColor(Colors.CALL_MATCHED);
      call.getPrimaryEdge().setColor(Color.BLACK);
      call.getSecondaryEdge().setColor(Color.BLACK);
      call.getPrimaryEdge().setColor(Colors.CALL_MATCHED);
      call.getSecondaryEdge().setColor(Colors.CALL_MATCHED);
    }
  }

  public static void colorizeBasicBlocks(
      final FunctionMatchData match, final RawCombinedBasicBlock block) {
    final EMatchState state = block.getMatchState();
    if (state == EMatchState.PRIMARY_UNMATCHED) {
      block.setColor(Colors.PRIMARY_BASE);
      block.getRawNode(ESide.PRIMARY).setColor(Colors.PRIMARY_BASE);
    } else if (state == EMatchState.SECONDRAY_UNMATCHED) {
      block.setColor(Colors.SECONDARY_BASE);
      block.getRawNode(ESide.SECONDARY).setColor(Colors.SECONDARY_BASE);
    } else {
      final IAddress address = block.getAddress(ESide.PRIMARY);
      final BasicBlockMatchData blockMatch = match.getBasicBlockMatch(address, ESide.PRIMARY);
      final int matchedCount = blockMatch.getSizeOfMatchedInstructions();
      Color color = Colors.MATCHED_BASE;
      if (block.getRawNode(ESide.PRIMARY).getInstructions().size() > matchedCount
          || block.getRawNode(ESide.SECONDARY).getInstructions().size() > matchedCount) {
        color = Colors.CHANGED_BASE;
      }
      block.setColor(color);
      block.getRawNode(ESide.PRIMARY).setColor(color);
      block.getRawNode(ESide.SECONDARY).setColor(color);
    }
  }

  /** Recomputes flow borders from the current topology and block pairing. */
  public static void colorizeFlowBorders(final RawCombinedFlowGraph<?, ?> graph) {
    colorizeSingleFlowBorders(graph.getPrimaryFlowgraph());
    colorizeSingleFlowBorders(graph.getSecondaryFlowgraph());
    for (final RawCombinedBasicBlock block : graph.getNodes()) {
      final RawBasicBlock primary = block.getRawNode(ESide.PRIMARY);
      final RawBasicBlock secondary = block.getRawNode(ESide.SECONDARY);
      Color border = Color.BLACK;
      if (graph.nodeCount() == 1) {
        border = Colors.MIXED_BASE_COLOR.darker();
      } else if (primary != null && secondary != null) {
        final boolean primaryEntry = primary.getAddress().equals(graph.getPrimaryAddress());
        final boolean secondaryEntry = secondary.getAddress().equals(graph.getSecondaryAddress());
        final boolean primaryExit = primary.getChildren().isEmpty();
        final boolean secondaryExit = secondary.getChildren().isEmpty();
        if (primaryExit || secondaryExit) {
          border =
              primaryExit && secondaryExit
                  ? Colors.JUMP_CONDITIONAL_FALSE.darker()
                  : Colors.MIXED_BASE_COLOR.darker();
        } else if (primaryEntry || secondaryEntry) {
          border =
              primaryEntry && secondaryEntry
                  ? Colors.JUMP_CONDITIONAL_TRUE.darker()
                  : Colors.MIXED_BASE_COLOR.darker();
        }
      } else {
        final RawBasicBlock side = primary != null ? primary : secondary;
        final IAddress entry =
            primary != null ? graph.getPrimaryAddress() : graph.getSecondaryAddress();
        if (side.getChildren().isEmpty()) {
          border = Colors.JUMP_CONDITIONAL_FALSE.darker();
        } else if (side.getAddress().equals(entry)) {
          border = Colors.JUMP_CONDITIONAL_TRUE.darker();
        }
      }
      block.setBorderColor(border);
    }
  }

  private static void colorizeSingleFlowBorders(final RawFlowGraph graph) {
    if (graph == null) {
      return;
    }
    for (final RawBasicBlock block : graph) {
      Color border = Color.BLACK;
      if (graph.nodeCount() == 1) {
        border = Colors.MIXED_BASE_COLOR.darker();
      } else if (block.getAddress().equals(graph.getAddress())) {
        border = Colors.JUMP_CONDITIONAL_TRUE.darker();
      } else if (block.getChildren().isEmpty()) {
        border = Colors.JUMP_CONDITIONAL_FALSE.darker();
      }
      block.setBorderColor(border);
    }
  }

  /** Returns the display color for a side, or null when that jump is absent. */
  public static Color getJumpColor(
      final RawCombinedJump<RawCombinedBasicBlock> jump, final ESide side) {
    final RawJump edge = side == ESide.PRIMARY ? jump.getPrimaryEdge() : jump.getSecondaryEdge();
    if (edge == null) {
      return null;
    }
    if (jump.getMatchState() == EMatchState.MATCHED
        && jump.getPrimaryEdge().getJumpType() != jump.getSecondaryEdge().getJumpType()) {
      return Colors.MIXED_BASE_COLOR;
    }
    return getJumpTypeColor(edge);
  }

  private static Color getJumpTypeColor(final RawJump edge) {
    switch (edge.getJumpType()) {
      case JUMP_TRUE:
        return Colors.JUMP_CONDITIONAL_TRUE;
      case JUMP_FALSE:
        return Colors.JUMP_CONDITIONAL_FALSE;
      case SWITCH:
        return Colors.JUMP_SWITCH;
      default:
        return Colors.JUMP_UNCONDITIONAL;
    }
  }

  public static void colorizeJumps(final RawCombinedJump<RawCombinedBasicBlock> jump) {
    final RawJump primary = jump.getPrimaryEdge();
    final RawJump secondary = jump.getSecondaryEdge();
    if (primary != null) {
      jump.setColor(getJumpTypeColor(primary));
    }
    if (secondary != null) {
      jump.setColor(getJumpTypeColor(secondary));
    }
    if (jump.getMatchState() == EMatchState.MATCHED
        && primary.getJumpType() != secondary.getJumpType()) {
      jump.setColor(Colors.MIXED_BASE_COLOR);
    }
  }
}
