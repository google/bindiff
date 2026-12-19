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

import com.google.common.flogger.FluentLogger;
import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.bindiff.utils.BinDiffFileUtils;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Prepare a new function view off the event thread. Never overwrite another view's files. */
public final class FunctionDiffSaveAs implements AutoCloseable {
  private static final FluentLogger logger = FluentLogger.forEnclosingClass();

  private final Diff source;
  private final File database;
  private final File primary;
  private final File secondary;
  private final Map<Path, Path> copies = new LinkedHashMap<>();
  private final Map<Path, BasicFileAttributes> shared = new LinkedHashMap<>();
  private final List<Path> created = new ArrayList<>();
  private Diff saved;
  private FunctionMatchData preparedSourceMatch;
  private FunctionMatchData preparedEdits;

  public FunctionDiffSaveAs(Diff source, File database, File primary, File secondary) {
    this.source = source;
    this.database = database;
    this.primary = primary;
    this.secondary = secondary;
  }

  private Path stage(File target) throws IOException {
    Path temp = Files.createTempFile(database.toPath().getParent(), ".bindiff-", ".tmp");
    copies.put(target.toPath(), temp);
    return temp;
  }

  private void prepareExport(ESide side, File target) throws IOException {
    File input = source.getExportFile(side);
    if (target.exists()) {
      Path path = target.toPath();
      shared.put(path, Files.readAttributes(path, BasicFileAttributes.class));
      if (!com.google.common.io.Files.asByteSource(input)
          .contentEquals(com.google.common.io.Files.asByteSource(target))) {
        throw new IOException("Choose a different export name: " + target.getName());
      }
    } else {
      Files.copy(input.toPath(), stage(target), StandardCopyOption.REPLACE_EXISTING);
    }
  }

  public void prepare() throws IOException, SQLException {
    prepare(null);
  }

  public void prepare(FunctionMatchData edits) throws IOException, SQLException {
    if (!copies.isEmpty() || !shared.isEmpty() || saved != null) {
      throw new IllegalStateException("Save already prepared.");
    }
    if (!source.isFunctionDiff() || !source.isLoaded() || !source.getMatchesDatabase().isFile()) {
      throw new IOException("The original function diff is unavailable.");
    }
    if (database.exists()) {
      throw new IOException("Choose a new view name.");
    }
    if (database.getParentFile() == null
        || !database.getParentFile().equals(primary.getParentFile())
        || !database.getParentFile().equals(secondary.getParentFile())
        || primary.equals(secondary)
        || database.equals(primary)
        || database.equals(secondary)) {
      throw new IOException("Choose distinct file names in the same view folder.");
    }
    for (ESide side : ESide.values()) {
      if (source.getCallGraph(side) == null || source.getCallGraph(side).getNodes().size() != 1) {
        throw new IOException("Expected one function on each side.");
      }
    }
    var primaryFunction = source.getCallGraph(ESide.PRIMARY).getNodes().get(0);
    var secondaryFunction = source.getCallGraph(ESide.SECONDARY).getNodes().get(0);
    var matches = source.getMatches();
    var sourceMatch =
        matches == null
            ? null
            : matches.getFunctionMatch(primaryFunction.getAddress(), ESide.PRIMARY);
    if (sourceMatch == null
        || !sourceMatch.getIAddress(ESide.SECONDARY).equals(secondaryFunction.getAddress())
        || (edits != null
            && (!edits.getIAddress(ESide.PRIMARY).equals(primaryFunction.getAddress())
                || !edits.getIAddress(ESide.SECONDARY).equals(secondaryFunction.getAddress())))) {
      throw new IOException("The edits do not belong to the open function pair.");
    }
    prepareExport(ESide.PRIMARY, primary);
    prepareExport(ESide.SECONDARY, secondary);
    File snapshot = stage(database).toFile();
    try (var input = new MatchesDatabase(source.getMatchesDatabase())) {
      input.snapshot(snapshot);
    }
    try (var output = new MatchesDatabase(snapshot)) {
      output.changeExportFilename(exportName(primary), ESide.PRIMARY);
      output.changeExportFilename(exportName(secondary), ESide.SECONDARY);
      output.changeFileTable(source);
      var metadata = output.loadFunctionDiffMetadata(false);
      for (ESide side : ESide.values()) {
        var function = source.getCallGraph(side).getNodes().get(0);
        if (!function.getAddress().equals(metadata.getFunctionAddress(side))
            || !Objects.equals(
                source.getMetadata().getImageHash(side), metadata.getImageHash(side))) {
          throw new IOException("The matches database does not belong to the open functions.");
        }
      }
      if (!exportName(primary).equals(metadata.getIdbName(ESide.PRIMARY))
          || !exportName(secondary).equals(metadata.getIdbName(ESide.SECONDARY))) {
        throw new IOException("The stored export names do not match the selected files.");
      }
      var stored = edits == null ? null : output.saveEditedMatch(metadata, sourceMatch, edits);
      var copy = source.copyFunctionDiff(metadata, database, primary, secondary);
      var copiedMatches = output.loadFunctionMatches(copy);
      var copiedMatch = copiedMatches.getFunctionMatch(primaryFunction.getAddress(), ESide.PRIMARY);
      if (copiedMatch == null
          || !copiedMatch.getIAddress(ESide.SECONDARY).equals(secondaryFunction.getAddress())) {
        throw new IOException("The staged function pair does not match the open functions.");
      }
      if (stored != null) {
        copiedMatch.replaceBasicBlockMatches(stored);
      } else if (sourceMatch.isLoaded()) {
        output.loadVerifiedBlockMatches(copiedMatch, sourceMatch);
      }
      copy.setMatches(copiedMatches);
      var left = copy.getCallGraph(ESide.PRIMARY).getNodes().get(0);
      var right = copy.getCallGraph(ESide.SECONDARY).getNodes().get(0);
      left.setMatch(right, copiedMatch);
      right.setMatch(left, copiedMatch);
      copiedMatches.setSizeOfChangedFunctions(left.isChanged() ? 1 : 0);
      saved = copy;
      preparedSourceMatch = sourceMatch;
      preparedEdits = edits;
    }
  }

