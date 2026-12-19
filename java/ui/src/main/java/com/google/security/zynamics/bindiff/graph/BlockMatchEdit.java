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

import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.graph.builders.GraphPresentation;
import com.google.security.zynamics.bindiff.project.builders.RawCombinedFlowGraphBuilder;
import com.google.security.zynamics.bindiff.project.matches.BasicBlockMatchData;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.matches.InstructionMatchData;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.types.Matches;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A detached, per-view block match edit. */
final class BlockMatchEdit {
  final FunctionMatchData match;
  final RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>> graph;

  private BlockMatchEdit(
      final FunctionMatchData match,
      final RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
          graph) {
    this.match = match;
    this.graph = graph;
  }

  // The same selection can contain a pair to split and two unrelated halves to join.
  static List<RawCombinedBasicBlock> targets(List<RawCombinedBasicBlock> selected, boolean add) {
    var targets = new ArrayList<RawCombinedBasicBlock>();
    for (var block : selected) {
      if ((block.getMatchState() == EMatchState.MATCHED) != add) {
        targets.add(block);
      }
    }
    return targets;
  }

  static boolean accepts(final List<RawCombinedBasicBlock> selected, final boolean add) {
    if (selected == null || selected.isEmpty()) {
      return false;
    }
    final Set<IAddress> primary = new HashSet<>();
    final Set<IAddress> secondary = new HashSet<>();
    for (final RawCombinedBasicBlock block : selected) {
      if (block == null || !block.isVisible()) {
        return false;
      }
      final RawBasicBlock p = block.getRawNode(ESide.PRIMARY);
      final RawBasicBlock s = block.getRawNode(ESide.SECONDARY);
      if (p != null
          && (p.getSide() != ESide.PRIMARY || !p.isVisible() || !primary.add(p.getAddress()))) {
        return false;
      }
      if (s != null
          && (s.getSide() != ESide.SECONDARY || !s.isVisible() || !secondary.add(s.getAddress()))) {
        return false;
      }
      if (add ? (p == null) == (s == null) : p == null || s == null) {
        return false;
      }
    }
    return !add || (primary.size() == 1 && secondary.size() == 1);
  }

