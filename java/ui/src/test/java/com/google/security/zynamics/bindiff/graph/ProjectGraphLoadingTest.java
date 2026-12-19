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

import static com.google.security.zynamics.bindiff.enums.EGraph.PRIMARY_GRAPH;
import static com.google.security.zynamics.bindiff.enums.ESide.PRIMARY;
import static com.google.security.zynamics.bindiff.enums.ESide.SECONDARY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.BinExport.BinExport2;
import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanelManager;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.ViewTabPanelInitializer;
import com.google.security.zynamics.bindiff.io.matches.DiffRequestMessage;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.diff.CallGraphViewLoader;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.diff.DiffLoader;
import com.google.security.zynamics.bindiff.project.diff.FlowGraphViewLoader;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Triple;
import com.google.security.zynamics.zylib.gui.ProgressDialogs.CEndlessHelperThread;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.DriverManager;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** Loads an ordinary diff from disk into offscreen Swing tabs. */
public final class ProjectGraphLoadingTest {
  @Rule public final TemporaryFolder temporary = new TemporaryFolder();

  private static void writeExport(File file, int first, String prefix) throws IOException {
    var export = BinExport2.newBuilder();
    var calls = export.getCallGraphBuilder();
    export.addMnemonicBuilder().setName("nop");
    for (int function = 0; function < 2; ++function) {
      int address = first + 20 * function;
      calls.addVertexBuilder().setAddress(address).setDemangledName(prefix + function);
      for (int block = 0; block < 2; ++block) {
        int index = 2 * function + block;
        export.addInstructionBuilder().setAddress(address + block).setMnemonicIndex(0);
        export.addBasicBlockBuilder().addInstructionIndexBuilder().setBeginIndex(index);
      }
      export
          .addFlowGraphBuilder()
          .setEntryBasicBlockIndex(2 * function)
          .addBasicBlockIndex(2 * function)
          .addBasicBlockIndex(2 * function + 1)
          .addEdgeBuilder()
          .setSourceBasicBlockIndex(2 * function)
          .setTargetBasicBlockIndex(2 * function + 1)
          .setType(BinExport2.FlowGraph.Edge.Type.UNCONDITIONAL);
    }
    calls.addEdgeBuilder().setSourceVertexIndex(0).setTargetVertexIndex(1);
    Files.write(file.toPath(), export.build().toByteArray());
  }

