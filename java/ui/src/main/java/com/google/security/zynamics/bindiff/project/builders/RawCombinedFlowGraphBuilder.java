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

package com.google.security.zynamics.bindiff.project.builders;

import com.google.common.flogger.FluentLogger;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.project.matches.BasicBlockMatchData;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Pair;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RawCombinedFlowGraphBuilder {
  private static final FluentLogger logger = FluentLogger.forEnclosingClass();

  private static RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      buildMatchedCombinedFlowGraph(
          final FunctionMatchData functionMatch,
          final RawFlowGraph primaryFlowGraph,
          final RawFlowGraph secondaryFlowGraph) {
    final IAddress priFunctionAddr = primaryFlowGraph.getAddress();
    final IAddress secFunctionAddr = secondaryFlowGraph.getAddress();

    final List<RawCombinedBasicBlock> combinedBasicblocks = new ArrayList<>();
    final List<RawCombinedJump<RawCombinedBasicBlock>> combinedJumps = new ArrayList<>();

    // Keep the sides separate: equal addresses need not be matched. A table column
    // lookup per secondary block or jump would repeatedly scan the primary index.
    final Map<IAddress, RawCombinedBasicBlock> primary = new HashMap<>();
    final Map<IAddress, RawCombinedBasicBlock> secondary = new HashMap<>();

    // Add primary matched, secondary matched and primary unmatched combined basic blocks
    for (final RawBasicBlock primaryBasicBlock : primaryFlowGraph) {
      final IAddress priBasicBlockAddr = primaryBasicBlock.getAddress();
      final BasicBlockMatchData basicBlockMatch =
          functionMatch.getBasicBlockMatch(priBasicBlockAddr, ESide.PRIMARY);
      final RawBasicBlock secondaryBasicBlock =
          basicBlockMatch == null
              ? null
              : secondaryFlowGraph.getBasicBlock(basicBlockMatch.getIAddress(ESide.SECONDARY));

      final RawCombinedBasicBlock combinedBasicBlock =
          new RawCombinedBasicBlock(
              primaryBasicBlock,
              secondaryBasicBlock,
              basicBlockMatch,
              priFunctionAddr,
              secFunctionAddr);
      primary.put(priBasicBlockAddr, combinedBasicBlock);
      if (secondaryBasicBlock != null) {
        secondary.put(secondaryBasicBlock.getAddress(), combinedBasicBlock);
      }

      combinedBasicblocks.add(combinedBasicBlock);
    }

    // Add secondary unmatched combined basic blocks
    for (final RawBasicBlock secondaryBasicBlock : secondaryFlowGraph) {
      final IAddress secBasicBlockAddr = secondaryBasicBlock.getAddress();
      if (!secondary.containsKey(secBasicBlockAddr)) {
        final RawCombinedBasicBlock combinedBasicBlock =
            new RawCombinedBasicBlock(
                null, secondaryBasicBlock, null, priFunctionAddr, secFunctionAddr);
        secondary.put(secBasicBlockAddr, combinedBasicBlock);

        combinedBasicblocks.add(combinedBasicBlock);
      }
    }

    // An endpoint pair can have several jumps. Consume each partner at most once,
    // keeping the source order and retaining any unmatched jumps on either side.
    var available = new HashMap<Pair<IAddress, IAddress>, ArrayDeque<RawJump>>();
    for (var jump : secondaryFlowGraph.getEdges()) {
      var endpoints = Pair.make(jump.getSource().getAddress(), jump.getTarget().getAddress());
      available.computeIfAbsent(endpoints, key -> new ArrayDeque<>()).add(jump);
    }
    Set<RawJump> matched = Collections.newSetFromMap(new IdentityHashMap<>());
    for (final RawJump primaryJump : primaryFlowGraph.getEdges()) {
      final IAddress priSrcAddr = primaryJump.getSource().getAddress();
      final IAddress priTarAddr = primaryJump.getTarget().getAddress();

      var source = primary.get(priSrcAddr);
      var target = primary.get(priTarAddr);
      var secSrcAddr = source.getAddress(ESide.SECONDARY);
      var secTarAddr = target.getAddress(ESide.SECONDARY);

      var partners = available.get(Pair.make(secSrcAddr, secTarAddr));
      final RawJump secondaryJump = partners == null ? null : partners.poll();
      if (secondaryJump != null) {
        matched.add(secondaryJump);
      }

      combinedJumps.add(new RawCombinedJump<>(source, target, primaryJump, secondaryJump));
    }

    // Secondary unmatched combined jumps
    for (final RawJump secondaryJump : secondaryFlowGraph.getEdges()) {
      if (matched.contains(secondaryJump)) {
        continue;
      }
      final IAddress secSrcAddr = secondaryJump.getSource().getAddress();
      final IAddress secTarAddr = secondaryJump.getTarget().getAddress();

      combinedJumps.add(
          new RawCombinedJump<>(
              secondary.get(secSrcAddr), secondary.get(secTarAddr), null, secondaryJump));
    }

    // Create combined flow graph
    return new RawCombinedFlowGraph<>(
        combinedBasicblocks, combinedJumps, primaryFlowGraph, secondaryFlowGraph);
  }

  private static RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      buildPrimaryUnmatchedCombinedFlowGraph(final RawFlowGraph primaryFlowGraph) {
    final IAddress priFunctionAddr = primaryFlowGraph.getAddress();

    final List<RawCombinedBasicBlock> combinedBasicBlocks = new ArrayList<>();
    final List<RawCombinedJump<RawCombinedBasicBlock>> combinedJumps = new ArrayList<>();

    // Add primary unmatched combined basic blocks
    final Map<IAddress, RawCombinedBasicBlock> helperMap = new HashMap<>();
    for (final RawBasicBlock primaryBasicBlock : primaryFlowGraph) {
      final RawCombinedBasicBlock combinedBasicBlock =
          new RawCombinedBasicBlock(primaryBasicBlock, null, null, priFunctionAddr, null);
      helperMap.put(primaryBasicBlock.getAddress(), combinedBasicBlock);

      combinedBasicBlocks.add(combinedBasicBlock);
    }

    // Add primary unmatched combined jumps
    for (final RawJump primaryJump : primaryFlowGraph.getEdges()) {
      final RawCombinedBasicBlock srcCombinedBasicblock =
          helperMap.get(primaryJump.getSource().getAddress());
      final RawCombinedBasicBlock tarCombinedBasicblock =
          helperMap.get(primaryJump.getTarget().getAddress());

      final RawCombinedJump<RawCombinedBasicBlock> combinedJump;
      combinedJump =
          new RawCombinedJump<>(srcCombinedBasicblock, tarCombinedBasicblock, primaryJump, null);

      combinedJumps.add(combinedJump);
    }

    // Create combined flow graph
    return new RawCombinedFlowGraph<>(combinedBasicBlocks, combinedJumps, primaryFlowGraph, null);
  }

  private static RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      buildSecondaryUnmatchedCombinedFlowgraph(final RawFlowGraph secondaryFlowGraph) {
    final IAddress secFunctionAddr = secondaryFlowGraph.getAddress();

    final List<RawCombinedBasicBlock> combinedBasicBlocks = new ArrayList<>();
    final List<RawCombinedJump<RawCombinedBasicBlock>> combinedJumps = new ArrayList<>();

    // Add secondary unmatched combined basic blocks
    final Map<IAddress, RawCombinedBasicBlock> helperMap = new HashMap<>();
    for (final RawBasicBlock secondaryBasicBlock : secondaryFlowGraph) {
      final RawCombinedBasicBlock combinedBasicBlock =
          new RawCombinedBasicBlock(null, secondaryBasicBlock, null, null, secFunctionAddr);
      helperMap.put(secondaryBasicBlock.getAddress(), combinedBasicBlock);

      combinedBasicBlocks.add(combinedBasicBlock);
    }

    // Add secondary unmatched combined jumps
    for (final RawJump secondaryJump : secondaryFlowGraph.getEdges()) {
      final RawCombinedBasicBlock srcCombinedBasicBlock =
          helperMap.get(secondaryJump.getSource().getAddress());
      final RawCombinedBasicBlock tarCombinedBasicBlock =
          helperMap.get(secondaryJump.getTarget().getAddress());

      final RawCombinedJump<RawCombinedBasicBlock> combinedJump =
          new RawCombinedJump<>(srcCombinedBasicBlock, tarCombinedBasicBlock, null, secondaryJump);

      combinedJumps.add(combinedJump);
    }

    // Create combined flow graph
    return new RawCombinedFlowGraph<>(combinedBasicBlocks, combinedJumps, null, secondaryFlowGraph);
  }

  public static RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      buildRawCombinedFlowGraph(
          final FunctionMatchData functionMatch,
          final RawFlowGraph primaryFlowGraph,
          final RawFlowGraph secondaryFlowGraph)
          throws GraphCreationException {
    logger.atInfo().log(" - Building combined flow graphs");

    // Build matched functions's combined basic blocks and combined jumps
    if (primaryFlowGraph != null && secondaryFlowGraph != null) {
      return buildMatchedCombinedFlowGraph(functionMatch, primaryFlowGraph, secondaryFlowGraph);
    }

    // Build unmatched primary flow graph's combined basic blocks and combined jumps
    if (primaryFlowGraph != null) {
      return buildPrimaryUnmatchedCombinedFlowGraph(primaryFlowGraph);
    }

    // Build secondary unmatched flow graph combined basic blocks and combined jumps
    if (secondaryFlowGraph != null) {
      return buildSecondaryUnmatchedCombinedFlowgraph(secondaryFlowGraph);
    }

    throw new GraphCreationException("Combined flow graphs creation failed.");
  }
}