  static BlockMatchEdit create(
      final FlowGraphViewData view,
      final FunctionMatchData current,
      final List<RawCombinedBasicBlock> selected,
      final boolean add)
      throws GraphCreationException {
    if (view == null || current == null || !current.isLoaded() || !accepts(selected, add)) {
      throw new IllegalArgumentException("Invalid block match edit");
    }
    final RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>> old =
        view.getCombinedRawGraph();
    for (final ESide side : ESide.values()) {
      final RawFlowGraph raw = view.getRawGraph(side);
      if (raw == null
          || raw.getSide() != side
          || raw.getAddress().toLong() != current.getAddress(side)) {
        throw new IllegalArgumentException("Incompatible function match");
      }
    }
    Set<RawCombinedBasicBlock> affected = Collections.newSetFromMap(new IdentityHashMap<>());
    affected.addAll(selected);
    Map<RawBasicBlock, RawCombinedBasicBlock> owners = new IdentityHashMap<>();
    var blocks = new ArrayList<BasicBlockMatchData>();
    int matched = 0;
    int found = 0;
    for (var block : old.getNodes()) {
      boolean editing = affected.contains(block);
      if (editing) {
        found++;
      }
      for (var side : ESide.values()) {
        var raw = block.getRawNode(side);
        if (raw != null
            && (raw.getSide() != side
                || raw.getFunctionAddr().toLong() != current.getAddress(side)
                || view.getRawGraph(side).getBasicBlock(raw.getAddress()) != raw
                || owners.put(raw, block) != null)) {
          throw new IllegalArgumentException("Invalid block ownership");
        }
      }
      var pair = current.getBasicBlockMatch(block.getAddress(ESide.PRIMARY), ESide.PRIMARY);
      if (pair == null) {
        if (block.getMatchState() == EMatchState.MATCHED) {
          throw new IllegalArgumentException("Block match missing from the function");
        }
      } else {
        if (!pair.getIAddress(ESide.SECONDARY).equals(block.getAddress(ESide.SECONDARY))) {
          throw new IllegalArgumentException("Block match differs from graph");
        }
        matched++;
        if (!editing) {
          blocks.add(pair);
        }
      }
    }
    if (found != selected.size()
        || matched != current.getBasicBlockMatches().size()
        || owners.size()
            != old.getPrimaryFlowgraph().nodeCount() + old.getSecondaryFlowgraph().nodeCount()) {
      throw new IllegalArgumentException("Foreign selection or incomplete block match graph");
    }
    if (add) {
      var left = selected.get(0).getRawNode(ESide.PRIMARY) != null ? 0 : 1;
      // Matching blocks does not imply that their instructions are equivalent.
      blocks.add(
          new BasicBlockMatchData(
              selected.get(left).getAddress(ESide.PRIMARY).toLong(),
              selected.get(1 - left).getAddress(ESide.SECONDARY).toLong(),
              MatchesDatabase.UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID,
              new Matches<InstructionMatchData>(List.of())));
    }

    final FunctionMatchData match = current.withBasicBlockMatches(blocks);
    var primaryMatches = new HashSet<IAddress>();
    var secondaryMatches = new HashSet<IAddress>();
    for (var pair : blocks) {
      if (!primaryMatches.add(pair.getIAddress(ESide.PRIMARY))
          || !secondaryMatches.add(pair.getIAddress(ESide.SECONDARY))) {
        throw new IllegalArgumentException("A block cannot have two partners");
      }
    }
    var graph =
        RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
            match,
            copyFlow(old.getPrimaryFlowgraph(), primaryMatches),
            copyFlow(old.getSecondaryFlowgraph(), secondaryMatches));
    match.setSizeOfMatchedJumps(
        (int)
            graph.getEdges().stream()
                .filter(j -> j.getMatchState() == EMatchState.MATCHED)
                .count());
    for (final RawCombinedBasicBlock block : graph.getNodes()) {
      final RawBasicBlock primaryCopy = block.getRawNode(ESide.PRIMARY);
      final RawBasicBlock secondaryCopy = block.getRawNode(ESide.SECONDARY);
      final RawCombinedBasicBlock priorPrimary =
          primaryCopy == null
              ? null
              : owners.get(old.getPrimaryFlowgraph().getBasicBlock(primaryCopy.getAddress()));
      final RawCombinedBasicBlock priorSecondary =
          secondaryCopy == null
              ? null
              : owners.get(old.getSecondaryFlowgraph().getBasicBlock(secondaryCopy.getAddress()));
      final RawCombinedBasicBlock prior = priorPrimary != null ? priorPrimary : priorSecondary;
      copyPresentation(prior, block);
      if (affected.contains(priorPrimary) || affected.contains(priorSecondary)) {
        GraphPresentation.colorizeBasicBlocks(match, block);
        block.setSelected(true);
        block.setVisible(true);
        if (primaryCopy != null) {
          primaryCopy.setSelected(true);
        }
        if (secondaryCopy != null) {
          secondaryCopy.setSelected(true);
        }
        if (!add && primaryCopy == null) {
          // Separate the two results of a split in the combined view.
          block.setY(block.getY() + Math.max(block.getHeight(), 30) + 15);
        }
      }
    }
    GraphPresentation.colorizeFlowBorders(graph);
    return new BlockMatchEdit(match, graph);
  }

  private static RawFlowGraph copyFlow(final RawFlowGraph source, Set<IAddress> matched) {
    final Map<RawBasicBlock, RawBasicBlock> copies = new IdentityHashMap<>();
    final List<RawBasicBlock> blocks = new ArrayList<>();
    for (final RawBasicBlock block : source) {
      final EMatchState state =
          matched.contains(block.getAddress())
              ? EMatchState.MATCHED
              : source.getSide() == ESide.PRIMARY
                  ? EMatchState.PRIMARY_UNMATCHED
                  : EMatchState.SECONDRAY_UNMATCHED;
      final RawBasicBlock copy = block.clone(state);
      copyPresentation(block, copy);
      copies.put(block, copy);
      blocks.add(copy);
    }
    final List<RawJump> jumps = new ArrayList<>();
    for (final RawJump jump : source.getEdges()) {
      final RawBasicBlock from = copies.get(jump.getSource());
      final RawBasicBlock to = copies.get(jump.getTarget());
      if (from == null || to == null) {
        throw new IllegalArgumentException("Foreign jump endpoint");
      }
      final RawJump copy = new RawJump(from, to, jump.getJumpType());
      copy.setColor(jump.getColor());
      copy.setSelected(jump.isSelected());
      copy.setVisible(jump.isVisible());
      copy.setX1(jump.getX1());
      copy.setY1(jump.getY1());
      copy.setX2(jump.getX2());
      copy.setY2(jump.getY2());
      for (final var bend : jump.getBends()) {
        copy.addBend(bend.getX(), bend.getY());
      }
      jumps.add(copy);
    }
    return new RawFlowGraph(
        source.getAddress(),
        source.getName(),
        source.getFunctionType(),
        blocks,
        jumps,
        source.getSide());
  }

  private static void copyPresentation(final IViewNode<?> from, final IViewNode<?> to) {
    to.setX(from.getX());
    to.setY(from.getY());
    to.setWidth(from.getWidth());
    to.setHeight(from.getHeight());
    to.setColor(from.getColor());
    to.setBorderColor(from.getBorderColor());
    to.setSelected(from.isSelected());
    to.setVisible(from.isVisible());
  }
}
