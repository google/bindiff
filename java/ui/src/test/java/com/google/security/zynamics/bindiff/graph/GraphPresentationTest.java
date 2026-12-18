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

package com.google.security.zynamics.bindiff.graph;

import static org.junit.Assert.assertEquals;

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.EJumpType;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.builders.GraphPresentation;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import java.awt.Color;
import java.util.List;
import java.util.TreeMap;
import org.junit.Test;

public final class GraphPresentationTest {
  private static RawBasicBlock block(int function, int address, ESide side) {
    return new RawBasicBlock(
        new CAddress(function),
        "Function",
        new CAddress(address),
        new TreeMap<>(),
        side,
        EMatchState.MATCHED);
  }

  private static RawCombinedBasicBlock pair(RawBasicBlock primary, RawBasicBlock secondary) {
    return new RawCombinedBasicBlock(primary, secondary, null, new CAddress(1), new CAddress(101));
  }

  private static RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      combined(RawFlowGraph primary, RawFlowGraph secondary, RawCombinedBasicBlock... blocks) {
    return new RawCombinedFlowGraph<>(List.of(blocks), List.of(), primary, secondary);
  }

  private static RawFlowGraph chain(ESide side, RawBasicBlock... blocks) {
    var jumps =
        List.of(
            new RawJump(blocks[0], blocks[1], EJumpType.UNCONDITIONAL),
            new RawJump(blocks[1], blocks[2], EJumpType.UNCONDITIONAL));
    return new RawFlowGraph(
        blocks[0].getAddress(), "Function", EFunctionType.NORMAL, List.of(blocks), jumps, side);
  }

  @Test
  public void colorsEntryExitAndOrdinaryBlocksInEachView() {
    var p =
        new RawBasicBlock[] {
          block(1, 1, ESide.PRIMARY), block(1, 2, ESide.PRIMARY), block(1, 3, ESide.PRIMARY)
        };
    var s =
        new RawBasicBlock[] {
          block(101, 101, ESide.SECONDARY),
          block(101, 102, ESide.SECONDARY),
          block(101, 103, ESide.SECONDARY)
        };
    var primary = chain(ESide.PRIMARY, p);
    var secondary = chain(ESide.SECONDARY, s);
    var entry = pair(p[0], s[0]);
    var middle = pair(p[1], s[1]);
    var exit = pair(p[2], s[2]);
    middle.setBorderColor(Color.RED);
    middle.setColor(Color.BLUE);

    GraphPresentation.colorizeFlowBorders(combined(primary, secondary, entry, middle, exit));

    for (var side : List.of(p, s)) {
      assertEquals(Colors.JUMP_CONDITIONAL_TRUE.darker(), side[0].getBorderColor());
      assertEquals(Color.BLACK, side[1].getBorderColor());
      assertEquals(Colors.JUMP_CONDITIONAL_FALSE.darker(), side[2].getBorderColor());
    }
    assertEquals(Colors.JUMP_CONDITIONAL_TRUE.darker(), entry.getBorderColor());
    assertEquals(Color.BLACK, middle.getBorderColor());
    assertEquals(Color.BLUE, middle.getColor());
    assertEquals(Colors.JUMP_CONDITIONAL_FALSE.darker(), exit.getBorderColor());
  }

  @Test
  public void recomputesMixedBordersWhenBlocksSplitAndRejoin() {
    var p =
        new RawBasicBlock[] {
          block(1, 1, ESide.PRIMARY), block(1, 2, ESide.PRIMARY), block(1, 3, ESide.PRIMARY)
        };
    var s =
        new RawBasicBlock[] {
          block(101, 101, ESide.SECONDARY),
          block(101, 102, ESide.SECONDARY),
          block(101, 103, ESide.SECONDARY)
        };
    var primary = chain(ESide.PRIMARY, p);
    var secondary = chain(ESide.SECONDARY, s);
    var mixed = pair(p[0], s[2]);
    var otherMixed = pair(p[2], s[0]);
    var middle = pair(p[1], s[1]);
    var joined = combined(primary, secondary, mixed, middle, otherMixed);
    GraphPresentation.colorizeFlowBorders(joined);
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), mixed.getBorderColor());
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), otherMixed.getBorderColor());

    var pEntry = pair(p[0], null);
    var sExit = pair(null, s[2]);
    var pExit = pair(p[2], null);
    var sEntry = pair(null, s[0]);
    pEntry.setBorderColor(mixed.getBorderColor());
    sExit.setBorderColor(mixed.getBorderColor());
    GraphPresentation.colorizeFlowBorders(
        combined(primary, secondary, pEntry, sExit, middle, pExit, sEntry));
    assertEquals(Colors.JUMP_CONDITIONAL_TRUE.darker(), pEntry.getBorderColor());
    assertEquals(Colors.JUMP_CONDITIONAL_TRUE.darker(), sEntry.getBorderColor());
    assertEquals(Colors.JUMP_CONDITIONAL_FALSE.darker(), pExit.getBorderColor());
    assertEquals(Colors.JUMP_CONDITIONAL_FALSE.darker(), sExit.getBorderColor());

    mixed.setBorderColor(pEntry.getBorderColor());
    otherMixed.setBorderColor(pExit.getBorderColor());
    GraphPresentation.colorizeFlowBorders(joined);
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), mixed.getBorderColor());
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), otherMixed.getBorderColor());
  }

  @Test
  public void singletonIsMixedAndCombinedExitOverridesEntry() {
    var only = block(1, 1, ESide.PRIMARY);
    var singleton =
        new RawFlowGraph(
            new CAddress(1),
            "Function",
            EFunctionType.NORMAL,
            List.of(only),
            List.of(),
            ESide.PRIMARY);
    var singlePair = pair(only, null);
    GraphPresentation.colorizeFlowBorders(combined(singleton, null, singlePair));
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), only.getBorderColor());
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), singlePair.getBorderColor());

    var pOther = block(1, 2, ESide.PRIMARY);
    var sEntry = block(101, 101, ESide.SECONDARY);
    var sOther = block(101, 102, ESide.SECONDARY);
    var primary =
        new RawFlowGraph(
            new CAddress(1),
            "Function",
            EFunctionType.NORMAL,
            List.of(only, pOther),
            List.of(),
            ESide.PRIMARY);
    var secondary =
        new RawFlowGraph(
            new CAddress(101),
            "Function",
            EFunctionType.NORMAL,
            List.of(sEntry, sOther),
            List.of(new RawJump(sEntry, sOther, EJumpType.UNCONDITIONAL)),
            ESide.SECONDARY);
    var entry = pair(only, sEntry);
    GraphPresentation.colorizeFlowBorders(
        combined(primary, secondary, entry, pair(pOther, sOther)));
    assertEquals(Colors.JUMP_CONDITIONAL_TRUE.darker(), only.getBorderColor());
    assertEquals(Colors.MIXED_BASE_COLOR.darker(), entry.getBorderColor());
  }
}
