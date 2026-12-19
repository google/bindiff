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

import com.google.common.flogger.FluentLogger;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.matches.DiffMetadata;
import com.google.security.zynamics.bindiff.project.matches.MatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCallGraph;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewManager;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.bindiff.utils.BinDiffFileUtils;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.ListenerProvider;
import com.google.security.zynamics.zylib.io.FileUtils;
import java.io.File;
import java.io.IOException;
import java.util.List;

public final class Diff {
  private static final FluentLogger logger = FluentLogger.forEnclosingClass();

  private final ListenerProvider<DiffListener> listenerProvider = new ListenerProvider<>();

  private File matchesDatabaseFile;
  private File primaryExportFile;
  private File secondaryExportFile;

  private String priExportMD5 = null;
  private String secExportMD5 = null;

  private final ViewManager viewManager = new ViewManager();

  private RawCallGraph primaryCallGraph = null;
  private RawCallGraph secondaryCallGraph = null;

  private final DiffMetadata metadata;

  private final boolean isFunctionDiff;

  private MatchData matches;
  private boolean loaded = false;

  public Diff(
      final DiffMetadata preloadedMatches,
      final File binDiffBinary,
      final File primaryExportFile,
      final File secondaryExportFile,
      final boolean isFunctionDiff) {
    this.metadata = checkNotNull(preloadedMatches);
    this.matchesDatabaseFile = checkNotNull(binDiffBinary);
    this.primaryExportFile = checkNotNull(primaryExportFile);
    this.secondaryExportFile = checkNotNull(secondaryExportFile);
    this.isFunctionDiff = isFunctionDiff;
  }

  private void close() {
    primaryCallGraph = null;
    secondaryCallGraph = null;

    if (matches != null) {
      matches.close();
    }

    loaded = false;
  }

  Diff copyFunctionDiff(DiffMetadata savedMetadata, File database, File primary, File secondary) {
    Diff copy = new Diff(savedMetadata, database, primary, secondary, true);
    copy.loaded = loaded;
    for (ESide side : ESide.values()) {
      RawCallGraph graph = getCallGraph(side);
      if (graph != null) {
        RawFunction original = graph.getNodes().get(0);
        RawFunction function =
            new RawFunction(
                original.getAddress(), original.getName(), original.getFunctionType(), side);
        function.setSizeOfBasicBlocks(original.getSizeOfBasicBlocks());
        function.setSizeOfJumps(original.getSizeOfJumps());
        function.setSizeOfInstructions(original.getSizeOfInstructions());
        function.setComment(original.getComment());
        copy.setCallGraph(new RawCallGraph(List.of(function), List.of(), side), side);
      }
    }
    // The caller loads and links matches from the staged database before publication.
    return copy;
  }

  void transferView(FlowGraphViewData view, Diff target) {
    if (view.getDiff() != this) {
      throw new IllegalArgumentException("Cannot save a view owned by another diff");
    }
    view.setViewName(
        BinDiffFileUtils.forceFilenameEndsNotWithExtension(
            target.matchesDatabaseFile.getName(), Constants.BINDIFF_MATCHES_DB_EXTENSION));
    view.moveTo(target);
  }

  public void addListener(final DiffListener listener) {
    listenerProvider.addListener(listener);
  }

  public void closeDiff() {
    logger.atInfo().log("Unloading Diff '%s'", getDiffName());
    if (matches == null) {
      return;
    }

    close();

    for (final DiffListener listener : listenerProvider) {
      listener.unloadedDiff(this);
    }
  }

  public String getBinExportMD5(final ESide side) throws IOException {
    if (priExportMD5 == null) {
      priExportMD5 = FileUtils.calcMD5(primaryExportFile);
    }
    if (secExportMD5 == null) {
      secExportMD5 = FileUtils.calcMD5(secondaryExportFile);
    }

    return ESide.PRIMARY == side ? priExportMD5 : secExportMD5;
  }

  public RawCallGraph getCallGraph(final ESide side) {
    return side == ESide.PRIMARY ? primaryCallGraph : secondaryCallGraph;
  }

  public String getDiffFolder() {
    return getMatchesDatabase().getParent();
  }

  public DiffMetadata getDiffMetaData() {
    return metadata;
  }

  public String getDiffName() {
    return matchesDatabaseFile.getName();
  }

  public File getExportFile(final ESide side) {
    return side == ESide.PRIMARY ? primaryExportFile : secondaryExportFile;
  }

  public RawFunction getFunction(final IAddress functionAddr, final ESide side) {
    return getCallGraph(side).getFunction(functionAddr);
  }

  public ListenerProvider<DiffListener> getListener() {
    return listenerProvider;
  }

  public MatchData getMatches() {
    return matches;
  }

  public File getMatchesDatabase() {
    return matchesDatabaseFile;
  }

  public DiffMetadata getMetadata() {
    return metadata;
  }

  public ViewManager getViewManager() {
    return viewManager;
  }

  public boolean isFunctionDiff() {
    return isFunctionDiff;
  }

  public boolean isLoaded() {
    return loaded;
  }

  public void removeDiff() {
    logger.atInfo().log("Removing Diff '%s'", getDiffName());

    close();

    for (final DiffListener listener : listenerProvider) {
      listener.unloadedDiff(this);
    }

    for (final DiffListener listener : listenerProvider) {
      listener.removedDiff(this);
    }
  }

  public void removeListener(final DiffListener listener) {
    listenerProvider.removeListener(listener);
  }

  public void setCallGraph(final RawCallGraph callGraph, final ESide side) {
    if (side == ESide.PRIMARY) {
      primaryCallGraph = callGraph;
    } else {
      secondaryCallGraph = callGraph;
    }
  }

  public void setExportFile(final File newExportFile, final ESide side) {
    if (!isFunctionDiff()) {
      throw new UnsupportedOperationException(
          "Unsupported operation: Export file names can only be updated if the diff is a function"
              + " diff.");
    }

    if (side == ESide.PRIMARY) {
      primaryExportFile = newExportFile;
      priExportMD5 = null;
    } else {
      secondaryExportFile = newExportFile;
      secExportMD5 = null;
    }
  }

  public void setLoaded(final boolean loaded) {
    this.loaded = loaded;
  }

  public void setMatches(final MatchData matches) {
    this.matches = matches;
  }

  public void setMatchesDatabase(final File newMatchesDatabaseFile) {
    if (!isFunctionDiff()) {
      throw new UnsupportedOperationException(
          "Matches database file can only be updated if the diff is a function diff.");
    }

    matchesDatabaseFile = newMatchesDatabaseFile;
  }

  public void willOverwriteDiff(final String overwritePath) {
    for (final DiffListener listener : listenerProvider) {
      listener.willOverwriteDiff(overwritePath);
    }
  }
}
