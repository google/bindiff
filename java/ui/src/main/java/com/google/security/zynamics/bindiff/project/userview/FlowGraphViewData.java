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

package com.google.security.zynamics.bindiff.project.userview;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.enums.EViewType;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.zylib.disassembly.IAddress;

public class FlowGraphViewData extends ViewData {
  private RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      combinedRawFlowgraph;

  public FlowGraphViewData(
      Diff diff,
      RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>> graph) {
    this(
        diff,
        graph,
        getViewName(diff, graph.getPrimaryAddress(), graph.getSecondaryAddress()),
        EViewType.FUNCTION_DIFF_VIEW);
  }

  public FlowGraphViewData(
      Diff diff,
      RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>> graph,
      String name,
      EViewType viewType) {
    super(diff, name, viewType);
    this.combinedRawFlowgraph = checkNotNull(graph);
  }

  @Override
  public IAddress getAddress(final ESide side) {
    return side == ESide.PRIMARY
        ? combinedRawFlowgraph.getPrimaryAddress()
        : combinedRawFlowgraph.getSecondaryAddress();
  }

  public RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
      getCombinedRawGraph() {
    return combinedRawFlowgraph;
  }

  public String getFunctionName(final ESide side) {
    RawFlowGraph graph = getRawGraph(side);
    return graph == null ? null : graph.getName();
  }

  public void replaceFlowGraph(
      RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>> graph) {
    if (!hasAddresses(graph.getPrimaryAddress(), graph.getSecondaryAddress())) {
      throw new IllegalArgumentException("Cannot change the function pair of an open view");
    }
    combinedRawFlowgraph = graph;
  }

  @Override
  public RawFlowGraph getRawGraph(final ESide side) {
    return side == ESide.PRIMARY
        ? combinedRawFlowgraph.getPrimaryFlowgraph()
        : combinedRawFlowgraph.getSecondaryFlowgraph();
  }

  private RawFunction getPrimaryFunction() {
    IAddress address = getAddress(ESide.PRIMARY);
    return address == null ? null : getDiff().getFunction(address, ESide.PRIMARY);
  }

  @Override
  public boolean isCallGraphView() {
    return false;
  }

  public boolean isChangedOnlyInstructions() {
    final RawFunction function = getPrimaryFunction();
    return function != null && function.isChangedInstructionsOnlyMatch();
  }

  public boolean isChangedStructural() {
    final RawFunction function = getPrimaryFunction();
    return function != null && function.isChangedStructuralMatch();
  }

  @Override
  public boolean isFlowGraphView() {
    return true;
  }

  public boolean isMatched() {
    final RawFunction function = getPrimaryFunction();
    return function != null && function.getMatchedFunction() != null;
  }

  public boolean isMatchedIdentical() {
    final RawFunction function = getPrimaryFunction();
    return function != null && function.isIdenticalMatch();
  }
}
