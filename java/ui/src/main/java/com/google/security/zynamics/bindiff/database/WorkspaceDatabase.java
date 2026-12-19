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

package com.google.security.zynamics.bindiff.database;

import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.bindiff.utils.BinDiffFileUtils;
import com.google.security.zynamics.zylib.io.FileUtils;
import java.io.File;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class WorkspaceDatabase extends SqliteDatabase {
  private static final String STATEMENT_CREATE_METADATA_TABLE =
      "CREATE TABLE IF NOT EXISTS metadata (version INT NOT NULL)";

  private static final String STATEMENT_CREATE_DIFFS_TABLE =
      "CREATE TABLE IF NOT EXISTS diffs ("
          + "matchesDbPath VARCHAR NOT NULL, isfunctiondiff NUMERIC NOT NULL DEFAULT 0)";

  public WorkspaceDatabase(final File database) throws SQLException {
    super(database);

    createTables();
  }

  private void setFormatVersionNumber() throws SQLException {
    try (final PreparedStatement statement =
        connection.prepareStatement("INSERT INTO metadata (version) VALUES (?)")) {
      statement.setInt(1, Constants.WORKSPACE_DATABASE_FORMAT_VERSION);
      statement.executeUpdate();
    }
  }

  private void createTables() throws SQLException {
    try (final Statement statement = connection.createStatement()) {
      statement.executeUpdate(STATEMENT_CREATE_METADATA_TABLE);
      setFormatVersionNumber();
    }
    try (final Statement statement = connection.createStatement()) {
      statement.executeUpdate(STATEMENT_CREATE_DIFFS_TABLE);
    }
  }

  public List<String> loadDiffPaths(final boolean isFunctionDiff) throws SQLException {
    final List<String> diffPaths = new ArrayList<>();
    try (final PreparedStatement statement =
        connection.prepareStatement("SELECT matchesDbPath FROM diffs WHERE isfunctiondiff = ?")) {
      statement.setBoolean(1, isFunctionDiff);

      final ResultSet result = statement.executeQuery();
      while (result.next()) {
        diffPaths.add(BinDiffFileUtils.forceFileSeparator(result.getString("matchesDbPath")));
      }
    } catch (final SQLException e) {
      if (isFunctionDiff) {
        throw new SQLException("Failed to load workspace: Couldn't load function diff paths.", e);
      }
      throw new SQLException("Failed to load workspace: Couldn't load diff paths.", e);
    }

    return diffPaths;
  }

  public void saveWorkspace(final Workspace workspace) throws SQLException {
    connection.setAutoCommit(false);
    // A failed insert must not erase the previously saved list.
    try (PreparedStatement clear = connection.prepareStatement("DELETE FROM diffs");
        PreparedStatement statement =
            connection.prepareStatement(
                "INSERT INTO diffs (matchesDbPath, isfunctiondiff) VALUES (?, ?)")) {
      clear.executeUpdate();
      final String workspaceRoot = FileUtils.ensureTrailingSlash(workspace.getWorkspaceDirPath());
      for (final Diff diff : workspace.getDiffList()) {
        String matchesDbPath = diff.getMatchesDatabase().getAbsolutePath();
        if (matchesDbPath.startsWith(workspaceRoot)) {
          matchesDbPath = matchesDbPath.substring(workspaceRoot.length());
        }

        statement.setString(1, matchesDbPath);
        statement.setInt(2, !diff.isFunctionDiff() ? 0 : 1);
        statement.addBatch();
      }
      statement.executeBatch();
      connection.commit();
    } catch (SQLException | RuntimeException | Error failure) {
      // Switching back to auto-commit before a successful rollback would commit the DELETE.
      try {
        connection.rollback();
        connection.setAutoCommit(true);
      } catch (SQLException cleanup) {
        failure.addSuppressed(cleanup);
      }
      if (failure instanceof SQLException) {
        throw new SQLException(
            "Failed to save workspace file. Couldn't write new entries: " + failure.getMessage(),
            failure);
      }
      throw failure;
    }
    connection.setAutoCommit(true);
  }
}