  /** True only for the exact edit instance used to prepare this copy. */
  public boolean isPreparedFor(FunctionMatchData edits) {
    return saved != null && preparedEdits == edits;
  }

  private static String exportName(File target) {
    return BinDiffFileUtils.forceFilenameEndsNotWithExtension(
        target.getName(), Constants.BINDIFF_BINEXPORT_EXTENSION);
  }

  /** Publish the index only after both exports and the validated snapshot are in place. */
  public void commit(Workspace workspace, FlowGraphViewData view) throws SQLException, IOException {
    if (saved == null
        || view.getDiff() != source
        || !source.isLoaded()
        || source.getMatches() == null
        || source.getMatches().getFunctionMatch(view.getAddress(ESide.PRIMARY), ESide.PRIMARY)
            != preparedSourceMatch
        || !preparedSourceMatch
            .getIAddress(ESide.SECONDARY)
            .equals(view.getAddress(ESide.SECONDARY))
        || !workspace.isLoaded()
        || !workspace.getWorkspaceFile().isFile()
        || workspace.containsDiff(database.getPath())) {
      throw new IOException("The view or its destination is no longer available.");
    }
    // Compare bytes on the worker. Before publishing, cheaply detect a replacement or edit.
    for (var entry : shared.entrySet()) {
      var before = entry.getValue();
      var now = Files.readAttributes(entry.getKey(), BasicFileAttributes.class);
      if (now.size() != before.size()
          || !now.lastModifiedTime().equals(before.lastModifiedTime())
          || !Objects.equals(now.fileKey(), before.fileKey())) {
        throw new IOException("Export changed while saving: " + entry.getKey().getFileName());
      }
    }
    for (var entry : copies.entrySet()) {
      Files.move(entry.getValue(), entry.getKey());
      created.add(entry.getKey());
    }
    try {
      workspace.addDiff(saved);
    } finally {
      // A listener can fail after persistence. Never delete files the workspace now owns.
      if (workspace.getDiffList().contains(saved)) {
        created.clear();
      }
    }
    source.transferView(view, saved);
  }

  @Override
  public void close() {
    created.addAll(copies.values());
    for (Path file : created) {
      try {
        Files.deleteIfExists(file);
      } catch (IOException failure) {
        logger.atWarning().withCause(failure).log("Could not clean up %s", file);
      }
    }
    shared.clear();
    copies.clear();
    saved = null;
    preparedSourceMatch = null;
    preparedEdits = null;
    created.clear();
  }
}
