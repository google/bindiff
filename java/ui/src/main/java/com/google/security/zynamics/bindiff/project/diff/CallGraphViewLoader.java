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

import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewOpener;
import com.google.security.zynamics.bindiff.io.matches.DiffRequestMessage;
import com.google.security.zynamics.bindiff.project.builders.RawCombinedCallGraphBuilder;
import com.google.security.zynamics.bindiff.project.matches.FunctionDiffMetadata;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCallGraph;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedCallGraph;
import com.google.security.zynamics.bindiff.project.userview.CallGraphViewData;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.google.security.zynamics.zylib.gui.ProgressDialogs.CEndlessHelperThread;
import java.io.File;

/** Loads call graphs into a new view. */
public class CallGraphViewLoader extends CEndlessHelperThread {
  private final DiffRequestMessage data;
  private final GraphViewOpener opener;

  public CallGraphViewLoader(Diff diff, GraphViewOpener opener) {
    this(new DiffRequestMessage(checkNotNull(diff)), opener);
  }

  public CallGraphViewLoader(DiffRequestMessage data, GraphViewOpener opener) {
    this.data = checkNotNull(data);
    this.opener = checkNotNull(opener);
  }

  private CallGraphViewData loadCallGraphs(final Diff diff) throws GraphCreationException {
    // Note: Primary and secondary raw call graphs are already loaded with the diff itself.
    final RawCallGraph primaryCallGraph = diff.getCallGraph(ESide.PRIMARY);
    final RawCallGraph secondaryCallGraph = diff.getCallGraph(ESide.SECONDARY);

    setDescription("Building raw call graph...");
    RawCombinedCallGraph combinedCallGraph =
        RawCombinedCallGraphBuilder.buildCombinedCallgraph(
            diff.getMatches(), primaryCallGraph, secondaryCallGraph);

    setDescription("Building view call graph...");
    return new CallGraphViewData(diff, combinedCallGraph);
  }

  @Override
  protected void runExpensiveCommand() throws Exception {
    Diff diff = data.getDiff();
    if (diff == null) {
      final File matchesFile = new File(data.getMatchesDBPath());

      try (final MatchesDatabase matchesDB = new MatchesDatabase(matchesFile)) {
        final FunctionDiffMetadata metadata = matchesDB.loadFunctionDiffMetadata(true);
        final File primaryExportFile = new File(data.getBinExportPath(ESide.PRIMARY));
        final File secondaryExportFile = new File(data.getBinExportPath(ESide.SECONDARY));

        diff = new Diff(metadata, matchesFile, primaryExportFile, secondaryExportFile, false);
        final DiffLoader diffLoader = new DiffLoader();
        diffLoader.loadDiff(diff, data);
      }
    }
    opener.openCallGraph(
        loadCallGraphs(diff),
        new CAddress(data.getFunctionAddress(ESide.PRIMARY)),
        this::setDescription);
  }
}
