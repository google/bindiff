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

package com.google.security.zynamics.bindiff.project.diff;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.database.CommentsDatabase;
import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewOpener;
import com.google.security.zynamics.bindiff.project.builders.RawCombinedFlowGraphBuilder;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Triple;
import com.google.security.zynamics.zylib.gui.ProgressDialogs.CEndlessHelperThread;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashSet;

public class FlowGraphViewLoader extends CEndlessHelperThread {
  private final GraphViewOpener opener;
  private final File workspaceFile;
  private final LinkedHashSet<Triple<Diff, IAddress, IAddress>> viewsAddrs;

  public FlowGraphViewLoader(
      GraphViewOpener opener,
      File workspaceFile,
      LinkedHashSet<Triple<Diff, IAddress, IAddress>> viewsAddrs) {
    this.opener = checkNotNull(opener);
    this.workspaceFile = workspaceFile;
    this.viewsAddrs = checkNotNull(viewsAddrs);
  }

  private void openFlowGraph(
      final Diff diff, final IAddress priFunctionAddr, final IAddress secFunctionAddr)
      throws IOException, GraphCreationException, SQLException {
    RawFlowGraph primaryRawFlowGraph = null;
    RawFlowGraph secondaryRawFlowGraph = null;
    final FunctionMatchData functionMatch =
        loadFunctionMatchData(diff, priFunctionAddr, secFunctionAddr);
    try (var database = workspaceFile == null ? null : new CommentsDatabase(workspaceFile, true)) {
      if (priFunctionAddr != null) {
        setDescription("Loading primary raw function data...");
        primaryRawFlowGraph =
            DiffLoader.loadRawFlowGraph(database, diff, priFunctionAddr, ESide.PRIMARY);
      }
      if (secFunctionAddr != null) {
        setDescription("Loading secondary raw function data...");
        secondaryRawFlowGraph =
            DiffLoader.loadRawFlowGraph(database, diff, secFunctionAddr, ESide.SECONDARY);
      }
    }

    setDescription("Building combined flow graph...");
    final RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
        combinedRawFlowGraph =
            RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
                functionMatch, primaryRawFlowGraph, secondaryRawFlowGraph);

    setDescription("Creating flow graph view...");
    var view = new FlowGraphViewData(diff, combinedRawFlowGraph);
    opener.openFlowGraph(view, functionMatch, this::setDescription);
  }

  private FunctionMatchData loadFunctionMatchData(
      final Diff diff, final IAddress priFunctionAddr, final IAddress secFunctionAddr)
      throws IOException {
    final FunctionMatchData functionMatch =
        diff.getMatches().getFunctionMatch(priFunctionAddr, ESide.PRIMARY);
    if (functionMatch != null) {
      try {
        String viewName = diff.getDiffName();
        if (!diff.isFunctionDiff()) {
          final RawFunction priFunction =
              diff.getCallGraph(ESide.PRIMARY).getFunction(priFunctionAddr);
          final RawFunction secFunction =
              diff.getCallGraph(ESide.SECONDARY).getFunction(secFunctionAddr);

          if (priFunction != null) {
            viewName = priFunction.getName();
          }

          if (secFunction != null) {
            viewName +=
                priFunction == null ? secFunction.getName() : " vs " + secFunction.getName();
          }
        }
        try (final MatchesDatabase matchesDb = new MatchesDatabase(diff.getMatchesDatabase())) {
          setGeneralDescription(String.format("Loading '%s'", viewName));
          setDescription("Please wait...");
          matchesDb.loadBasicBlockMatches(functionMatch);
        }
      } catch (final IOException | SQLException e) {
        throw new IOException(
            "Couldn't read flow graph basic block and instruction matches from database: "
                + e.getMessage());
      }
    }
    return functionMatch;
  }

  @Override
  protected void runExpensiveCommand() throws Exception {
    for (final Triple<Diff, IAddress, IAddress> viewAddrs : viewsAddrs) {
      openFlowGraph(viewAddrs.first(), viewAddrs.second(), viewAddrs.third());
    }
  }
}
