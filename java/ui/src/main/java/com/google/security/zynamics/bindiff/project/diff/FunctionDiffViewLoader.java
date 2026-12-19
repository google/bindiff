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
import com.google.security.zynamics.bindiff.enums.EViewType;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewOpener;
import com.google.security.zynamics.bindiff.io.matches.DiffRequestMessage;
import com.google.security.zynamics.bindiff.project.builders.RawCombinedFlowGraphBuilder;
import com.google.security.zynamics.bindiff.project.matches.FunctionDiffMetadata;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.bindiff.utils.BinDiffFileUtils;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.gui.ProgressDialogs.CEndlessHelperThread;
import java.io.File;
import java.io.IOException;
import java.util.Objects;

/** Loads flow graphs into a new view. */
public class FunctionDiffViewLoader extends CEndlessHelperThread {
  private final DiffRequestMessage data;
  private final GraphViewOpener opener;
  private final File workspaceFile;

  public FunctionDiffViewLoader(
      DiffRequestMessage data, GraphViewOpener opener, File workspaceFile) {
    this.data = checkNotNull(data);
    this.opener = checkNotNull(opener);
    this.workspaceFile = workspaceFile;
  }

  private void createSingleFunctionDiffFlowGraphView(
      Diff diff,
      FunctionMatchData functionMatch,
      RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
          combinedFlowGraph)
      throws GraphCreationException {
    RawFunction priFunction =
        diff.getFunction(functionMatch.getIAddress(ESide.PRIMARY), ESide.PRIMARY);
    RawFunction secFunction =
        diff.getFunction(functionMatch.getIAddress(ESide.SECONDARY), ESide.SECONDARY);

    String name = diff.getMatchesDatabase().getName();
    name =
        BinDiffFileUtils.forceFilenameEndsNotWithExtension(
            name, Constants.BINDIFF_MATCHES_DB_EXTENSION);

    if (workspaceFile == null
        || !diff.getMatchesDatabase()
            .toPath()
            .toAbsolutePath()
            .normalize()
            .startsWith(workspaceFile.toPath().toAbsolutePath().normalize().getParent())) {
      name = String.format("%s vs %s", priFunction.getName(), secFunction.getName());
    }

    var viewData =
        new FlowGraphViewData(diff, combinedFlowGraph, name, EViewType.SINGLE_FUNCTION_DIFF_VIEW);
    opener.openFlowGraph(viewData, functionMatch, this::setDescription);
  }

  @Override
  protected void runExpensiveCommand() throws Exception {
    Diff diff = data.getDiff();
    boolean saved = diff != null;
    var matchesFile = saved ? diff.getMatchesDatabase() : new File(data.getMatchesDBPath());
    if (!matchesFile.isFile()) {
      throw new IOException("The function matches database is missing.");
    }

    try (MatchesDatabase matchesDB = new MatchesDatabase(matchesFile)) {
      FunctionDiffMetadata metaData = matchesDB.loadFunctionDiffMetadata(!saved);
      if (!saved) {
        diff =
            new Diff(
                metaData,
                matchesFile,
                new File(data.getBinExportPath(ESide.PRIMARY)),
                new File(data.getBinExportPath(ESide.SECONDARY)),
                true);
      } else {
        var original = (FunctionDiffMetadata) diff.getMetadata();
        for (var side : ESide.values()) {
          if (!metaData.getFunctionAddress(side).equals(original.getFunctionAddress(side))
              || !Objects.equals(metaData.getIdbName(side), original.getIdbName(side))
              || !Objects.equals(metaData.getImageHash(side), original.getImageHash(side))) {
            throw new IOException("The saved function pair changed. Reload the workspace.");
          }
        }
      }

      // A workspace view already has its function pair. Only new requests supply addresses.
      new DiffLoader().loadDiff(diff, saved ? null : data);

      if (diff.getCallGraph(ESide.PRIMARY).getNodes().size() != 1) {
        throw new IllegalStateException("Expected one vertex in the primary function graph.");
      }
      if (diff.getCallGraph(ESide.SECONDARY).getNodes().size() != 1) {
        throw new IllegalStateException("Expected one vertex in the secondary function graph.");
      }

      RawFunction priFunction = diff.getCallGraph(ESide.PRIMARY).getNodes().get(0);
      RawFunction secFunction = diff.getCallGraph(ESide.SECONDARY).getNodes().get(0);

      priFunction.setSizeOfBasicBlocks(metaData.getSizeOfBasicBlocks(ESide.PRIMARY));
      secFunction.setSizeOfBasicBlocks(metaData.getSizeOfBasicBlocks(ESide.SECONDARY));
      priFunction.setSizeOfJumps(metaData.getSizeOfJumps(ESide.PRIMARY));
      secFunction.setSizeOfJumps(metaData.getSizeOfJumps(ESide.SECONDARY));
      priFunction.setSizeOfInstructions(metaData.getSizeOfInstructions(ESide.PRIMARY));
      secFunction.setSizeOfInstructions(metaData.getSizeOfInstructions(ESide.SECONDARY));

      IAddress priFunctionAddr = priFunction.getAddress();
      IAddress secFunctionAddr = secFunction.getAddress();

      metaData.setFunctionAddr(priFunctionAddr, ESide.PRIMARY);
      metaData.setFunctionAddr(secFunctionAddr, ESide.SECONDARY);
      metaData.setFunctionName(priFunction.getName(), ESide.PRIMARY);
      metaData.setFunctionName(secFunction.getName(), ESide.SECONDARY);
      metaData.setFunctionType(priFunction.getFunctionType(), ESide.PRIMARY);
      metaData.setFunctionType(secFunction.getFunctionType(), ESide.SECONDARY);

      FunctionMatchData functionMatch =
          diff.getMatches().getFunctionMatch(priFunctionAddr, ESide.PRIMARY);
      if (functionMatch == null
          || !secFunctionAddr.equals(functionMatch.getIAddress(ESide.SECONDARY))) {
        throw new IOException("The loaded functions do not match the saved pair.");
      }
      matchesDB.loadBasicBlockMatches(functionMatch);

      RawFlowGraph priFlowGraph;
      RawFlowGraph secFlowGraph;
      try (var comments =
          workspaceFile == null ? null : new CommentsDatabase(workspaceFile, true)) {
        priFlowGraph = DiffLoader.loadRawFlowGraph(comments, diff, priFunctionAddr, ESide.PRIMARY);
        secFlowGraph =
            DiffLoader.loadRawFlowGraph(comments, diff, secFunctionAddr, ESide.SECONDARY);
      }
      RawCombinedFlowGraph<RawCombinedBasicBlock, RawCombinedJump<RawCombinedBasicBlock>>
          combinedFlowGraph;
      combinedFlowGraph =
          RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
              functionMatch, priFlowGraph, secFlowGraph);

      createSingleFunctionDiffFlowGraphView(diff, functionMatch, combinedFlowGraph);
    }
  }
}