  private Diff createDiff() throws Exception {
    var db = temporary.newFile("ordinary.BinDiff");
    var primary = temporary.newFile("A.BinExport");
    var secondary = temporary.newFile("B.BinExport");
    writeExport(primary, 1, "alpha");
    writeExport(secondary, 11, "beta");
    try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
        var sql = connection.createStatement()) {
      sql.execute("CREATE TABLE metadata (version,description,created,similarity,confidence)");
      sql.execute("INSERT INTO metadata VALUES ('7','test','2026-01-01 00:00:00',1,1)");
      sql.execute(
          "CREATE TABLE file (id INTEGER PRIMARY KEY,filename,exefilename,hash,functions,"
              + "libfunctions,calls,basicblocks,libbasicblocks,edges,libedges,instructions,libinstructions)");
      sql.execute(
          "INSERT INTO file VALUES (1,'A','A','source-A',2,0,1,4,0,2,0,4,0),"
              + "(2,'B','B','source-B',2,0,1,4,0,2,0,4,0)");
      sql.execute(
          "CREATE TABLE function (address1,address2,similarity,id,confidence,flags,algorithm,"
              + "basicblocks,edges,instructions)");
      sql.execute("INSERT INTO function VALUES (1,11,1,1,1,0,1,2,1,2)");
      sql.execute("CREATE TABLE basicblockalgorithm (id INTEGER PRIMARY KEY,name TEXT)");
      sql.execute("INSERT INTO basicblockalgorithm VALUES (1,'existing')");
      sql.execute(
          "CREATE TABLE basicblock (id INTEGER PRIMARY"
              + " KEY,functionid,address1,address2,algorithm,evaluate)");
      sql.execute("INSERT INTO basicblock VALUES (1,1,1,11,1,0),(2,1,2,12,1,0)");
      sql.execute("CREATE TABLE instruction (basicblockid,address1,address2)");
      sql.execute("INSERT INTO instruction VALUES (1,1,11),(2,2,12)");
    }
    try (var matches = new MatchesDatabase(db)) {
      return new Diff(matches.loadDiffMetadata(null), db, primary, secondary, false);
    }
  }

  private static void load(CEndlessHelperThread loader) throws Exception {
    loader.start();
    loader.join(15000);
    assertFalse("loader did not finish", loader.isAlive());
    if (loader.getException() != null) {
      throw new AssertionError("graph loading failed", loader.getException());
    }
  }

  private static void loadFlow(
      TabPanelManager tabs, Workspace workspace, Diff diff, IAddress primary, IAddress secondary)
      throws Exception {
    var addresses = new LinkedHashSet<Triple<Diff, IAddress, IAddress>>();
    addresses.add(Triple.make(diff, primary, secondary));
    load(new FlowGraphViewLoader(tabs, workspace.getWorkspaceFile(), addresses));
  }

  @Test
  public void instructionCommentDoesNotReplaceTheFirstOperandExpression() throws Exception {
    var diff = createDiff();
    var file = diff.getExportFile(PRIMARY).toPath();
    var export = BinExport2.parseFrom(Files.readAllBytes(file)).toBuilder();
    export.addExpressionBuilder().setType(BinExport2.Expression.Type.IMMEDIATE_INT).setImmediate(7);
    export.addOperandBuilder().addExpressionIndex(0);
    export.addStringTable("line note").addStringTable("namedValue");
    export.addCommentBuilder().setInstructionIndex(0).setStringTableIndex(0);
    export
        .addCommentBuilder()
        .setInstructionIndex(0)
        .setInstructionOperandIndex(0)
        .setOperandExpressionIndex(0)
        .setStringTableIndex(1);
    export.getInstructionBuilder(0).addOperandIndex(0).addCommentIndex(0).addCommentIndex(1);
    Files.write(file, export.build().toByteArray());

    try {
      new DiffLoader(new LinkedHashSet<>(List.of(diff))).execute();
      var address = new CAddress(1);
      var flow = DiffLoader.loadRawFlowGraph(null, diff, address, PRIMARY);
      var instruction = flow.getBasicBlock(address).getInstruction(address);
      assertEquals("line note", instruction.getComments().get(0).getText());
      var operands = new String(instruction.getOperands(), StandardCharsets.UTF_8);
      assertTrue(operands.endsWith("namedValue"));
      assertFalse(operands.contains("line note"));
    } finally {
      diff.closeDiff();
    }
  }

  @Test
  public void workspaceCallGraphWithoutAddressFitsAllPanesOnFirstResize() throws Exception {
    var workspace = new Workspace();
    workspace.newWorkspace(temporary.newFile("startup.BinDiffWorkspace"));
    var diff = createDiff();
    workspace.addDiff(diff);
    new DiffLoader(new LinkedHashSet<>(List.of(diff))).execute();
    var tabs = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, tab -> {}));
    var roles = List.of(PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH, EGraph.COMBINED_GRAPH);
    try {
      load(new CallGraphViewLoader(diff, tabs));
      var tab =
          ViewTabPanelInitializer.onEdt(() -> (SwingGraphTab) tabs.getTabPanel(null, null, diff));
      ViewTabPanelInitializer.onEdt(
          () -> {
            for (var role : roles) {
              var canvas = tab.getController().view(role).canvas;
              canvas.setSize(role == PRIMARY_GRAPH ? 350 : 480, 300);
              canvas.doLayout();
            }
          });
      ViewTabPanelInitializer.onEdt(
          () -> {
            for (var role : roles) {
              var pane = tab.getController().view(role);
              assertTrue(pane.canvas.getGraph().getNodes().size() > 0);
              assertTrue(
                  "initial bounds for " + role,
                  pane.canvas.getViewport().contains(pane.graphBounds(), .001));
            }
          });
    } finally {
      ViewTabPanelInitializer.onEdt(
          () -> {
            for (var tab : tabs.getViewTabPanels()) {
              tab.closeView(false);
            }
          });
      diff.closeDiff();
      workspace.closeWorkspace();
    }
  }

  @Test
  public void ordinaryDiffLoadsAndReopensGraphTabs() throws Exception {
    var workspace = new Workspace();
    workspace.newWorkspace(temporary.newFile("test.BinDiffWorkspace"));
    var diff = createDiff();
    workspace.addDiff(diff);
    new DiffLoader(new LinkedHashSet<>(List.of(diff))).execute();
    assertFalse(diff.isFunctionDiff());
    assertTrue(diff.isLoaded());
    var tabs = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, tab -> {}));
    var primary = new CAddress(1);
    var secondary = new CAddress(11);
    try {
      var request = new DiffRequestMessage(diff);
      request.setFunctionAddress(1, PRIMARY);
      load(new CallGraphViewLoader(request, tabs));
      var call = ViewTabPanelInitializer.onEdt(() -> tabs.getTabPanel(null, null, diff));
      assertNotNull(call);
      ViewTabPanelInitializer.onEdt(
          () -> {
            assertTrue(call.getView().isCallGraphView());
            assertSame(diff.getViewManager().getCallGraphViewData(diff), call.getView());
            assertSame(call, tabs.getTabbedPane().getSelectedComponent());
            var pane = ((SwingGraphTab) call).getController().view(PRIMARY_GRAPH);
            var function = diff.getFunction(primary, PRIMARY);
            pane.canvas.getSelection().add(pane.node(function));
            assertTrue(function.isSelected());
          });

      loadFlow(tabs, workspace, diff, primary, secondary);
      var flow = ViewTabPanelInitializer.onEdt(() -> tabs.getTabPanel(primary, secondary, diff));
      assertNotNull(flow);
      ViewTabPanelInitializer.onEdt(
          () -> {
            assertSame(flow, tabs.getTabbedPane().getSelectedComponent());
            assertEquals(List.of(call, flow), tabs.getViewTabPanels());
            var data = (FlowGraphViewData) flow.getView();
            assertFalse(flow.isFunctionDiffTab());
            assertSame(data, diff.getViewManager().getFlowGraphViewData(primary, secondary));
            assertEquals("alpha0", data.getFunctionName(PRIMARY));
            assertEquals("beta0", data.getFunctionName(SECONDARY));
            assertEquals(2, data.getRawGraph(PRIMARY).getNodes().size());
            assertEquals(1, data.getRawGraph(SECONDARY).getEdges().size());
            var block = data.getRawGraph(PRIMARY).getBasicBlock(primary);
            assertEquals("nop", block.getInstruction(primary).getMnemonic());
            var pane = ((SwingGraphTab) flow).getController().view(PRIMARY_GRAPH);
            pane.canvas.getSelection().add(pane.node(block));
            assertTrue(block.isSelected());
            // The workspace's existing-view path selects the existing tab, not a new loader.
            tabs.selectTabPanel(null, null, diff);
            tabs.selectTabPanel(primary, secondary, diff);
            assertSame(flow, tabs.getTabbedPane().getSelectedComponent());
            assertEquals(2, tabs.getViewTabPanels().size());
            assertTrue(flow.requestClose());
            assertFalse(flow.requestClose());
            assertFalse(diff.getViewManager().containsView(primary, secondary));
            assertSame(call, tabs.getTabPanel(null, null, diff));
          });

      loadFlow(tabs, workspace, diff, primary, secondary);
      ViewTabPanelInitializer.onEdt(
          () -> {
            var reopened = tabs.getTabPanel(primary, secondary, diff);
            assertNotNull(reopened);
            assertTrue(reopened != flow);
            assertSame(reopened, tabs.getTabbedPane().getSelectedComponent());
            assertTrue(reopened.requestClose());
          });

      // Each export has a second function without a match.
      for (var side : ESide.values()) {
        var left = side == PRIMARY ? new CAddress(21) : null;
        var right = side == SECONDARY ? new CAddress(31) : null;
        loadFlow(tabs, workspace, diff, left, right);
        ViewTabPanelInitializer.onEdt(
            () -> {
              var tab = tabs.getTabPanel(left, right, diff);
              assertNotNull(tab);
              var data = (FlowGraphViewData) tab.getView();
              assertNull(data.getRawGraph(side == PRIMARY ? SECONDARY : PRIMARY));
              assertEquals(2, data.getRawGraph(side).getNodes().size());
              assertEquals(1, data.getRawGraph(side).getEdges().size());
              assertTrue(tab.requestClose());
              assertFalse(diff.getViewManager().containsView(left, right));
            });
      }
      ViewTabPanelInitializer.onEdt(
          () -> {
            assertTrue(call.requestClose());
            assertTrue(tabs.getViewTabPanels().isEmpty());
            assertFalse(diff.getViewManager().containsView(null, null));
          });
    } finally {
      ViewTabPanelInitializer.onEdt(
          () -> {
            for (var tab : tabs.getViewTabPanels()) {
              tab.closeView(false);
            }
          });
      diff.closeDiff();
      workspace.closeWorkspace();
    }
  }
}
