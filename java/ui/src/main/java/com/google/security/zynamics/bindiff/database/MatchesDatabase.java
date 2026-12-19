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

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.io.BinExport2Reader;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.diff.DiffDirectories;
import com.google.security.zynamics.bindiff.project.matches.AddressPair;
import com.google.security.zynamics.bindiff.project.matches.BasicBlockMatchData;
import com.google.security.zynamics.bindiff.project.matches.DiffMetadata;
import com.google.security.zynamics.bindiff.project.matches.FunctionDiffMetadata;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.matches.IAddressPair;
import com.google.security.zynamics.bindiff.project.matches.InstructionMatchData;
import com.google.security.zynamics.bindiff.project.matches.MatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCall;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.types.Matches;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import java.io.File;
import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class MatchesDatabase extends SqliteDatabase {
  public static final int UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID = -1;

  private static final int DEFAULT_FILE_TABLE_COLUMN_COUNT = 13;

  // Maximum number of bound parameters per statement. This is SQLite's
  // SQLITE_MAX_VARIABLE_NUMBER default for versions prior to 3.32.0.
  private static final int MAX_QUERY_PARAMETERS = 999;

  public MatchesDatabase(File matchesDatabase) throws SQLException {
    super(matchesDatabase);
  }

  // The in-memory model does not carry the per-pair evaluation flag.
  private Set<AddressPair> evaluatedPairs(int functionId) throws SQLException {
    var pairs = new HashSet<AddressPair>();
    try (var statement =
        connection.prepareStatement(
            "SELECT address1, address2 FROM basicblock WHERE functionid = ? AND evaluate")) {
      statement.setInt(1, functionId);
      try (var result = statement.executeQuery()) {
        while (result.next()) {
          pairs.add(new AddressPair(result.getLong(1), result.getLong(2)));
        }
      }
    }
    return pairs;
  }

  private int addBasicBlockMatches(
      int functionMatchId, FunctionMatchData functionMatch, Set<AddressPair> evaluated)
      throws SQLException {
    if (functionMatch.getBasicBlockMatches().isEmpty()) {
      return UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID;
    }
    long nextId = getNextBasicBlockMatchId();
    int manualMatchAlgoId = UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID;

    try (PreparedStatement basicBlockStatement =
            connection.prepareStatement("INSERT INTO basicblock VALUES (?, ?, ?, ?, ?, ?)");
        PreparedStatement instructionStatement =
            connection.prepareStatement("INSERT INTO instruction VALUES (?, ?, ?)")) {
      for (BasicBlockMatchData basicBlockMatch : functionMatch.getBasicBlockMatches()) {
        int matchAlgoId = basicBlockMatch.getAlgorithmId();
        boolean manual = matchAlgoId == UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID;
        if (manual) {
          if (manualMatchAlgoId == UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID) {
            manualMatchAlgoId = getAlgorithmIdForManuallyMatchedBasicBlocks();
          }
          matchAlgoId = manualMatchAlgoId;
        }

        long primary = basicBlockMatch.getAddress(ESide.PRIMARY);
        long secondary = basicBlockMatch.getAddress(ESide.SECONDARY);
        basicBlockStatement.setLong(1, nextId);
        basicBlockStatement.setInt(2, functionMatchId);
        basicBlockStatement.setLong(3, primary);
        basicBlockStatement.setLong(4, secondary);
        basicBlockStatement.setInt(5, matchAlgoId);
        basicBlockStatement.setBoolean(
            6, manual || evaluated.contains(new AddressPair(primary, secondary)));

        basicBlockStatement.addBatch();

        for (InstructionMatchData instructionMatch : basicBlockMatch.getInstructionMatches()) {
          instructionStatement.setLong(1, nextId);
          instructionStatement.setLong(2, instructionMatch.getAddress(ESide.PRIMARY));
          instructionStatement.setLong(3, instructionMatch.getAddress(ESide.SECONDARY));

          instructionStatement.addBatch();
        }

        nextId++;
      }

      basicBlockStatement.executeBatch();
      instructionStatement.executeBatch();
    }
    return manualMatchAlgoId;
  }

  private void alterFileTable() throws SQLException {
    try (PreparedStatement files = connection.prepareStatement("SELECT * FROM file");
        ResultSet result = files.executeQuery()) {
      if (result.getMetaData().getColumnCount() == DEFAULT_FILE_TABLE_COLUMN_COUNT) {
        try (PreparedStatement addFunctionName =
                connection.prepareStatement("ALTER TABLE file ADD COLUMN functionname VARCHAR");
            PreparedStatement addFunctionType =
                connection.prepareStatement("ALTER TABLE file ADD COLUMN functiontype INT")) {
          addFunctionName.executeUpdate();
          addFunctionType.executeUpdate();
        }
      }
    }
  }

  private int countFunctionSimilarity(double intervalStart, double intervalEnd)
      throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement(
            "SELECT COUNT(*) AS intervalcount FROM function "
                + "WHERE similarity >= ? AND similarity < ?")) {
      statement.setDouble(1, intervalStart);
      statement.setDouble(2, intervalEnd);

      ResultSet result = statement.executeQuery();
      if (result.next()) {
        return result.getInt("intervalcount");
      }
    }
    return 0;
  }

  private int[] countFunctionSimilarityIntervals() throws SQLException {
    var similarityIntervalCounts = new int[11];
    for (int i = 0; i <= 10; i++) {
      similarityIntervalCounts[i] = countFunctionSimilarity(i * 0.1, (i + 1) * 0.1);
    }
    return similarityIntervalCounts;
  }

  private int countMatchedFunctions() throws SQLException {
    try (Statement statement = connection.createStatement()) {
      ResultSet result =
          statement.executeQuery("SELECT COUNT(*) AS matchedfunctioncount FROM function");
      if (result.next()) {
        return result.getInt("matchedfunctioncount");
      }
    }
    return 0;
  }

  private void deleteBasicBlockMatches(int functionId) throws SQLException {
    try (PreparedStatement instructions =
            connection.prepareStatement(
                "DELETE FROM instruction WHERE basicblockid IN (SELECT id FROM basicblock WHERE"
                    + " functionid = ?)");
        PreparedStatement blocks =
            connection.prepareStatement("DELETE FROM basicblock WHERE functionid = ?")) {
      instructions.setInt(1, functionId);
      instructions.executeUpdate();
      blocks.setInt(1, functionId);
      blocks.executeUpdate();
    }
  }

  private int getAlgorithmIdForManuallyMatchedBasicBlocks() throws SQLException {
    try (PreparedStatement statement =
            connection.prepareStatement(
                "SELECT id FROM basicblockalgorithm WHERE name = 'basicblock: manual'");
        ResultSet result = statement.executeQuery()) {
      if (!result.next()) {
        throw new SQLException("No manual block match algorithm in the matches database.");
      }
      int id = result.getInt(1);
      if (result.next()) {
        throw new SQLException("The manual block match algorithm is not unique.");
      }
      return id;
    }
  }

  private int getFunctionMatchId(FunctionMatchData functionMatch) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement(
            "SELECT id FROM function WHERE address1 = ? AND address2 = ?")) {

      statement.setLong(1, functionMatch.getAddress(ESide.PRIMARY));
      statement.setLong(2, functionMatch.getAddress(ESide.SECONDARY));

      try (ResultSet result = statement.executeQuery()) {
        if (!result.next()) {
          throw new SQLException("The function pair is no longer in the matches database.");
        }
        int id = result.getInt(1);
        if (result.next()) {
          throw new SQLException("The function pair is not unique.");
        }
        return id;
      }
    }
  }

  private long getNextBasicBlockMatchId() throws SQLException {
    try (PreparedStatement statement =
            connection.prepareStatement(
                "SELECT COALESCE(MAX(id) + 1, 1) AS maxid FROM basicblock");
        ResultSet result = statement.executeQuery()) {
      result.next();
      return result.getLong(1);
    }
  }

  private static void addBinExportMetaData(File matchesDatabaseFile, DiffMetadata metaData)
      throws IOException {
    if (matchesDatabaseFile == null) {
      return;
    }

    File priBinExport =
        DiffDirectories.getBinExportFile(matchesDatabaseFile, metaData, ESide.PRIMARY);
    if (priBinExport.canRead()) {
      var reader = new BinExport2Reader(priBinExport, ESide.PRIMARY);
      metaData.setArchitectureName(reader.getArchitectureName(), ESide.PRIMARY);
      metaData.setMaxMnemonicLen(reader.getMaxMnemonicLen(), ESide.PRIMARY);
    }

    File secBinExport =
        DiffDirectories.getBinExportFile(matchesDatabaseFile, metaData, ESide.SECONDARY);
    if (secBinExport.canRead()) {
      var reader = new BinExport2Reader(priBinExport, ESide.SECONDARY);
      metaData.setArchitectureName(reader.getArchitectureName(), ESide.SECONDARY);
      metaData.setMaxMnemonicLen(reader.getMaxMnemonicLen(), ESide.SECONDARY);
    }
  }

  private void setFunctionMatchCounts(int functionId, FunctionMatchData functionMatch)
      throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement(
            "UPDATE function SET basicblocks = ?, edges = ?, instructions = ? WHERE id = ?")) {
      statement.setInt(1, functionMatch.getSizeOfMatchedBasicBlocks());
      statement.setInt(2, functionMatch.getSizeOfMatchedJumps());
      statement.setInt(3, functionMatch.getSizeOfMatchedInstructions());
      statement.setInt(4, functionId);
      if (statement.executeUpdate() != 1) {
        throw new SQLException("Could not update the function pair counts.");
      }
    }
  }

  /** Snapshot through SQLite, including any committed data still in the write-ahead log. */
  public void snapshot(File destination) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement("VACUUM INTO ?")) {
      statement.setString(1, destination.getAbsolutePath());
      statement.execute();
    }
  }

  public void changeExportFilename(String fileName, ESide side) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement("UPDATE FILE SET filename = ? WHERE id = ?")) {
      statement.setString(1, fileName);
      statement.setInt(2, side == ESide.PRIMARY ? 1 : 2);

      statement.executeUpdate();
    }
  }

  public void changeFileTable(Diff diff) throws SQLException {
    if (!diff.isLoaded()) {
      throw new IllegalStateException("Function diff has to be loaded before saving.");
    }
    if (!diff.isFunctionDiff()) {
      throw new IllegalArgumentException("Must be a function diff.");
    }

    alterFileTable();

    RawFunction priFunction = diff.getCallGraph(ESide.PRIMARY).getNodes().get(0);
    RawFunction secFunction = diff.getCallGraph(ESide.SECONDARY).getNodes().get(0);

    try (PreparedStatement statement =
        connection.prepareStatement(
            "UPDATE file SET functionname = ?, functiontype = ? WHERE id = ?")) {

      statement.setString(1, priFunction.getName());
      statement.setInt(2, priFunction.getFunctionType().ordinal());
      statement.setInt(3, 1);
      statement.addBatch();

      statement.setString(1, secFunction.getName());
      statement.setInt(2, secFunction.getFunctionType().ordinal());
      statement.setInt(3, 2);
      statement.addBatch();

      statement.executeBatch();
    }
  }

  public void deleteBasicBlockMatch(
      FunctionMatchData functionMatch, BasicBlockMatchData basicBlockMatch) throws SQLException {
    int functionMatchId = -1;
    int basicBlockMatchId = -1;

    try (PreparedStatement statement =
        connection.prepareStatement(
            "SELECT function.id, basicblock.id FROM function "
                + "INNER JOIN basicblock ON basicblock.address1 = ? and basicblock.address2 = ? "
                + "INNER JOIN instruction ON basicblock.id = instruction.basicblockid "
                + "WHERE function.address1 = ? and function.address2 = ? "
                + "GROUP BY basicblock.functionid;")) {
      statement.setLong(1, basicBlockMatch.getAddress(ESide.PRIMARY));
      statement.setLong(2, basicBlockMatch.getAddress(ESide.SECONDARY));
      statement.setLong(3, functionMatch.getAddress(ESide.PRIMARY));
      statement.setLong(4, functionMatch.getAddress(ESide.SECONDARY));

      ResultSet result = statement.executeQuery();

      if (result.next()) {
        functionMatchId = result.getInt(1);
        basicBlockMatchId = result.getInt(2);
      }
    } catch (SQLException e) {
      throw new SQLException("Couldn't delete non existing basicblock match from database.", e);
    }

    try (PreparedStatement statement =
        connection.prepareStatement("DELETE FROM basicblock WHERE id = ? AND functionid = ? ")) {
      statement.setInt(1, basicBlockMatchId);
      statement.setInt(2, functionMatchId);
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new SQLException("Failed to delete basic block match from database: " + e.getMessage());
    }

    try (PreparedStatement statement =
        connection.prepareStatement("DELETE FROM instruction WHERE basicblockid = ?")) {
      statement.setInt(1, basicBlockMatchId);
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new SQLException(
          "Failed to delete instruction matches of removed basic block match "
              + "from database: "
              + e.getMessage());
    }
  }

  public String[] getIDBNames() throws SQLException {
    String[] idbNames = new String[2];

    try (Statement statement = connection.createStatement()) {
      ResultSet result = statement.executeQuery("SELECT filename FROM file ORDER BY id");

      int index = 0;
      while (result.next()) {
        idbNames[index++] = result.getString("filename");
      }

      return idbNames;
    } catch (SQLException e) {
      throw new SQLException("Couldn't read IDB names: " + e.getMessage());
    }
  }

  public void loadBasicBlockMatches(FunctionMatchData functionMatch) throws IOException {
    if (functionMatch == null) {
      return;
    }

    try (PreparedStatement statement =
        connection.prepareStatement(
            "SELECT "
                + "basicblock.address1 AS priBasicBlockAddr, "
                + "basicblock.address2 AS secBasicBlockAddr, basicblock.algorithm, "
                + "instruction.address1 AS priInstructionAddr, "
                + "instruction.address2 AS secInstructionAddr FROM function "
                + "INNER JOIN basicblock ON basicblock.functionid = function.id "
                + "INNER JOIN basicblockalgorithm ON basicblockalgorithm.id = basicblock.algorithm "
                // A matched block can have no matched instructions.
                + "LEFT JOIN instruction ON basicblock.id = instruction.basicblockid "
                + "WHERE function.address1 = ? AND function.address2 = ? "
                + "ORDER BY priBasicBlockAddr, priInstructionAddr;")) {

      statement.setLong(1, functionMatch.getAddress(ESide.PRIMARY));
      statement.setLong(2, functionMatch.getAddress(ESide.SECONDARY));

      var basicBlockMatches = new ArrayList<BasicBlockMatchData>();
      try (ResultSet result = statement.executeQuery()) {
        boolean hasRow = result.next();
        while (hasRow) {
          long primary = result.getLong(1);
          long secondary = result.getLong(2);
          int algorithm = result.getInt(3);
          var instructions = new ArrayList<InstructionMatchData>();
          do {
            if (result.getObject(4) != null && result.getObject(5) != null) {
              instructions.add(new InstructionMatchData(result.getLong(4), result.getLong(5)));
            }
            hasRow = result.next();
          } while (hasRow && result.getLong(1) == primary);
          basicBlockMatches.add(
              new BasicBlockMatchData(primary, secondary, algorithm, new Matches<>(instructions)));
        }
      }
      functionMatch.loadBasicBlockMatches(basicBlockMatches);
    } catch (SQLException e) {
      throw new IOException(
          "Couldn't read basic block and instruction matches.\n" + e.getMessage(), e);
    }
  }

  public String loadDiffDescription() throws SQLException {
    try (PreparedStatement statement =
            connection.prepareStatement("SELECT description FROM metadata");
        ResultSet result = statement.executeQuery()) {
      return result.next() ? result.getString("description") : "";
    }
  }

  public DiffMetadata loadDiffMetadata(File matchesDatabaseFile) throws SQLException {
    try {
      String version;
      String description;
      String dateCreated;
      double similarity;
      double confidence;
      try (Statement statement = connection.createStatement();
          ResultSet result =
              statement.executeQuery(
                  "SELECT version, description, created, similarity, confidence FROM metadata")) {
        result.next();
        version = result.getString("version");
        description = result.getString("description");
        dateCreated = result.getString("created");
        similarity = result.getDouble("similarity");
        confidence = result.getDouble("confidence");
      }

      try (Statement statement = connection.createStatement();
          ResultSet result =
              statement.executeQuery(
                  "SELECT filename, exefilename, hash, functions, libfunctions, calls,"
                      + " basicblocks, libbasicblocks, edges, libedges, instructions,"
                      + " libinstructions FROM file")) {
        // Primary
        result.next();
        String priFilename = result.getString("filename");
        String priExeFilename = result.getString("exefilename");
        String priHash = result.getString("hash");

        int priFunctions = result.getInt("functions") + result.getInt("libfunctions");
        int priCalls = result.getInt("calls");
        int priBasicBlocks = result.getInt("basicblocks") + result.getInt("libbasicblocks");
        int priJumps = result.getInt("edges") + result.getInt("libedges");
        int priInstructions = result.getInt("instructions") + result.getInt("libinstructions");

        // Secondary
        result.next();
        String secFilename = result.getString("filename");
        String secExeFilename = result.getString("exefilename");
        String secHash = result.getString("hash");

        int secFunctions = result.getInt("functions") + result.getInt("libfunctions");
        int secCalls = result.getInt("calls");
        int secBasicBlocks = result.getInt("basicblocks") + result.getInt("libbasicblocks");
        int secJumps = result.getInt("edges") + result.getInt("libedges");
        int secInstructions = result.getInt("instructions") + result.getInt("libinstructions");

        int[] functionSimilarityIntervalCounts = countFunctionSimilarityIntervals();
        int matchedFunctions = countMatchedFunctions();

        // Return new meta-data object
        var metaData =
            new DiffMetadata(
                version,
                description,
                DiffMetadata.dbDateStringToCalendar(dateCreated),
                similarity,
                confidence,
                priFilename,
                secFilename,
                priExeFilename,
                secExeFilename,
                priHash,
                secHash,
                functionSimilarityIntervalCounts,
                matchedFunctions,
                priFunctions,
                secFunctions,
                priCalls,
                secCalls,
                priBasicBlocks,
                secBasicBlocks,
                priJumps,
                secJumps,
                priInstructions,
                secInstructions);
        addBinExportMetaData(matchesDatabaseFile, metaData);
        return metaData;
      }
    } catch (IOException | SQLException e) {
      throw new SQLException(
          "Couldn't load diff. Reading meta data from matches database failed: " + e.getMessage(),
          e);
    }
  }

  public IAddressPair loadFunctionDiffAddressPair() throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement("SELECT function.address1, function.address2 FROM function")) {
      ResultSet result = statement.executeQuery();

      if (result.next()) {
        long priAddr = result.getLong(1);
        long secAddr = result.getLong(2);

        if (!result.next()) {
          return new AddressPair(priAddr, secAddr);
        }
      }
      throw new SQLException("Illegal BinDiff database state: Function matches must be unique.");
    }
  }

  public FunctionDiffMetadata loadFunctionDiffMetadata(boolean fromDisassembler)
      throws SQLException {
    DiffMetadata metadata = loadDiffMetadata(null);
    if (fromDisassembler) {
      return new FunctionDiffMetadata(metadata, null, null, null, null, null, null);
    }

    IAddressPair addressPair = loadFunctionDiffAddressPair();
    IAddress priFunctionAddr = addressPair.getIAddress(ESide.PRIMARY);
    IAddress secFunctionAddr = addressPair.getIAddress(ESide.SECONDARY);

    try (PreparedStatement statement =
        connection.prepareStatement("SELECT functionname, functiontype FROM file ORDER BY id")) {
      String priFunctionName = null;
      String secFunctionName = null;
      EFunctionType priFunctionType = null;
      EFunctionType secFunctionType = null;

      ResultSet result = statement.executeQuery();

      if (result.next()) {
        priFunctionName = result.getString("functionname");
        priFunctionType = EFunctionType.getType(result.getInt("functiontype"));
      }

      if (result.next()) {
        secFunctionName = result.getString("functionname");
        secFunctionType = EFunctionType.getType(result.getInt("functiontype"));
      }

      if (priFunctionName == null || secFunctionName == null) {
        throw new SQLException(
            "Failed to load function diff meta data: "
                + "Primary and secondary function must not be null.");
      }
      if (priFunctionType == null || secFunctionType == null) {
        throw new SQLException(
            "Failed to load function diff meta data: "
                + "Primary and secondary function type must not be null.");
      }

      return new FunctionDiffMetadata(
          metadata,
          priFunctionAddr,
          secFunctionAddr,
          priFunctionName,
          secFunctionName,
          priFunctionType,
          secFunctionType);
    }
  }

  public MatchData loadFunctionMatches(Diff diff) throws SQLException {
    DiffMetadata metaData = diff.getMetadata();

    int matchedBasicBlocks = 0;
    int matchedJumps = 0;
    int matchedInstructions = 0;

    try (Statement statement = connection.createStatement()) {
      ResultSet result =
          statement.executeQuery(
              "SELECT function.id, "
                  + "function.address1, function.address2, function.similarity, "
                  + "function.confidence, function.flags, function.algorithm, "
                  + "function.basicblocks, function.edges, function.instructions "
                  + "FROM function");

      var functionMatches = new ArrayList<FunctionMatchData>();

      while (result.next()) {
        matchedBasicBlocks += result.getInt("basicblocks");
        matchedJumps += result.getInt("edges");
        matchedInstructions += result.getInt("instructions");

        FunctionMatchData functionMatch =
            new FunctionMatchData(
                result.getInt("id"),
                result.getLong("address1"),
                result.getLong("address2"),
                result.getDouble("similarity"),
                result.getDouble("confidence"),
                result.getInt("flags"),
                result.getInt("algorithm"),
                result.getInt("basicblocks"),
                result.getInt("edges"),
                result.getInt("instructions"));

        functionMatches.add(functionMatch);
      }

      metaData.setSizeOfMatchedBasicBlocks(matchedBasicBlocks);
      metaData.setSizeOfMatchedJumps(matchedJumps);
      metaData.setSizeOfMatchedInstructions(matchedInstructions);

      return new MatchData(functionMatches, metaData);
    } catch (SQLException e) {
      throw new SQLException(
          "Couldn't load diff. Reading function matches from database failed: " + e.getMessage());
    }
  }

  public Map<AddressPair, AddressPair> loadMatchedCallAddresses(Diff diff) throws SQLException {
    // Deduplicate, as multiple call edges can originate from the same instruction.
    var callAddrSet = new LinkedHashSet<Long>();
    for (RawCall call : diff.getCallGraph(ESide.PRIMARY).getEdges()) {
      callAddrSet.add(call.getSourceInstructionAddr().toLong());
    }
    List<Long> callAddrs = new ArrayList<>(callAddrSet);

    var addrsMap = new HashMap<AddressPair, AddressPair>();
    try {
      for (int start = 0; start < callAddrs.size(); start += MAX_QUERY_PARAMETERS) {
        List<Long> chunk =
            callAddrs.subList(start, Math.min(start + MAX_QUERY_PARAMETERS, callAddrs.size()));
        // Only the placeholders are generated, all values are bound as parameters.
        String query =
            "SELECT function.address1, "
                + "instruction.address1, function.address2, instruction.address2 "
                + "FROM function INNER JOIN basicblock ON function.id = basicblock.functionid "
                + "INNER JOIN instruction ON basicblock.id = instruction.basicblockid "
                + "WHERE instruction.address1 IN ("
                + String.join(",", Collections.nCopies(chunk.size(), "?"))
                + ")";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
          for (int i = 0; i < chunk.size(); i++) {
            statement.setLong(i + 1, chunk.get(i));
          }
          try (ResultSet result = statement.executeQuery()) {
            while (result.next()) {
              long priFunctionAddr = result.getLong(1);
              long priInstructionAddr = result.getLong(2);
              long secFunctionAddr = result.getLong(3);
              long secInstructionAddr = result.getLong(4);

              addrsMap.put(
                  new AddressPair(priFunctionAddr, priInstructionAddr),
                  new AddressPair(secFunctionAddr, secInstructionAddr));
            }
          }
        }
      }
    } catch (SQLException e) {
      throw new SQLException("Couldn't read calls matches from database: " + e.getMessage());
    }
    return Collections.unmodifiableMap(addrsMap);
  }

  public void saveDiffDescription(String description) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement("UPDATE metadata SET description = ?")) {
      statement.setString(1, description);
      statement.executeUpdate();
    }
  }

  public void setFunctionDiffCounts(RawFunction priFunction, RawFunction secFunction)
      throws SQLException {
    try (PreparedStatement statement =
            connection.prepareStatement(
                "SELECT basicblocks, libbasicblocks, edges, libedges, instructions,"
                    + " libinstructions FROM file ORDER BY id ");
        ResultSet result = statement.executeQuery()) {

      if (result.next()) {
        priFunction.setSizeOfBasicBlocks(
            result.getInt("basicblocks") + result.getInt("libbasicblocks"));
        priFunction.setSizeOfJumps(result.getInt("edges") + result.getInt("libedges"));
        priFunction.setSizeOfInstructions(
            result.getInt("instructions") + result.getInt("libinstructions"));
      }
      if (result.next()) {
        secFunction.setSizeOfBasicBlocks(
            result.getInt("basicblocks") + result.getInt("libbasicblocks"));
        secFunction.setSizeOfJumps(result.getInt("edges") + result.getInt("libedges"));
        secFunction.setSizeOfInstructions(
            result.getInt("instructions") + result.getInt("libinstructions"));

        return;
      }
      throw new SQLException(
          "Invalid matches database state. File table must consist of exactly two records.");
    }
  }

  /** Load from the snapshot, rejecting a copy that disagrees with the open view. */
  public void loadVerifiedBlockMatches(FunctionMatchData snapshot, FunctionMatchData open)
      throws IOException {
    loadBasicBlockMatches(snapshot);
    if (snapshot.getSizeOfMatchedBasicBlocks() != open.getSizeOfMatchedBasicBlocks()
        || snapshot.getSizeOfMatchedJumps() != open.getSizeOfMatchedJumps()
        || snapshot.getSizeOfMatchedInstructions() != open.getSizeOfMatchedInstructions()
        || !sameBlockMatches(open, snapshot, UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID)) {
      throw new IOException("Block matches changed on disk. Reopen the view before saving.");
    }
  }

  private static boolean sameBlockMatches(
      FunctionMatchData expected, FunctionMatchData other, int manualAlgorithm) {
    if (!expected.isLoaded()
        || !other.isLoaded()
        || expected.getBasicBlockMatches().size() != other.getBasicBlockMatches().size()) {
      return false;
    }
    for (var block : expected.getBasicBlockMatches()) {
      var peer = other.getBasicBlockMatch(block.getIAddress(ESide.PRIMARY), ESide.PRIMARY);
      if (peer == null
          || block.getAddress(ESide.SECONDARY) != peer.getAddress(ESide.SECONDARY)
          || (block.getAlgorithmId() == UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID
                  ? manualAlgorithm
                  : block.getAlgorithmId())
              != peer.getAlgorithmId()
          || block.getSizeOfMatchedInstructions() != peer.getSizeOfMatchedInstructions()) {
        return false;
      }
      for (var instruction : block.getInstructionMatches()) {
        if (!instruction
            .getIAddress(ESide.SECONDARY)
            .equals(peer.getSecondaryInstructionAddr(instruction.getIAddress(ESide.PRIMARY)))) {
          return false;
        }
      }
    }
    return true;
  }

  private void checkStoredMatch(int id, DiffMetadata metadata, FunctionMatchData expected)
      throws SQLException {
    // Check on the same connection and transaction as the replacement. Addresses alone
    // cannot distinguish another export or edits made since this tab loaded.
    try (var statement =
        connection.prepareStatement(
            "SELECT basicblocks, edges, instructions, (SELECT hash FROM file WHERE id=1),"
                + " (SELECT hash FROM file WHERE id=2) FROM function WHERE id=?")) {
      statement.setInt(1, id);
      try (var row = statement.executeQuery()) {
        if (!row.next()
            || row.getInt(1) != expected.getSizeOfMatchedBasicBlocks()
            || row.getInt(2) != expected.getSizeOfMatchedJumps()
            || row.getInt(3) != expected.getSizeOfMatchedInstructions()
            || !Objects.equals(row.getString(4), metadata.getImageHash(ESide.PRIMARY))
            || !Objects.equals(row.getString(5), metadata.getImageHash(ESide.SECONDARY))) {
          throw new SQLException(
              "The function or its files changed. Reopen the view before saving.");
        }
      }
    }
    var stored = expected.withBasicBlockMatches(List.of());
    try {
      loadBasicBlockMatches(stored);
    } catch (IOException failure) {
      throw new SQLException("Could not verify the original matches.", failure);
    }
    if (!sameBlockMatches(expected, stored, UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID)) {
      throw new SQLException("Block matches changed on disk. Reopen the view before saving.");
    }
  }

  public FunctionMatchData saveEditedMatch(
      DiffMetadata metadata, FunctionMatchData original, FunctionMatchData edited)
      throws SQLException {
    if (!original.isLoaded()) {
      throw new SQLException("The original matches have not been loaded.");
    }
    return updateFunctionMatch(
        original.getAddress(ESide.PRIMARY),
        original.getAddress(ESide.SECONDARY),
        edited,
        original,
        Objects.requireNonNull(metadata));
  }

  public void updateFunctionMatch(
      long priFunctionAddr, long secFunctionAddr, FunctionMatchData functionMatch)
      throws SQLException {
    updateFunctionMatch(priFunctionAddr, secFunctionAddr, functionMatch, null, null);
  }

  private FunctionMatchData updateFunctionMatch(
      long priFunctionAddr,
      long secFunctionAddr,
      FunctionMatchData functionMatch,
      FunctionMatchData original,
      DiffMetadata metadata)
      throws SQLException {
    if (!functionMatch.isLoaded()
        || functionMatch.getAddress(ESide.PRIMARY) != priFunctionAddr
        || functionMatch.getAddress(ESide.SECONDARY) != secFunctionAddr
        || functionMatch.getSizeOfMatchedBasicBlocks()
            != functionMatch.getBasicBlockMatches().size()
        || functionMatch.getSizeOfMatchedInstructions()
            != functionMatch.getBasicBlockMatches().stream()
                .mapToLong(BasicBlockMatchData::getSizeOfMatchedInstructions)
                .sum()) {
      throw new SQLException("Expected a loaded block match set for the selected function pair.");
    }
    if (!connection.getAutoCommit()) {
      throw new SQLException("A matches transaction is already in progress.");
    }
    var saved = functionMatch;
    connection.setAutoCommit(false);
    try {
      int functionId = getFunctionMatchId(functionMatch);
      if (original != null) {
        checkStoredMatch(functionId, metadata, original);
      }
      var evaluated = evaluatedPairs(functionId);
      deleteBasicBlockMatches(functionId);
      int manualAlgorithm = addBasicBlockMatches(functionId, functionMatch, evaluated);
      setFunctionMatchCounts(functionId, functionMatch);
      if (original != null) {
        // The persistent algorithm ID replaces the temporary manual-match marker.
        saved = functionMatch.withBasicBlockMatches(List.of());
        try {
          loadBasicBlockMatches(saved);
        } catch (IOException failure) {
          throw new SQLException("Could not reload the saved matches.", failure);
        }
        if (!sameBlockMatches(functionMatch, saved, manualAlgorithm)) {
          throw new SQLException("Stored block matches differ from the requested edits.");
        }
        saved.setSizeOfMatchedBasicblocks(functionMatch.getSizeOfMatchedBasicBlocks());
        saved.setSizeOfMatchedInstructions(functionMatch.getSizeOfMatchedInstructions());
        saved.setSizeOfMatchedJumps(functionMatch.getSizeOfMatchedJumps());
      }
      connection.commit();
    } catch (SQLException | RuntimeException | Error failure) {
      try {
        connection.rollback();
        // Re-enabling auto-commit before a successful rollback could commit a partial save.
        connection.setAutoCommit(true);
      } catch (SQLException cleanup) {
        failure.addSuppressed(cleanup);
      }
      throw failure;
    }
    connection.setAutoCommit(true);
    return saved;
  }
}
