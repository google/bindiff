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

import static com.google.security.zynamics.bindiff.enums.EGraph.COMBINED_GRAPH;
import static com.google.security.zynamics.bindiff.enums.EGraph.PRIMARY_GRAPH;
import static com.google.security.zynamics.bindiff.enums.EGraph.SECONDARY_GRAPH;
import static com.google.security.zynamics.bindiff.enums.EGraph.SUPER_GRAPH;
import static com.google.security.zynamics.bindiff.enums.ESide.PRIMARY;
import static com.google.security.zynamics.bindiff.enums.ESide.SECONDARY;
import static org.junit.Assert.assertThrows;

import com.google.security.zynamics.BinExport.BinExport2;
import com.google.security.zynamics.bindiff.config.Config;
import com.google.security.zynamics.bindiff.database.CommentsDatabase;
import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.database.WorkspaceDatabase;
import com.google.security.zynamics.bindiff.enums.EDiffViewMode;
import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.EGraphLayout;
import com.google.security.zynamics.bindiff.enums.EGraphSynchronization;
import com.google.security.zynamics.bindiff.enums.EInstructionHighlighting;
import com.google.security.zynamics.bindiff.enums.EJumpType;
import com.google.security.zynamics.bindiff.enums.ELayoutOrientation;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.EMatchType;
import com.google.security.zynamics.bindiff.enums.EMouseAction;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.enums.ESortByCriterion;
import com.google.security.zynamics.bindiff.enums.ESortOrder;
import com.google.security.zynamics.bindiff.enums.EViewType;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.graph.backgroundrendering.GraphTitlePainter;
import com.google.security.zynamics.bindiff.graph.backgroundrendering.GraphTitlePainterTest;
import com.google.security.zynamics.bindiff.graph.edges.SingleViewEdge;
import com.google.security.zynamics.bindiff.graph.listeners.SingleViewFocusListener;
import com.google.security.zynamics.bindiff.graph.nodes.SingleViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SuperViewNode;
import com.google.security.zynamics.bindiff.graph.searchers.SearchResult;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.gui.dialogs.ExportViewDialogTest;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.text.TextCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabcomponents.AddressRangeFieldPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabcomponents.FilterComboboxPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabcomponents.SortingComboboxPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.tabpanels.SortingTabPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.GraphSettingsDialogTest;
import com.google.security.zynamics.bindiff.gui.dialogs.printing.GraphPrintTest;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanelManager;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewTab;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.ViewTabPanelInitializer;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.CircularGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.DeselectLeafsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.DeselectPeripheryAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.DeselectRootsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.FitGraphContentAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.HierarchicalGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.InverseSelectionAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.OrthogonalGraphLayoutAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectAncestorsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectChildrenAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectNeighboursAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectParentsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SelectSuccessorsAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SwitchToCombinedViewModeAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.SwitchToNormalViewModeAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.ZoomToSelectedAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphPanelLayout;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphViewToolbar;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.SuperGraphPanel;
import com.google.security.zynamics.bindiff.io.CommentsWriter;
import com.google.security.zynamics.bindiff.io.matches.DiffRequestMessage;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.WorkspaceListener;
import com.google.security.zynamics.bindiff.project.WorkspaceLoader;
import com.google.security.zynamics.bindiff.project.builders.RawCombinedCallGraphBuilder;
import com.google.security.zynamics.bindiff.project.builders.RawCombinedFlowGraphBuilder;
import com.google.security.zynamics.bindiff.project.diff.CallGraphViewLoader;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.diff.DiffListener;
import com.google.security.zynamics.bindiff.project.diff.DiffLoader;
import com.google.security.zynamics.bindiff.project.diff.FunctionDiffSaveAs;
import com.google.security.zynamics.bindiff.project.diff.FunctionDiffViewLoader;
import com.google.security.zynamics.bindiff.project.diff.ViewOwnershipTest;
import com.google.security.zynamics.bindiff.project.helpers.MatchesGetter;
import com.google.security.zynamics.bindiff.project.matches.BasicBlockMatchData;
import com.google.security.zynamics.bindiff.project.matches.DiffMetadata;
import com.google.security.zynamics.bindiff.project.matches.FunctionDiffMetadata;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.matches.InstructionMatchData;
import com.google.security.zynamics.bindiff.project.matches.MatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCall;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCallGraph;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedCall;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedCallGraph;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedFunction;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawInstruction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawInstructionComment;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.bindiff.project.userview.CallGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.bindiff.resources.Fonts;
import com.google.security.zynamics.bindiff.types.Matches;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Pair;
import com.google.security.zynamics.zylib.gui.zygraph.realizers.ECommentPlacement;
import com.google.security.zynamics.zylib.gui.zygraph.realizers.ZyLineContent;
import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.ImageFormat;
import com.yworks.yfiles.geometry.PointD;
import com.yworks.yfiles.geometry.RectD;
import com.yworks.yfiles.geometry.SizeD;
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.graph.ILabel;
import com.yworks.yfiles.graph.IModelItem;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.graph.styles.PolylineEdgeStyle;
import com.yworks.yfiles.graph.styles.ShapeNodeStyle;
import com.yworks.yfiles.layout.circular.CircularLayout;
import com.yworks.yfiles.layout.hierarchical.HierarchicalLayout;
import com.yworks.yfiles.layout.orthogonal.OrthogonalLayout;
import com.yworks.yfiles.view.DashStyle;
import com.yworks.yfiles.view.ModifierKeys;
import com.yworks.yfiles.view.MouseWheelBehaviors;
import com.yworks.yfiles.view.PointerButtons;
import com.yworks.yfiles.view.PointerEventArgs;
import com.yworks.yfiles.view.PointerEventType;
import com.yworks.yfiles.view.PointerType;
import com.yworks.yfiles.view.input.ClickEventArgs;
import com.yworks.yfiles.view.input.Command;
import com.yworks.yfiles.view.input.PopupMenuInputMode;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.awt.image.MultiResolutionImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.LineBorder;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TemporaryFolder;

/** Exercises the Swing projection with the actual graph builders and in-memory fixture data. */
public final class SwingGraphViewsTest {

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  private static DiffMetadata metadata() {
    return new DiffMetadata(
        "7",
        "test",
        new GregorianCalendar(2026, 0, 1),
        1,
        1,
        "A",
        "B",
        "A",
        "B",
        "source-A",
        "source-B",
        new int[11],
        2,
        1,
        1,
        2,
        2,
        3,
        3,
        2,
        2,
        2,
        2);
  }

  private static FunctionMatchData match(int id) {
    return new FunctionMatchData(id, id, id, 1, 1, 0, 0, 0, 0, 0);
  }

  private static void resources() throws Exception {
    check(Config.DEFAULTS.getVersion() == 7, "packaged configuration");
    var text = ResourceUtils.getResourceAsString("config/bindiff.json");
    check(
        text.equals(
            ResourceUtils.getResourceAsString(
                "/com/google/security/zynamics/bindiff/config/bindiff.json")),
        "absolute resource path");
    for (String name : List.of("primary", "secondary", "combined")) {
      var image = ResourceUtils.getImage("data/graphview/" + name + ".png");
      check(image instanceof MultiResolutionImage && image.getWidth(null) > 0, "badge " + name);
      var variants = ((MultiResolutionImage) image).getResolutionVariants();
      check(
          variants.size() == 2 && variants.get(1).getWidth(null) > variants.get(0).getWidth(null),
          "high resolution badge " + name);
    }
    DiffMetadata metadata = metadata();
    check(metadata.getMaxMnemonicLen() == 12, "default label padding");
    metadata.setMaxMnemonicLen(17, SECONDARY);
    check(metadata.getMaxMnemonicLen() == 17, "nondefault padding");
  }

  private static RawBasicBlock block(int index, ESide side) {
    return new RawBasicBlock(
        new CAddress(1), "Panel", new CAddress(index), new TreeMap<>(), side, EMatchState.MATCHED);
  }

  private static BasicBlockMatchData pair(int index) {
    return new BasicBlockMatchData(
        index, index, 0, new Matches<>(List.of(new InstructionMatchData(index, index))));
  }

  private static void checkCounts() {
    var function = match(1);
    function.loadBasicBlockMatches(List.of());
    var matches = new MatchData(List.of(function), metadata());
    var left = block(2, PRIMARY);
    var right = block(2, SECONDARY);
    var data = pair(2);
    var node = new RawCombinedBasicBlock(left, right, data, new CAddress(1), new CAddress(1));
    var self =
        new RawCombinedJump<>(
            node,
            node,
            new RawJump(left, left, EJumpType.UNCONDITIONAL),
            new RawJump(right, right, EJumpType.UNCONDITIONAL));
    function.addBasicblockMatch(matches, data, node);
    check(
        self.getSource() == node
            && matches.getSizeOfMatchedJumps() == 1
            && function.getSizeOfMatchedJumps() == 1,
        "self loop counted once");
    check(
        matches.getSizeOfMatchedBasicBlocks() == 1 && matches.getSizeOfMatchedInstructions() == 1,
        "add counts");
    function.removeBasicblockMatch(matches, node);
    function.removeBasicblockMatch(matches, node);
    check(
        matches.getSizeOfMatchedBasicBlocks() == 0
            && matches.getSizeOfMatchedInstructions() == 0
            && matches.getSizeOfMatchedJumps() == 0
            && function.getSizeOfMatchedJumps() == 0,
        "remove and repeated remove counts");
  }

  private static RawFlowGraph flow(ESide side) {
    return flow(side, EJumpType.UNCONDITIONAL);
  }

  private static RawFlowGraph flow(ESide side, EJumpType type) {
    var a = block(1, side);
    var b = block(2, side);
    return new RawFlowGraph(
        new CAddress(1),
        "Fixture",
        EFunctionType.NORMAL,
        List.of(a, b),
        List.of(new RawJump(a, b, type)),
        side);
  }

  private static void arrange(Container parent) {
    parent.doLayout();
    for (var child : parent.getComponents()) {
      if (child instanceof Container) {
        arrange((Container) child);
      }
    }
  }

  private static void checkCanvasFocus() {
    var settings = SwingSettingsTest.settings();
    var canvas = new JPanel();
    var unrelated = new AtomicInteger();
    canvas.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseReleased(MouseEvent e) {
            unrelated.incrementAndGet();
          }
        });
    var focus = new SingleViewFocusListener(canvas, SECONDARY, settings);
    Runnable release =
        () ->
            canvas.dispatchEvent(
                new MouseEvent(
                    canvas, MouseEvent.MOUSE_RELEASED, 1L, 0, 1, 1, 1, false, MouseEvent.BUTTON1));
    release.run();
    check(settings.getFocus() == SECONDARY && unrelated.get() == 1, "canvas focus release");
    focus.close();
    focus.close();
    settings.setFocusSide(PRIMARY);
    release.run();
    check(
        settings.getFocus() == PRIMARY
            && unrelated.get() == 2
            && canvas.getMouseListeners().length == 1,
        "closed focus listener");
  }

  private static void paintTab(JTabbedPane tabs) {
    var frame = new BufferedImage(tabs.getWidth(), tabs.getHeight(), BufferedImage.TYPE_INT_RGB);
    var graphics = frame.createGraphics();
    try {
      tabs.paint(graphics);
    } finally {
      graphics.dispose();
    }
  }

  private static void click(JToolBar toolbar, int index, Class<?> action) {
    var button = (JButton) toolbar.getComponentAtIndex(index);
    check(action.isInstance(button.getAction()) && button.isEnabled(), action.getSimpleName());
    check(
        button.getIcon().getIconWidth() > 0
            && button.getRolloverIcon().getIconWidth() > 0
            && button.getPressedIcon().getIconWidth() > 0,
        button.getToolTipText());
    button.doClick(0);
  }

  private static Diff diff(RawCallGraph primary, RawCallGraph secondary) {
    var diff =
        new Diff(
            metadata(),
            new File("test.BinDiff"),
            new File("A.BinExport"),
            new File("B.BinExport"),
            false);
    diff.setCallGraph(primary, PRIMARY);
    diff.setCallGraph(secondary, SECONDARY);
    return diff;
  }

  private static Diff flowOwner() {
    var a = function(1, PRIMARY);
    var b = function(1, SECONDARY);
    var pair = match(1);
    a.setMatch(b, pair);
    b.setMatch(a, pair);
    return diff(
        new RawCallGraph(List.of(a), List.of(), PRIMARY),
        new RawCallGraph(List.of(b), List.of(), SECONDARY));
  }

  private static GraphViewTab tabFor(ViewData data, SwingGraphViews views) {
    return new GraphViewTab(data) {
      @Override
      public GraphViewCommands getController() {
        return views;
      }

      @Override
      public JMenuBar getMenuBar() {
        return null;
      }
    };
  }

  private static void checkTab() throws Exception {
    for (int missing = 0; missing < 3; missing++) {
      var match = match(1);
      match.loadBasicBlockMatches(
          List.of(
              new BasicBlockMatchData(1, 1, 0, new Matches<InstructionMatchData>(List.of())),
              new BasicBlockMatchData(2, 2, 0, new Matches<InstructionMatchData>(List.of()))));
      var left = missing == 1 ? null : flow(PRIMARY, EJumpType.JUMP_TRUE);
      var right = missing == 2 ? null : flow(SECONDARY, EJumpType.JUMP_FALSE);
      var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, left, right);
      var settings = SwingSettingsTest.settings();
      var data = new FlowGraphViewData(flowOwner(), model);
      check(
          data.getRawGraph(PRIMARY) == left && data.getRawGraph(SECONDARY) == right,
          "flow view must share raw graph owners");
      var views = SwingGraphViews.forFlows(data, match);
      try (views) {
        views.bind(settings);
        settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
        var deck = tabFor(data, views);
        var manager = data.getDiff().getViewManager();

        var primaryAddress = left == null ? null : left.getAddress();
        var secondaryAddress = right == null ? null : right.getAddress();
        check(
            deck.getDiff() == data.getDiff()
                && deck.getView() == data
                && deck.getTitle()
                    .equals(left == null ? "Longer B1" : right == null ? "A1" : "A1 vs Longer B1"),
            "flow title and project ownership");
        check(
            deck.getIcon() != null && deck.getIcon().getIconWidth() > 0,
            "flow tab icon " + missing);
        check(
            GraphTitlePainter.buildTitle(data, PRIMARY_GRAPH).isEmpty() == (left == null)
                && GraphTitlePainter.buildTitle(data, SECONDARY_GRAPH).isEmpty() == (right == null)
                && GraphTitlePainter.buildTitle(data, COMBINED_GRAPH).contains("vs")
                    == (missing == 0),
            "flow background labels");
        var foreign = tabFor(new FlowGraphViewData(flowOwner(), model), views);
        try {
          views.mount(foreign, role -> new JTree(), role -> new JList<>());
          throw new AssertionError("accepted different project with the same graph addresses");
        } catch (IllegalStateException expected) {
          check(foreign.getNormalViewPanel() == null, "no foreign mount");
        }
        var failure = new IllegalArgumentException("sidebar");
        try {
          views.mount(
              deck,
              role -> {
                if (role == COMBINED_GRAPH) {
                  throw failure;
                }
                return new JTree();
              },
              role -> new JList<>());
          throw new AssertionError("ignored sidebar failure");
        } catch (IllegalArgumentException expected) {
          check(
              expected == failure && views.view(PRIMARY_GRAPH).canvas.getParent() == null,
              "failed mount owns no canvas");
        }
        if (left == null) {
          settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
        }
        views.mount(deck, role -> new JTree(), role -> new JList<>());
        var modes = GraphViewToolbar.viewModes(settings);
        var layouts = GraphViewToolbar.layouts(views);
        var fit = GraphViewToolbar.fit(views);
        check(settings.getFocus() == (left == null ? SECONDARY : PRIMARY), "initial side focus");
        var normal = deck.getNormalViewPanel();
        var combined = deck.getCombinedViewPanel();
        if (left == null) {
          check(combined.isVisible() && !normal.isVisible(), "restored combined mode");
          click(modes, 0, SwitchToNormalViewModeAction.class);
        }
        check(normal.isVisible() && !combined.isVisible(), "initial view mode");
        var split = (JSplitPane) normal.getComponent(0);
        var primary = (GraphPanelLayout) split.getLeftComponent();
        var secondary = (GraphPanelLayout) split.getRightComponent();
        var tabs = new JTabbedPane();
        tabs.addTab("Workspace", new JPanel());
        deck.setSize(1, 600);
        arrange(deck);
        var log = new ArrayList<String>();
        settings.getLayoutSettings().setAutomaticLayouting(true);
        tabs.setSize(1120, 600);
        settings.setGraphSyncMode(
            left == null ? EGraphSynchronization.ASYNC : EGraphSynchronization.SYNC);
        ViewTabPanelInitializer.open(
            deck,
            log::add,
            tab -> {
              log.add("add");
              tabs.addTab(tab.getTitle(), tab);
              arrange(tabs);
            },
            tabs::remove,
            () -> {
              log.add("select");
              tabs.setSelectedComponent(deck);
            });
        check(
            log.equals(List.of("Configuring view...", "Laying out graphs...", "add", "select"))
                && tabs.getSelectedComponent() == deck,
            "flow graph loader ordering");
        check(
            manager.containsView(primaryAddress, secondaryAddress)
                && !manager.containsView(null, null)
                && !manager.containsView(new CAddress(2), secondaryAddress),
            "lookup by both addresses");
        for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
          var view = views.view(role);
          if (view.canvas.getGraph().getNodes().size() > 0) {
            check(
                view.canvas.isDoubleBuffered()
                    && view.canvas.getViewport().contains(view.graphBounds(), 0.001),
                "initial fit of " + role + ", missing " + missing);
          }
        }
        for (int width : new int[] {1120, 940}) {
          tabs.setSize(width, 600);
          arrange(tabs);
          paintTab(tabs);
          if (width == 1120) {
            int available = split.getWidth() - split.getDividerSize();
            int expected = left == null ? 0 : right == null ? available : available / 2;
            check(
                Math.abs(primary.getWidth() - expected) <= 1,
                "first usable divider position: " + primary.getWidth() + " vs " + expected);
          }
          check(
              (primary.getWidth() == 0) == (left == null),
              "primary at " + width + ": " + primary.getWidth());
          check(
              (secondary.getWidth() == 0) == (right == null),
              "secondary at " + width + ": " + secondary.getWidth());
          var size = deck.combinedCanvasSize();
          check(
              size.width == views.view(COMBINED_GRAPH).canvas.getWidth()
                  && size.width > 0
                  && size.height == views.view(COMBINED_GRAPH).canvas.getHeight(),
              "combined canvas sizing");
        }
        settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
        var shown = left != null ? views.view(PRIMARY_GRAPH) : views.view(SECONDARY_GRAPH);
        var raw = (left == null ? right : left).getNodes().get(0);
        check(
            shown.node(raw).getLabels().getItem(0).getText().contains("Panel"), "production label");
        check(
            raw.getColor()
                .equals(
                    missing == 0
                        ? Colors.MATCHED_BASE
                        : missing == 1 ? Colors.SECONDARY_BASE : Colors.PRIMARY_BASE),
            "model color");
        var jump = model.getEdges().get(0);
        var color =
            missing == 0
                ? Colors.MIXED_BASE_COLOR
                : left == null ? Colors.JUMP_CONDITIONAL_FALSE : Colors.JUMP_CONDITIONAL_TRUE;
        check(
            color.equals(jump.getColor())
                && (left == null || color.equals(left.getEdges().get(0).getColor()))
                && (right == null || color.equals(right.getEdges().get(0).getColor())),
            "matched and one-sided jump colors");
        var style = (PolylineEdgeStyle) views.view(COMBINED_GRAPH).edge(jump).getStyle();
        check(color.equals(style.getPen().getPaint()), "visible jump color");
        var combinedPattern =
            missing == 0
                ? DashStyle.getSolid()
                : missing == 1 ? DashStyle.getDot() : DashStyle.getDash();
        checkEdgePen(views.view(COMBINED_GRAPH).edge(jump), combinedPattern, color);
        var singlePattern = missing == 0 ? DashStyle.getSolid() : DashStyle.getDash();
        if (left != null) {
          checkEdgePen(views.view(PRIMARY_GRAPH).edge(jump.getPrimaryEdge()), singlePattern, color);
        }
        if (right != null) {
          var rawJump = jump.getSecondaryEdge();
          var item = views.view(SECONDARY_GRAPH).edge(rawJump);
          checkEdgePen(item, singlePattern, color);
          rawJump.setVisible(false);
          rawJump.setColor(Color.PINK);
          rawJump.setVisible(true);
          checkEdgePen(item, singlePattern, Color.PINK);
          rawJump.setColor(color);
        }
        jump.setColor(Color.PINK);
        checkEdgePen(views.view(COMBINED_GRAPH).edge(jump), combinedPattern, Color.PINK);
        jump.setColor(color);
        settings.setFocusSide(SECONDARY);
        check(
            secondary.getMainSplitter().getBorder() instanceof LineBorder
                && primary.getMainSplitter().getBorder() instanceof CompoundBorder,
            "focused pane");
        settings.setFocusSide(PRIMARY);
        check(primary.getMainSplitter().getBorder() instanceof LineBorder, "changed focus");
        // A restored preference may refer to the absent side of a one-sided flow.
        settings.setFocusSide(right == null ? SECONDARY : PRIMARY);
        var other = views.view(left == null ? PRIMARY_GRAPH : SECONDARY_GRAPH);
        var otherCamera = other.canvas.getViewport();
        shown.canvas.setZoom(10);
        click(layouts, 0, HierarchicalGraphLayoutAction.class);
        click(fit, 0, FitGraphContentAction.class);
        check(
            shown.canvas.getViewport().contains(shown.graphBounds(), 0.001)
                && other.canvas.getViewport().equals(otherCamera),
            "layout and fit respect available side " + missing);
        shown.canvas.setZoom(1.125);
        shown.canvas.getSelection().add(shown.node(raw));
        click(fit, 1, ZoomToSelectedAction.class);
        check(
            sameCenter(shown.canvas.getCenter(), shown.node(raw).getLayout().getCenter())
                && other.canvas.getViewport().equals(otherCamera),
            "toolbar zoom respects active or only available pane " + missing);
        // Apply pending border and scrollbar size changes before comparing the two tab layouts.
        arrange(tabs);
        paintTab(tabs);
        var before = shown.canvas.getViewport();
        var divider = split.getDividerLocation();
        click(modes, 1, SwitchToCombinedViewModeAction.class);
        tabs.setSelectedIndex(0);
        tabs.setSelectedComponent(deck);
        arrange(tabs);
        paintTab(tabs);
        check(combined.isVisible() && !normal.isVisible(), "combined action");
        click(layouts, 1, OrthogonalGraphLayoutAction.class);
        check(
            settings.getLayoutSettings().getDefaultGraphLayout() == EGraphLayout.ORTHOGONAL,
            "orthogonal action");
        click(layouts, 2, CircularGraphLayoutAction.class);
        click(fit, 0, FitGraphContentAction.class);
        var both = views.view(COMBINED_GRAPH);
        check(
            settings.getLayoutSettings().getDefaultGraphLayout() == EGraphLayout.CIRCULAR
                && both.canvas.getViewport().contains(both.graphBounds(), 0.001),
            "combined layout and fit");
        click(modes, 0, SwitchToNormalViewModeAction.class);
        arrange(tabs);
        paintTab(tabs);
        check(!combined.isVisible() && normal.isVisible(), "normal action");
        check(
            split.getDividerLocation() == divider,
            "divider " + divider + " vs " + split.getDividerLocation());
        check(shown.canvas.getSelection().contains(shown.node(raw)), "selection on tab return");
        check(
            before.equals(shown.canvas.getViewport()),
            "viewport " + before + " vs " + shown.canvas.getViewport());
        try {
          views.mount(deck, role -> new JTree(), role -> new JList<>());
          throw new AssertionError("duplicate tab mounting");
        } catch (IllegalStateException expected) {
          check(normal.isVisible(), "duplicate mount did not damage the tab");
        }
        tabs.remove(deck);
        if (missing == 0) {
          ViewOwnershipTest.checkSaveAs(deck, data);
          check(
              !manager.containsView(primaryAddress, secondaryAddress),
              "Save As removed original registration");
        }
        var owner = deck.getDiff().getViewManager();
        deck.dispose();
        check(!owner.containsView(primaryAddress, secondaryAddress), "closed graph unregistered");
        deck.dispose();
        check(
            shown.overview.getGraphComponent() == null && shown.canvas.getInputMode() == null,
            "tab disposed its views");
        settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
        check(normal.isVisible(), "disposed mode listener");
      }
    }
  }

  private static void checkEdgePen(IEdge item, DashStyle pattern, Color color) {
    var pen = ((PolylineEdgeStyle) item.getStyle()).getPen();
    check(
        pen.getThickness() == 2
            && pattern.equals(pen.getDashStyle())
            && color.equals(pen.getPaint()),
        "edge width, match pattern and color");
  }

  @Test
  public void dottedSecondaryJumpPaintsBetweenEndpoints() throws Exception {
    runOnEdt(
        () -> {
          var model =
              RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, flow(SECONDARY));
          try (var views = new SwingGraphViews(model, node -> "B")) {
            var pane = views.view(COMBINED_GRAPH);
            var edge = model.getEdges().get(0);
            edge.getSource().setX(20);
            edge.getTarget().setX(270);
            edge.getSource().setY(50);
            edge.getTarget().setY(50);
            edge.setColor(Color.BLUE);
            pane.canvas.setSize(400, 200);
            arrange(pane.canvas);
            pane.canvas.setZoom(1);
            pane.canvas.setViewPoint(PointD.ORIGIN);
            var image = render(pane, true);
            // Sample only the shaft: neither the arrowhead nor a node can satisfy this check.
            int ink = 0;
            for (int x = 110; x < 230; x++) {
              for (int y = 50; y < 100; y++) {
                int rgb = image.getRGB(x, y);
                if ((rgb & 255) - ((rgb >>> 16) & 255) > 60) {
                  ink++;
                  break;
                }
              }
            }
            check(ink > 10 && ink < 110, "expected dots and gaps, painted columns: " + ink);
          }
        });
  }

  @Test
  public void parallelJumpsKeepIndependentPatterns() throws Exception {
    runOnEdt(
        () -> {
          var a = block(1, PRIMARY);
          var b = block(2, PRIMARY);
          var x = block(1, SECONDARY);
          var y = block(2, SECONDARY);
          var address = new CAddress(1);
          var from = new RawCombinedBasicBlock(a, x, pair(1), address, address);
          var to = new RawCombinedBasicBlock(b, y, pair(2), address, address);
          var left = new RawJump(a, b, EJumpType.JUMP_TRUE);
          var right = new RawJump(x, y, EJumpType.JUMP_TRUE);
          var extraLeft = new RawJump(a, b, EJumpType.JUMP_FALSE);
          var extraRight = new RawJump(x, y, EJumpType.JUMP_FALSE);
          var loop = new RawJump(a, a, EJumpType.UNCONDITIONAL);
          var primary =
              new RawFlowGraph(
                  address,
                  "A",
                  EFunctionType.NORMAL,
                  List.of(a, b),
                  List.of(left, extraLeft, loop),
                  PRIMARY);
          var secondary =
              new RawFlowGraph(
                  address,
                  "B",
                  EFunctionType.NORMAL,
                  List.of(x, y),
                  List.of(right, extraRight),
                  SECONDARY);
          var both = new RawCombinedJump<>(from, to, left, right);
          var one = new RawCombinedJump<>(from, to, extraLeft, null);
          var other = new RawCombinedJump<>(from, to, null, extraRight);
          var recursive = new RawCombinedJump<>(from, from, loop, null);
          var model =
              new RawCombinedFlowGraph<>(
                  List.of(from, to), List.of(one, both, other, recursive), primary, secondary);
          try (var views = new SwingGraphViews(model, node -> "Block")) {
            var combined = views.view(COMBINED_GRAPH);
            var firstHandle = combined.edge(one);
            var sibling = combined.edge(both);
            var visible = combined.canvas.getGraph();
            one.addBend(87, 31);
            for (int cycle = 0; cycle < 3; cycle++) {
              one.setVisible(false);
              check(
                  !visible.contains(firstHandle) && visible.contains(sibling),
                  "filter only the requested parallel edge");
              one.getBends().get(0).setX(90 + cycle);
              one.setVisible(true);
              check(
                  visible.contains(firstHandle)
                      && combined.edge(one) == firstHandle
                      && combined.edge(both) == sibling
                      && visible.getEdges().size() == 4
                      && route(firstHandle).get(1).getX() == 90 + cycle,
                  "restore correct edge and bend");
            }
            from.setVisible(false);
            check(visible.getEdges().size() == 0, "filter incident and recursive jumps together");
            from.setVisible(true);
            check(visible.getEdges().size() == 4, "restore incident and recursive jumps together");
            combined.hover(combined.node(from));
            other.setColor(Color.PINK);
            for (var edge : model.getEdges()) {
              check(edgeWidth(combined.edge(edge)) == 5, "emphasize self-loop and parallel edges");
            }
            combined.hover(null);
            checkEdgePen(combined.edge(recursive), DashStyle.getDash(), recursive.getColor());
            checkEdgePen(combined.edge(one), DashStyle.getDash(), one.getColor());
            checkEdgePen(combined.edge(other), DashStyle.getDot(), Color.PINK);
            checkEdgePen(combined.edge(both), DashStyle.getSolid(), both.getColor());
            checkEdgePen(
                views.view(PRIMARY_GRAPH).edge(extraLeft),
                DashStyle.getDash(),
                extraLeft.getColor());
            checkEdgePen(
                views.view(SECONDARY_GRAPH).edge(extraRight),
                DashStyle.getDash(),
                extraRight.getColor());
            checkEdgePen(
                views.view(SECONDARY_GRAPH).edge(right), DashStyle.getSolid(), right.getColor());
          }
        });
  }

  private static void checkFlows() throws Exception {
    var f = match(1);
    f.loadBasicBlockMatches(List.of(pair(1), pair(2)));
    for (int mode = 0; mode < 3; mode++) {
      var left = mode == 2 ? null : flow(PRIMARY);
      var right = mode == 1 ? null : flow(SECONDARY);
      var joined = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
      try (var views = new SwingGraphViews(joined, n -> "Box " + n.getAddress().toLong())) {
        var a = views.view(PRIMARY_GRAPH);
        var b = views.view(SECONDARY_GRAPH);
        check(a.canvas.getGraph().getNodes().size() == (left == null ? 0 : 2), "left owner");
        check(b.canvas.getGraph().getNodes().size() == (right == null ? 0 : 2), "right owner");
        check(views.view(COMBINED_GRAPH).canvas.getGraph().getEdges().size() == 1, "joined edge");
        check(views.view(SUPER_GRAPH).canvas.getGraph().getEdges().size() == 1, "layout edge");
        views.setSynchronized(true);
        views.layout(COMBINED_GRAPH, new OrthogonalLayout());
        var both = views.view(COMBINED_GRAPH);
        both.canvas.getSelection().add(both.node(joined.getNodes().get(0)));
        views.selectionChanged(COMBINED_GRAPH);
        check(a.canvas.getSelection().size() == (left == null ? 0 : 2), "left node and edge");
        check(b.canvas.getSelection().size() == (right == null ? 0 : 2), "right node and edge");
        if (mode != 0) {
          var empty = left == null ? a : b;
          var shown = left == null ? b : a;
          double before = empty.canvas.getZoom();
          shown.canvas.setZoom(1.75);
          check(empty.canvas.getZoom() == before, "one-sided view must not change missing peer");
        } else {
          checkPanels(views);
          checkExports(views, left);
        }
      }
    }
  }

  private static void click(SwingGraphView view, IModelItem item, ModifierKeys modifiers) {
    var mode = (SwingGraphInputMode) view.canvas.getInputMode();
    var owner = item instanceof ILabel ? ((ILabel) item).getOwner() : item;
    var point = ((INode) owner).getLayout().getCenter();
    var button = PointerButtons.MOUSE_LEFT;
    var mouse =
        new MouseEvent(
            view.canvas,
            MouseEvent.MOUSE_CLICKED,
            1L,
            modifiers.equals(ModifierKeys.SHIFT) ? InputEvent.SHIFT_DOWN_MASK : 0,
            (int) point.getX(),
            (int) point.getY(),
            1,
            false,
            MouseEvent.BUTTON1);
    var pointer =
        new PointerEventArgs(
            view.canvas,
            PointerEventType.CLICK,
            point,
            button,
            ModifierKeys.NONE,
            PointerButtons.NONE,
            modifiers,
            1,
            PointerType.MOUSE,
            true,
            1,
            new SizeD(1, 1),
            0,
            mouse,
            0,
            0,
            false);
    var event =
        new ClickEventArgs(mode, view.canvas.getInputModeContext(), point, button, 1, pointer);
    mode.click(item, event);
  }

  private static void checkPathSelection() {
    var a = block(1, PRIMARY);
    var b = block(2, PRIMARY);
    var c = block(3, PRIMARY);
    var d = block(4, PRIMARY);
    b.setX(100);
    c.setX(200);
    d.setY(100);
    var ab = new RawJump(a, b, EJumpType.UNCONDITIONAL);
    var bc = new RawJump(b, c, EJumpType.UNCONDITIONAL);
    var parallel = new RawJump(b, c, EJumpType.JUMP_TRUE);
    var branch = new RawJump(d, b, EJumpType.UNCONDITIONAL);
    try (var view =
        SwingGraphView.side(
            PRIMARY, List.of(a, b, c, d), List.of(ab, bc, parallel, branch), n -> "Box")) {
      view.canvas.setSize(400, 300);
      view.canvas.doLayout();
      click(view, view.node(a), ModifierKeys.NONE);
      check(a.isSelected() && !b.isSelected(), "ordinary click");
      b.setVisible(false);
      click(view, view.node(c), ModifierKeys.SHIFT);
      check(a.isSelected() && !b.isSelected() && !c.isSelected(), "hidden node breaks path");
      b.setVisible(true);
      bc.setVisible(false);
      parallel.setVisible(false);
      click(view, view.node(c), ModifierKeys.SHIFT);
      check(!b.isSelected() && !c.isSelected(), "hidden edges break path");
      parallel.setVisible(true);
      click(view, view.node(c).getLabels().getItem(0), ModifierKeys.SHIFT);
      check(
          a.isSelected() && b.isSelected() && c.isSelected() && !d.isSelected(),
          "select path through visible sibling only");
      bc.setVisible(true);
      click(view, view.node(c), ModifierKeys.NONE);
      check(!a.isSelected() && !b.isSelected() && c.isSelected(), "ordinary click replaces paths");
      click(view, view.node(a), ModifierKeys.SHIFT);
      check(a.isSelected() && b.isSelected() && c.isSelected() && !d.isSelected(), "reverse path");
      click(view, view.node(a), ModifierKeys.NONE);
      click(view, view.node(d), ModifierKeys.SHIFT);
      check(a.isSelected() && !b.isSelected() && !d.isSelected(), "no undirected shortcut");
      d.setSelected(true);
      click(view, view.node(c), ModifierKeys.SHIFT);
      check(
          a.isSelected() && b.isSelected() && c.isSelected() && d.isSelected(), "multiple starts");
    }
  }

  private static void checkSelectionActions() throws Exception {
    var f = match(1);
    f.loadBasicBlockMatches(List.of(pair(1), pair(2), pair(3)));
    var a = block(1, PRIMARY);
    var b = block(2, PRIMARY);
    var c = block(3, PRIMARY);
    var x = block(1, SECONDARY);
    var y = block(2, SECONDARY);
    var z = block(3, SECONDARY);
    var left =
        new RawFlowGraph(
            new CAddress(1),
            "A",
            EFunctionType.NORMAL,
            List.of(a, b, c),
            List.of(
                new RawJump(a, b, EJumpType.UNCONDITIONAL),
                new RawJump(a, b, EJumpType.JUMP_TRUE),
                new RawJump(b, c, EJumpType.UNCONDITIONAL)),
            PRIMARY);
    var right =
        new RawFlowGraph(
            new CAddress(1),
            "B",
            EFunctionType.NORMAL,
            List.of(x, y, z),
            List.of(
                new RawJump(x, y, EJumpType.UNCONDITIONAL),
                new RawJump(y, z, EJumpType.UNCONDITIONAL),
                new RawJump(y, z, EJumpType.JUMP_FALSE)),
            SECONDARY);
    var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
    var combinedEdges = model.getEdges();
    check(
        combinedEdges.size() == 4
            && combinedEdges.get(0).getPrimaryEdge() == left.getEdges().get(0)
            && combinedEdges.get(0).getSecondaryEdge() == right.getEdges().get(0)
            && combinedEdges.get(1).getPrimaryEdge() == left.getEdges().get(1)
            && combinedEdges.get(1).getSecondaryEdge() == null,
        "extra primary jump retained");
    check(
        combinedEdges.get(2).getPrimaryEdge() == left.getEdges().get(2)
            && combinedEdges.get(2).getSecondaryEdge() == right.getEdges().get(1)
            && combinedEdges.get(3).getPrimaryEdge() == null
            && combinedEdges.get(3).getSecondaryEdge() == right.getEdges().get(2),
        "extra secondary jump retained");
    var settings = SwingSettingsTest.settings();
    settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
    try (var views = new SwingGraphViews(model, n -> "Block")) {
      views.bind(settings);
      new SelectAncestorsAction(views).actionPerformed(null);
      check(!a.isSelected() && !b.isSelected() && !c.isSelected(), "empty selection stays empty");
      b.setSelected(true);
      new SelectParentsAction(views).actionPerformed(null);
      check(
          a.isSelected() && b.isSelected() && !c.isSelected() && !x.isSelected(),
          "single-hop parents");
      new SelectChildrenAction(views).actionPerformed(null);
      check(c.isSelected(), "single-hop children");
      new DeselectPeripheryAction(views).actionPerformed(null);
      check(
          !a.isSelected() && b.isSelected() && !c.isSelected(),
          "periphery computed before changes");
      new SelectNeighboursAction(views).actionPerformed(null);
      check(a.isSelected() && b.isSelected() && c.isSelected(), "neighbors in both directions");
      new DeselectRootsAction(views).actionPerformed(null);
      check(!a.isSelected() && b.isSelected() && c.isSelected(), "selected roots only");
      new DeselectLeafsAction(views).actionPerformed(null);
      check(!a.isSelected() && b.isSelected() && !c.isSelected(), "selected leaves only");
      settings.setFocusSide(SECONDARY);
      x.setSelected(true);
      new SelectSuccessorsAction(views).actionPerformed(null);
      check(
          x.isSelected() && y.isSelected() && z.isSelected() && !a.isSelected(),
          "secondary descendants");
      y.setVisible(false);
      settings.getProximitySettings().setProximityBrowsing(true);
      check(y.isVisible(), "activating proximity reveals all selected roots");
      settings.getProximitySettings().setProximityBrowsingFrozen(true);
      y.setVisible(false);
      new InverseSelectionAction(views).actionPerformed(null);
      check(
          !x.isSelected() && y.isSelected() && !y.isVisible() && !z.isSelected(),
          "frozen hidden selection");
      settings.getProximitySettings().setProximityBrowsingFrozen(false);
      y.setVisible(true);
      y.setSelected(false);
      z.setSelected(true);
      new SelectAncestorsAction(views).actionPerformed(null);
      check(x.isSelected() && y.isSelected() && z.isSelected(), "secondary ancestors");
      settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
      new InverseSelectionAction(views).actionPerformed(null);
      check(
          model.getNodes().stream().allMatch(n -> n.isSelected()) && !a.isSelected(),
          "combined commands stay independent");
      settings.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
      settings.setGraphSyncMode(EGraphSynchronization.SYNC);
      new DeselectPeripheryAction(views).actionPerformed(null);
      check(
          !a.isSelected()
              && b.isSelected()
              && !c.isSelected()
              && !x.isSelected()
              && y.isSelected()
              && !z.isSelected(),
          "synchronized commands use combined selection");
      new SelectSuccessorsAction(views).actionPerformed(null);
      check(
          c.isSelected() && z.isSelected() && !a.isSelected() && !x.isSelected(),
          "consecutive commands see the previous selection");
    }
  }

  @Test
  public void bendMarkersFollowVisibilityAndLiveSettings() throws Exception {
    runOnEdt(
        () -> {
          var match = match(1);
          match.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var model =
              RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
                  match, flow(PRIMARY), flow(SECONDARY));
          var settings = SwingSettingsTest.settings();
          settings.setDrawBends(true);
          settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            views.bind(settings);
            var pair = model.getEdges().get(0);
            for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
              var view = views.view(role);
              var edge =
                  role == COMBINED_GRAPH
                      ? pair
                      : role == PRIMARY_GRAPH ? pair.getPrimaryEdge() : pair.getSecondaryEdge();
              edge.getSource().setX(30);
              edge.getTarget().setX(240);
              edge.setColor(Color.BLUE);
              edge.addBend(150, 100);
              view.canvas.setSize(560, 360);
              arrange(view.canvas);
              view.canvas.setZoom(2);
              view.canvas.setViewPoint(new PointD(10, 5));
              var item = view.edge(edge);
              var location = item.getBends().getItem(0).getLocation().toPointD();
              var point = view.canvas.worldToViewCoordinates(location);
              int x = (int) Math.round(point.getX());
              int y = (int) Math.round(point.getY());
              var bounds = view.graphBounds();
              check(
                  Double.isFinite(bounds.getWidth()) && Double.isFinite(bounds.getHeight()),
                  "finite content with bends");
              var plain = render(view, true);
              mouseMove(view, location);
              check(view.hoveredItem() == item, "bend hover resolves to its own edge");
              mouseMove(view, new PointD(45, 130));
              check(
                  isColor(plain.getRGB(x, y), Color.WHITE)
                      && isColor(plain.getRGB(x + 5, y), Color.BLACK),
                  "unselected bend at zoomed location " + role);
              view.canvas.getSelection().add(item);
              var selected = render(view, true);
              var orange = new Color(255, 200, 0);
              check(isColor(selected.getRGB(x, y), orange), "selected viewport bend " + role);
              var live =
                  new BufferedImage(
                      view.canvas.getWidth(), view.canvas.getHeight(), BufferedImage.TYPE_INT_ARGB);
              var graphics = live.createGraphics();
              try {
                view.canvas.paint(graphics);
              } finally {
                graphics.dispose();
              }
              check(isColor(live.getRGB(x, y), orange), "selected canvas bend " + role);
              check(
                  !colorBounds(render(view, false), orange).isEmpty(),
                  "whole graph includes bend " + role);
              settings.setDrawBends(false);
              check(
                  colorBounds(render(view, true), orange).isEmpty()
                      && view.canvas.getSelection().contains(item),
                  "turning off markers keeps edge selection " + role);
              check(
                  bounds.equals(view.graphBounds()),
                  "drawing markers does not change graph bounds");
              settings.setDrawBends(true);
              edge.getBends().get(0).setX(178.5);
              check(
                  isColor(render(view, true).getRGB(x + 57, y), orange),
                  "moved fractional bend " + role);
              edge.setVisible(false);
              check(
                  colorBounds(render(view, true), orange).isEmpty(),
                  "hidden edge has no marker " + role);
              edge.setVisible(true);
              check(
                  isColor(render(view, true).getRGB(x + 57, y), orange),
                  "restored edge has marker " + role);
              edge.clearBends();
              check(
                  colorBounds(render(view, true), orange).isEmpty(),
                  "cleared bend leaves no marker " + role);
            }
          }
          settings.setDrawBends(false);
        });
  }

  private static void checkPreferences() throws Exception {
    var match = match(1);
    match.loadBasicBlockMatches(List.of(pair(1), pair(2)));
    var model =
        RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
            match, flow(PRIMARY), flow(SECONDARY));
    var settings = SwingSettingsTest.settings();
    var views = new SwingGraphViews(model, n -> "Box");
    var first = views.view(PRIMARY_GRAPH);
    var second = views.view(SECONDARY_GRAPH);
    try (views) {
      views.bind(settings);
      settings.setGraphSyncMode(EGraphSynchronization.SYNC);
      settings.setShowScrollbars(false);
      var mouse = settings.getMouseSettings();
      mouse.setMouseWheelAction(EMouseAction.ZOOM);
      GraphSettingsDialogTest.checkLiveSettings(settings);
      check(
          first.canvas.getMouseWheelBehavior() == MouseWheelBehaviors.SCROLL
              && second.canvas.getMouseWheelBehavior() == MouseWheelBehaviors.SCROLL,
          "settings panel updates both views");
      mouse.setScrollSensitivity(7);
      mouse.setZoomSensitivity(9);
      for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
        var canvas = views.view(role).canvas;
        canvas.setSize(role == PRIMARY_GRAPH ? 580 : 320, 240);
        canvas.doLayout();
        check(
            canvas.getHorizontalScrollBarPolicy() == ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS
                && canvas.getVerticalScrollBarPolicy()
                    == ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,
            "visible scrollbars " + role);
        check(
            canvas.getMouseWheelBehavior() == MouseWheelBehaviors.SCROLL
                && Math.abs(canvas.getMouseWheelScrollFactor() - 4.2) < 1e-9
                && Math.abs(canvas.getMouseWheelZoomFactor() - 1.18) < 1e-9,
            "wheel settings " + role);
      }
      mouse.setMouseWheelAction(EMouseAction.ZOOM);
      check(
          first.canvas.getMouseWheelBehavior() == MouseWheelBehaviors.ZOOM, "wheel action changed");
      for (var layout : EGraphLayout.values()) {
        settings.getLayoutSettings().setDefaultGraphLayout(layout);
        views.layout(PRIMARY_GRAPH);
        views.fit(PRIMARY_GRAPH);
        check(
            first.canvas.getZoom() == second.canvas.getZoom()
                && sameCenter(first.canvas.getCenter(), second.canvas.getCenter()),
            "paired fit " + layout);
        check(
            first.canvas.getViewport().contains(first.graphBounds(), 0.001)
                && second.canvas.getViewport().contains(second.graphBounds(), 0.001),
            "visible graph " + layout);
      }
      // A shared fit can span negative coordinates and exceed the default content area.
      var left = first.canvas.getGraph();
      var right = second.canvas.getGraph();
      left.setNodeLayout(left.getNodes().getItem(0), new RectD(-590, -95, 90, 45));
      right.setNodeLayout(right.getNodes().getItem(0), new RectD(820, 125, 90, 45));
      for (var pane : List.of(first, second)) {
        pane.overview.setSize(170, 182);
        pane.overview.doLayout();
      }
      views.fit(PRIMARY_GRAPH);
      for (var pane : List.of(first, second)) {
        check(
            pane.canvas.getContentBounds().contains(pane.graphBounds(), 0.001)
                && pane.overview.getViewport().contains(pane.graphBounds(), 0.001),
            "side overview clips fitted nodes: " + pane.overview.getViewport());
      }
      settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
      var peer = first.canvas.getViewport();
      second.canvas.setZoom(0.2);
      views.fit(SECONDARY_GRAPH);
      check(first.canvas.getViewport().equals(peer), "independent fit did not move peer");
      settings.setShowScrollbars(false);
      second.canvas.doLayout();
      var full = render(second, false);
      views.setTitles(role -> "Title");
      second.canvas.setViewPoint(new PointD(5000, 2000));
      var plain = render(second, true);
      second.canvas.setZoom(2);
      second.canvas.setViewPoint(new PointD(7500, 9000));
      var zoomed = render(second, true);
      check(
          plain.getWidth() == 320
              && plain.getHeight() == 240
              && zoomed.getWidth() == 320
              && zoomed.getHeight() == 240,
          "rounded viewport dimensions");
      check(
          Arrays.equals(
              plain.getRGB(0, 0, 320, 55, null, 0, 320),
              zoomed.getRGB(0, 0, 320, 55, null, 0, 320)),
          "fixed header at two camera positions");
      check(
          !colorBounds(zoomed, Color.GRAY.darker()).isEmpty(),
          "title and badge painted on real viewport");
      var exported = render(second, false);
      check(
          full.getWidth() == exported.getWidth()
              && full.getHeight() == exported.getHeight()
              && Arrays.equals(
                  full.getRGB(0, 0, full.getWidth(), full.getHeight(), null, 0, full.getWidth()),
                  exported.getRGB(
                      0, 0, full.getWidth(), full.getHeight(), null, 0, full.getWidth())),
          "whole graph omits viewport decorations");
      views.setTitles(role -> "Updated");
      var changed = render(second, true);
      check(
          !Arrays.equals(
              zoomed.getRGB(0, 0, 320, 20, null, 0, 320),
              changed.getRGB(0, 0, 320, 20, null, 0, 320)),
          "replaced header");
    }
    settings.setShowScrollbars(true);
    settings.getMouseSettings().setMouseWheelAction(EMouseAction.SCROLL);
    check(
        second.canvas.getVerticalScrollBarPolicy() == ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER
            && first.canvas.getMouseWheelBehavior() == MouseWheelBehaviors.ZOOM,
        "settings detached");
  }

  private static BufferedImage render(SwingGraphView view, boolean viewportOnly)
      throws IOException {
    var image = view.image(viewportOnly);
    var target =
        new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
    var graphics = target.createGraphics();
    try {
      image.paint(graphics);
    } finally {
      graphics.dispose();
    }
    return target;
  }

  private static void reject(
      List<SingleViewNode> nodes, List<SingleViewEdge<?>> edges, String reason) {
    try (var view = SwingGraphView.side(PRIMARY, nodes, edges, n -> "node")) {
      throw new AssertionError("accepted invalid graph: " + view);
    } catch (IllegalArgumentException expected) {
      check(expected.getMessage().contains(reason), reason);
    }
  }

  private static void checkOwnership() {
    var a = block(1, PRIMARY);
    var b = block(2, PRIMARY);
    var edge = new RawJump(a, b, EJumpType.UNCONDITIONAL);
    var foreign = new RawJump(block(1, PRIMARY), b, EJumpType.UNCONDITIONAL);
    reject(List.of(a, block(2, SECONDARY)), List.of(), "Wrong side");
    reject(List.of(a, a), List.of(), "duplicate node");
    reject(List.of(a, b), List.of(edge, edge), "duplicate edge");
    reject(List.of(a, b), List.of(foreign), "Missing endpoint");
  }

  private static void checkExports(SwingGraphViews views, RawFlowGraph model) throws Exception {
    var view = views.view(PRIMARY_GRAPH);
    var peer = views.view(SECONDARY_GRAPH);
    views.setSynchronized(false);
    var a = model.getNodes().get(0);
    var b = model.getNodes().get(1);
    a.setX(-72.25);
    a.setY(24.5);
    a.setWidth(80);
    a.setHeight(48);
    a.setColor(Color.RED);
    b.setX(350);
    b.setY(25);
    b.setWidth(80);
    b.setHeight(48);
    b.setColor(Color.BLUE);
    var edge = model.getEdges().get(0);
    edge.clearBends();
    view.canvas.setSize(260, 180);
    view.canvas.doLayout();
    view.canvas.setZoom(1.25);
    view.canvas.setViewPoint(new PointD(-93.25, 4.5));
    views.setSynchronized(true);
    var graph = view.canvas.getGraph();
    var bounds = view.canvas.getContentBounds();
    var viewport = view.canvas.getViewport();
    var peerViewport = peer.canvas.getViewport();
    var selection = view.canvas.getSelection().size();
    var complete = view.image(false);
    var region = view.image(true);
    for (boolean viewportOnly : new boolean[] {false, true}) {
      var page = GraphPrintTest.renderPage(complete, region, viewportOnly);
      check(
          !colorBounds(page, Color.RED).isEmpty()
              && colorBounds(page, Color.BLUE).isEmpty() == viewportOnly,
          "printed graph and viewport have distinct content");
    }
    Path directory = Files.createTempDirectory("swing-export");
    try {
      for (boolean part : new boolean[] {true, false}) {
        for (var format : ImageFormat.values()) {
          Path out = directory.resolve(format.name());
          try {
            view.export(out.toString(), format, part);
            if (format == ImageFormat.SVG) {
              var svg = readSvg(out);
              check(
                  svg.getTagName().equals("svg") && svg.getTextContent().contains("Box 1"),
                  "SVG visible label");
              check(svg.getTextContent().contains("Box 2") != part, "SVG offscreen label");
              check(
                  svg.getAttribute("width").equals(part ? "260" : "533")
                      && svg.getAttribute("height").equals(part ? "180" : "79"),
                  "SVG dimensions");
              continue;
            }
            var image = ImageIO.read(out.toFile());
            Rectangle red = colorBounds(image, Color.RED);
            Rectangle blue = colorBounds(image, Color.BLUE);
            if (part) {
              check(
                  image.getWidth() == view.canvas.getInnerSize().getWidth()
                      && image.getHeight() == view.canvas.getInnerSize().getHeight(),
                  "inner size " + format);
              check(
                  blue.isEmpty()
                      && Math.abs(red.x - 26) <= 1
                      && Math.abs(red.y - 25) <= 1
                      && Math.abs(red.width - 100) <= 2,
                  "panned and scaled crop " + format);
            } else {
              check(image.getWidth() == 533 && image.getHeight() == 79, "full size " + format);
              // Allow one pixel of color loss at JPEG boundaries.
              check(
                  Math.abs(red.x - 15) <= 1
                      && Math.abs(red.y - 15) <= 1
                      && Math.abs(image.getWidth() - blue.getMaxX() - 16) <= 1,
                  "both margins and offscreen node " + format);
            }
          } finally {
            Files.deleteIfExists(out);
          }
        }
      }
      try {
        view.export(directory.toString(), ImageFormat.PNG, false);
        throw new AssertionError("directory was accepted as image");
      } catch (IOException expected) {
        check(Files.isDirectory(directory), "existing directory unchanged");
      }
      check(
          view.canvas.getGraph() == graph && view.canvas.getContentBounds().equals(bounds),
          "export changed graph or bounds");
      check(
          view.canvas.getViewport().equals(viewport)
              && peer.canvas.getViewport().equals(peerViewport),
          "export changed a live camera");
      check(view.canvas.getSelection().size() == selection, "export changed selection");
      Path extended = directory.resolve("extended.png");
      try {
        edge.addBend(160, 210.25);
        view.export(extended.toString(), ImageFormat.PNG, false);
        var routed = ImageIO.read(extended.toFile());
        check(routed.getHeight() >= 215, "bend outside node bounds was clipped");
        edge.setVisible(false);
        b.setVisible(false);
        view.export(extended.toString(), ImageFormat.PNG, false);
        var filtered = ImageIO.read(extended.toFile());
        // The remaining 80 x 48 node at (-72.25, 24.5) spans 81 x 49 whole pixels.
        check(
            filtered.getWidth() == 111 && filtered.getHeight() == 79,
            "filtered size " + filtered.getWidth() + " x " + filtered.getHeight());
        var previous = Files.readAllBytes(extended);
        a.setVisible(false);
        try {
          view.export(extended.toString(), ImageFormat.PNG, false);
          throw new AssertionError("empty graph exported");
        } catch (IOException expected) {
          check(
              Arrays.equals(previous, Files.readAllBytes(extended)),
              "empty export changed the previous file");
        }
      } finally {
        Files.deleteIfExists(extended);
      }
    } finally {
      Files.delete(directory);
    }
  }

  private static org.w3c.dom.Element readSvg(Path out) throws Exception {
    var factory = DocumentBuilderFactory.newDefaultInstance();
    factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
    return factory.newDocumentBuilder().parse(out.toFile()).getDocumentElement();
  }

  private static Rectangle colorBounds(BufferedImage image, Color expected) {
    var bounds = new Rectangle(0, 0, -1, -1);
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        if (isColor(image.getRGB(x, y), expected)) {
          bounds.add(new Rectangle(x, y, 1, 1));
        }
      }
    }
    return bounds;
  }

  private static boolean isColor(int argb, Color expected) {
    var color = new Color(argb, true);
    return color.getAlpha() == 255
        && Math.abs(color.getRed() - expected.getRed()) < 64
        && Math.abs(color.getGreen() - expected.getGreen()) < 64
        && Math.abs(color.getBlue() - expected.getBlue()) < 64;
  }

  private static void checkPanels(SwingGraphViews views) {
    for (EGraph role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
      var tree = new JTree();
      var history = new JList<String>();
      var panel = views.createPanel(role, tree, history);
      var main = panel.getMainSplitter();
      var view = views.view(role);
      boolean mirrored = role == SECONDARY_GRAPH;
      var canvas = mirrored ? main.getLeftComponent() : main.getRightComponent();
      var sidebar = (JSplitPane) (mirrored ? main.getRightComponent() : main.getLeftComponent());
      var lower = (JSplitPane) sidebar.getBottomComponent();
      check(view.canvas.getParent() == canvas, "mirrored canvas: " + role);
      check(
          SwingUtilities.isDescendingFrom(view.overview, sidebar.getTopComponent()),
          "overview: " + role);
      check(
          tree.getParent() == lower.getTopComponent() && history == lower.getBottomComponent(),
          "tree and selection history: " + role);
      check(
          sidebar.getResizeWeight() == 0.25 && lower.getResizeWeight() == 0.75,
          "sidebar divider weights: " + role);
      double weight = mirrored ? 0.7 : role == PRIMARY_GRAPH ? 0.3 : 0.15;
      panel.setSize(1, 1);
      arrange(panel);
      for (int width : new int[] {960, 730}) {
        panel.setSize(width, 600);
        arrange(panel);
        if (width == 960) {
          check(
              sidebar.getDividerLocation()
                      == (int) ((sidebar.getHeight() - sidebar.getDividerSize()) * 0.25)
                  && lower.getDividerLocation()
                      == (int) ((lower.getHeight() - lower.getDividerSize()) * 0.75),
              "first nested layout without a manual reset: " + role);
        } else {
          double actual = (double) main.getDividerLocation() / (width - main.getDividerSize());
          check(Math.abs(actual - weight) > 0.04, "resizing must not reapply the initial split");
          panel.resetDefaultPerspective();
          arrange(panel);
        }
        int position = main.getDividerLocation();
        check(
            main.getResizeWeight() == weight
                && position == (int) ((width - main.getDividerSize()) * weight),
            "default divider: " + role);
        check(
            panel.getGraphComponentSize().equals(canvas.getSize()) && canvas.getWidth() > 0,
            "visible canvas: " + role);
        panel.toggleGraphsPerspective();
        main.doLayout();
        check(sidebar.getWidth() == 0, "collapsed: " + role);
        panel.toggleGraphsPerspective();
        main.doLayout();
        check(main.getDividerLocation() == position && sidebar.getWidth() > 0, "restored: " + role);
        if (width == 960) {
          main.setDividerLocation(0.47);
          arrange(panel);
        }
      }
      try {
        views.createPanel(role, tree, history);
        throw new AssertionError("second panel stole the first panel's canvas");
      } catch (IllegalStateException expected) {
        check(view.canvas.getParent() == canvas, "first panel kept its canvas");
      }
    }
    try {
      views.createPanel(SUPER_GRAPH, new JTree(), new JList<>());
      throw new AssertionError("mounted a layout-only graph");
    } catch (IllegalArgumentException expected) {
      check(views.view(SUPER_GRAPH).canvas.getParent() == null, "layout graph stayed detached");
    }
  }

  private static RawFunction function(int index, ESide side) {
    return new RawFunction(
        new CAddress(index),
        (side == PRIMARY ? "A" : "Longer B") + index,
        EFunctionType.NORMAL,
        side);
  }

  private static List<PointD> route(IEdge edge) {
    List<PointD> points = new ArrayList<>();
    points.add(edge.getSourcePort().getLocation().toPointD());
    for (var bend : edge.getBends()) {
      points.add(bend.getLocation().toPointD());
    }
    points.add(edge.getTargetPort().getLocation().toPointD());
    return points;
  }

  private static boolean sameCenter(PointD a, PointD b) {
    return Math.abs(a.getX() - b.getX()) < 1e-9 && Math.abs(a.getY() - b.getY()) < 1e-9;
  }

  private static Component inputSurface(SwingGraphView view, int x, int y) {
    var canvas = view.canvas;
    // Without a native peer the glass pane wins getDeepestComponentAt, not the input surface.
    return Arrays.stream(canvas.getComponents())
        .filter(
            c -> c.isVisible() && c.getBounds().contains(x, y) && c.getMouseListeners().length > 0)
        .findFirst()
        .orElseThrow();
  }

  private static void mouseMove(SwingGraphView view, PointD world) {
    var canvas = view.canvas;
    var point = canvas.worldToViewCoordinates(world);
    int x = (int) Math.round(point.getX());
    int y = (int) Math.round(point.getY());
    var surface = inputSurface(view, x, y);
    var local = SwingUtilities.convertPoint(canvas, x, y, surface);
    surface.dispatchEvent(
        new MouseEvent(
            surface,
            MouseEvent.MOUSE_MOVED,
            System.currentTimeMillis(),
            0,
            local.x,
            local.y,
            x,
            y,
            0,
            false,
            MouseEvent.NOBUTTON));
  }

  private static void dragLeft(SwingGraphView view, int x, int y, int dx, int dy, int modifiers) {
    dragLeft(view, x, y, dx, dy, modifiers, () -> {});
  }

  private static void dragLeft(
      SwingGraphView view, int x, int y, int dx, int dy, int modifiers, Runnable beforeRelease) {
    drag(view, x, y, dx, dy, modifiers, MouseEvent.BUTTON1, beforeRelease);
  }

  private static void drag(
      SwingGraphView view,
      int x,
      int y,
      int dx,
      int dy,
      int modifiers,
      int button,
      Runnable beforeRelease) {
    var surface = inputSurface(view, x, y);
    var start = SwingUtilities.convertPoint(view.canvas, x, y, surface);
    // Let the viewer establish the gesture's starting position before the press.
    mouseMove(view, view.canvas.viewToWorldCoordinates(new PointD(x, y)));
    long when = System.currentTimeMillis();
    for (int step = 0; step <= 5; step++) {
      boolean release = step == 5;
      if (release) {
        beforeRelease.run();
      }
      int id =
          step == 0
              ? MouseEvent.MOUSE_PRESSED
              : release ? MouseEvent.MOUSE_RELEASED : MouseEvent.MOUSE_DRAGGED;
      int deltaX = dx * Math.min(step, 4) / 4;
      int deltaY = dy * Math.min(step, 4) / 4;
      boolean drag = id == MouseEvent.MOUSE_DRAGGED;
      surface.dispatchEvent(
          new MouseEvent(
              surface,
              id,
              when + step * 20,
              modifiers | (release ? 0 : InputEvent.getMaskForButton(button)),
              start.x + deltaX,
              start.y + deltaY,
              x + deltaX,
              y + deltaY,
              drag ? 0 : 1,
              false,
              drag ? MouseEvent.NOBUTTON : button));
    }
  }

  @Test
  public void leftDragPansOnlyLinkedCameras() throws Exception {
    runOnEdt(
        () -> {
          var f = match(1);
          f.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var model =
              RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
                  f, flow(PRIMARY), flow(SECONDARY));
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            views.setSynchronized(false);
            var a = views.view(PRIMARY_GRAPH);
            var b = views.view(SECONDARY_GRAPH);
            for (var view : List.of(a, b)) {
              view.canvas.setSize(620, 340);
              arrange(view.canvas);
              view.canvas.setZoom(1.5);
              view.canvas.setViewPoint(new PointD(0, 0));
            }
            views.setSynchronized(true);
            drag(a, 280, 180, 90, 60, 0, MouseEvent.BUTTON3, () -> {});
            check(
                sameCenter(PointD.ORIGIN, a.canvas.getViewPoint()),
                "right drag is not a background pan");
            dragLeft(a, 280, 180, 90, 60, 0);
            var expected = new PointD(-60, -40);
            check(
                sameCenter(expected, a.canvas.getViewPoint()),
                "left drag camera " + a.canvas.getViewPoint());
            check(sameCenter(expected, b.canvas.getViewPoint()), "peer camera follows drag");
            views.setSynchronized(false);
            dragLeft(b, 370, 240, -90, -60, 0);
            check(
                sameCenter(expected, a.canvas.getViewPoint())
                    && sameCenter(new PointD(0, 0), b.canvas.getViewPoint()),
                "independent reverse drag");
          }
        });
  }

  @Test
  public void nodeDragRespectsLinkingSelectionBendsAndZoom() throws Exception {
    runOnEdt(
        () -> {
          var f = match(1);
          f.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            var pane = views.view(PRIMARY_GRAPH);
            var a = left.getNodes().get(0);
            var b = left.getNodes().get(1);
            var peer = right.getNodes().get(0);
            var edge = left.getEdges().get(0);
            for (var side : List.of(left, right)) {
              side.getNodes().get(0).setX(100);
              side.getNodes().get(0).setY(100);
              side.getNodes().get(1).setX(280);
              side.getNodes().get(1).setY(100);
              side.getEdges().get(0).addBend(210, 65);
            }
            pane.canvas.setSize(800, 440);
            arrange(pane.canvas);
            pane.canvas.setZoom(2);
            pane.canvas.setViewPoint(PointD.ORIGIN);
            views.setSynchronized(false);
            b.setSelected(true);
            var start = pane.canvas.worldToViewCoordinates(pane.node(a).getLayout().getCenter());
            var camera = pane.canvas.getViewPoint();
            dragLeft(
                pane, (int) start.getX(), (int) start.getY(), 80, 40, InputEvent.ALT_DOWN_MASK);
            check(a.getX() == 100 && a.getY() == 100, "Alt-left must not move a node");
            pane.canvas.setViewPoint(camera);
            dragLeft(pane, (int) start.getX(), (int) start.getY(), 80, 40, 0);
            check(
                a.getX() == 140 && a.getY() == 120,
                "node drag at 2x: " + a.getX() + ", " + a.getY());
            check(
                b.getX() == 280 && peer.getX() == 100 && camera.equals(pane.canvas.getViewPoint()),
                "an unselected drag moves neither the selection, independent peer nor viewport");
            check(edge.getBends().get(0).getX() == 250, "incident bend follows a node");
            views.setSynchronized(true);
            a.setSelected(true);
            start = pane.canvas.worldToViewCoordinates(pane.node(a).getLayout().getCenter());
            dragLeft(pane, (int) start.getX(), (int) start.getY(), -40, 0, 0);
            check(a.getX() == 120 && b.getX() == 260, "drag selected group");
            check(edge.getBends().get(0).getX() == 230, "shared bend moves only once");
            check(
                peer.getX() == 80 && right.getNodes().get(1).getX() == 260,
                "linked peer preserves prior offset");
            check(camera.equals(pane.canvas.getViewPoint()), "linked drag does not pan");
            start = pane.canvas.worldToViewCoordinates(pane.node(a).getLayout().getCenter());
            dragLeft(pane, (int) start.getX(), (int) start.getY(), 340, 0, 0);
            check(camera.equals(pane.canvas.getViewPoint()), "growing content must not pan");
            for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH)) {
              var side = views.view(role);
              check(
                  side.canvas.getContentBounds().contains(side.graphBounds(), 0.001),
                  "overview covers linked drag " + role);
            }
          }
        });
  }

  @Test
  public void controlDragMovesTheHitItemInsteadOfStartingAMarquee() throws Exception {
    runOnEdt(
        () -> {
          var side = flow(PRIMARY);
          var node = side.getNodes().get(0);
          var edge = side.getEdges().get(0);
          node.setX(80);
          node.setY(120);
          edge.addBend(215, 70);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, side, null);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            var pane = views.view(PRIMARY_GRAPH);
            pane.setDrawBends(true);
            pane.canvas.setSize(650, 420);
            arrange(pane.canvas);
            pane.canvas.setZoom(2);
            pane.canvas.setViewPoint(PointD.ORIGIN);
            var bend = pane.edge(edge).getBends().getItem(0);
            int ctrl = InputEvent.CTRL_DOWN_MASK;
            dragLeft(pane, 430, 140, 60, 40, ctrl);
            check(bend.getLocation().toPointD().equals(new PointD(245, 90)), "move bend at 2x");
            var raw = edge.getBends().get(0);
            check(raw.getX() == 245 && raw.getY() == 90, "commit bend to model");
            check(node.getX() == 80 && !node.isSelected(), "bend drag leaves node alone");
            dragLeft(
                pane,
                490,
                180,
                -60,
                -40,
                ctrl,
                () -> {
                  check(bend.getLocation().getX() == 215 && raw.getX() == 245, "bend preview only");
                  pane.canvas.getInputMode().cancel();
                });
            check(bend.getLocation().getX() == 245 && raw.getX() == 245, "cancel bend drag");
            var start = pane.canvas.worldToViewCoordinates(pane.node(node).getLayout().getCenter());
            dragLeft(pane, (int) start.getX(), (int) start.getY(), 40, 20, ctrl);
            check(node.getX() == 100 && node.getY() == 130 && !node.isSelected(), "Ctrl-drag node");
            check(raw.getX() == 265 && raw.getY() == 100, "incident bend follows node");
            check(pane.canvas.getViewPoint().equals(PointD.ORIGIN), "no pan while moving items");
            dragLeft(pane, 530, 200, 40, 20, 0);
            check(raw.getX() == 265 && raw.getY() == 100, "plain drag leaves bend alone");
            check(sameCenter(new PointD(-20, -10), pane.canvas.getViewPoint()), "plain drag pans");
          }
        });
  }

  @Test
  public void edgeDragUsesTheReleasePositionAndShiftTogglesOnce() throws Exception {
    runOnEdt(
        () -> {
          var side = flow(PRIMARY);
          var edge = side.getEdges().get(0);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, side, null);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            var pane = views.view(PRIMARY_GRAPH);
            pane.canvas.setSize(620, 420);
            arrange(pane.canvas);
            pane.canvas.setZoom(1);
            var graph = pane.canvas.getGraph();
            var item = pane.edge(edge);
            graph.setNodeLayout(item.getSourceNode(), new RectD(90, 105, 60, 30));
            graph.setNodeLayout(item.getTargetNode(), new RectD(450, 105, 60, 30));
            edge.addBend(300, 240);
            pane.canvas.setViewPoint(PointD.ORIGIN);
            var point = new PointD(210, 180);
            mouseMove(pane, point);
            mouseClick(pane, point, MouseEvent.BUTTON1, 1, InputEvent.SHIFT_DOWN_MASK);
            check(edge.isSelected(), "Shift-click toggles just once");
            mouseClick(pane, point, MouseEvent.BUTTON1, 2, InputEvent.SHIFT_DOWN_MASK);
            check(!edge.isSelected(), "second Shift-click clears edge");
            dragLeft(pane, 210, 180, 40, 20, 0, () -> pane.canvas.getInputMode().cancel());
            check(pane.canvas.getViewPoint().equals(PointD.ORIGIN), "cancel does not navigate");
            dragLeft(pane, 210, 180, 40, 20, InputEvent.SHIFT_DOWN_MASK);
            check(
                edge.isSelected() && pane.canvas.getViewPoint().equals(PointD.ORIGIN),
                "toggle edge");
            dragLeft(pane, 210, 180, 40, 20, 0);
            check(sameCenter(new PointD(480, 120), pane.canvas.getCenter()), "follow edge");
            pane.canvas.setViewPoint(PointD.ORIGIN);
            dragLeft(pane, 210, 180, 150, 20, InputEvent.CTRL_DOWN_MASK);
            check(
                sameCenter(new PointD(120, 120), pane.canvas.getCenter()), "release past midpoint");
            check(edge.isSelected(), "navigation preserves selection");
          }
        });
  }

  @Test
  public void cancelDragRestoresNodeAndBendBeforeRelease() throws Exception {
    runOnEdt(
        () -> {
          var side = flow(PRIMARY);
          var node = side.getNodes().get(0);
          var edge = side.getEdges().get(0);
          node.setX(80);
          node.setY(120);
          edge.addBend(215, 70);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, side, null);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            var pane = views.view(PRIMARY_GRAPH);
            pane.canvas.setSize(600, 400);
            arrange(pane.canvas);
            pane.canvas.setZoom(1);
            pane.canvas.setViewPoint(PointD.ORIGIN);
            var item = pane.node(node);
            var before = item.getLayout().toRectD();
            var start = pane.canvas.worldToViewCoordinates(before.getCenter());
            dragLeft(
                pane,
                (int) start.getX(),
                (int) start.getY(),
                60,
                40,
                0,
                () -> {
                  check(
                      !before.equals(item.getLayout().toRectD()) && node.getX() == 80,
                      "preview only");
                  pane.canvas.getInputMode().cancel();
                });
            check(
                before.equals(item.getLayout().toRectD())
                    && node.getX() == 80
                    && node.getY() == 120,
                "canceled drag restores the graph and leaves the model untouched");
            check(
                pane.edge(edge).getBends().getItem(0).getLocation().getX() == 215
                    && edge.getBends().get(0).getY() == 70,
                "canceled bend");
          }
        });
  }

  @Test
  public void combinedNodeDragAndLowZoomPreviews() throws Exception {
    runOnEdt(
        () -> {
          var f = match(1);
          f.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
          try (var views =
              new SwingGraphViews(model, n -> n.getSide() == PRIMARY ? "<a>&" : "right")) {
            views.setSynchronized(true);
            var combined = views.view(COMBINED_GRAPH);
            var a = model.getNodes().get(0);
            var b = model.getNodes().get(1);
            a.setX(100);
            a.setY(100);
            b.setX(420);
            b.setY(100);
            combined.canvas.setSize(800, 440);
            arrange(combined.canvas);
            combined.canvas.setZoom(1);
            combined.canvas.setViewPoint(PointD.ORIGIN);
            var item = combined.node(a);
            var label = item.getLabels().getItem(0);
            var peer = a.getRawNode(PRIMARY);
            double previous = peer.getX();
            var start =
                combined.canvas.worldToViewCoordinates(label.getLayout().getBounds().getCenter());
            dragLeft(combined, (int) start.getX(), (int) start.getY(), 40, 20, 0);
            check(
                a.getX() == 140 && a.getY() == 120 && peer.getX() == previous,
                "combined label drag must stay in the combined layout");
            var preview = SwingGraphView.toolTip(label, .25);
            check(
                preview.contains("&lt;a&gt;&amp;") && preview.contains("right"),
                "show both columns without treating their contents as markup");
            check(SwingGraphView.toolTip(item, .3) == null, "no duplicate text at normal zoom");
            var edge = combined.edge(model.getEdges().get(0));
            check(
                SwingGraphView.toolTip(edge, .1).split("right").length == 3
                    && SwingGraphView.toolTip(edge, 1).split("right").length == 3
                    && SwingGraphView.toolTip(edge, 1).contains("&lt;a&gt;&amp;"),
                "edge preview contains both endpoints at low and normal zoom");
          }
        });
  }

  @Test
  public void controlDragExtendsVisibleNodeSelection() throws Exception {
    runOnEdt(
        () -> {
          var f = match(1);
          f.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            var pane = views.view(PRIMARY_GRAPH);
            var first = left.getNodes().get(0);
            var second = left.getNodes().get(1);
            first.setX(100);
            first.setY(100);
            second.setX(380);
            second.setY(100);
            pane.canvas.setSize(640, 360);
            arrange(pane.canvas);
            pane.canvas.setZoom(1);
            pane.canvas.setViewPoint(new PointD(0, 0));
            second.setSelected(true);
            var before = pane.canvas.getViewport();
            dragLeft(pane, 50, 50, 220, 160, InputEvent.CTRL_DOWN_MASK);
            check(before.equals(pane.canvas.getViewport()), "Ctrl-drag must not pan");
            check(first.isSelected() && second.isSelected(), "Ctrl-drag adds the enclosed node");
            dragLeft(pane, 270, 210, -220, -160, InputEvent.CTRL_DOWN_MASK);
            check(
                first.isSelected() && second.isSelected(),
                "repeat selection must not toggle a node off");
            var item = pane.node(first);
            mouseMove(pane, item.getLayout().getCenter());
            mouseClick(pane, item, MouseEvent.BUTTON1, 1, InputEvent.CTRL_DOWN_MASK);
            check(!first.isSelected() && second.isSelected(), "Ctrl-click still toggles one node");
            first.setVisible(false);
            dragLeft(pane, 50, 50, 220, 160, InputEvent.CTRL_DOWN_MASK);
            check(!first.isSelected() && second.isSelected(), "hidden node stays out of marquee");
            mouseClick(pane, new PointD(550, 300), MouseEvent.BUTTON1, 1, 0);
            check(!second.isSelected(), "plain background click clears the selection");
          }
        });
  }

  @Test
  public void marqueeIsOneSynchronizedSelection() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
          var a = data.getRawGraph(PRIMARY).getFunction(new CAddress(1));
          var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
          var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
          try (var views = SwingGraphViews.forCalls(data)) {
            views.bind(settings);
            views.mount(tabFor(data, views), text -> {});
            var pane = views.view(SECONDARY_GRAPH);
            b.setX(100);
            b.setY(90);
            lone.setX(340);
            lone.setY(90);
            pane.canvas.setSize(780, 360);
            arrange(pane.canvas);
            pane.canvas.setZoom(1.25);
            pane.canvas.setViewPoint(new PointD(20, 10));
            dragLeft(
                pane, 35, 40, 610, 220, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
            check(b.isSelected() && lone.isSelected(), "box selects matched and unpaired nodes");
            views.undoSelection();
            check(
                !b.isSelected() && !lone.isSelected() && !a.isSelected(),
                "one undo clears the box");
            views.redoSelection();
            check(
                b.isSelected()
                    && lone.isSelected()
                    && a.isSelected()
                    && data.getCombinedRawGraph()
                        .getCombinedFunction(null, lone.getAddress())
                        .isSelected(),
                "one redo restores both sides and the unmatched node");
          }
        });
  }

  private static double edgeWidth(IEdge edge) {
    return ((PolylineEdgeStyle) edge.getStyle()).getPen().getThickness();
  }

  @Test
  public void mouseHoverKeepsStylesAndPeersIndependent() throws Exception {
    runOnEdt(
        () -> {
          var f = match(1);
          f.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
          try (var views = new SwingGraphViews(model, n -> "Box")) {
            views.setSynchronized(true);
            var a = views.view(PRIMARY_GRAPH);
            var b = views.view(SECONDARY_GRAPH);
            var first = left.getNodes().get(0);
            var second = left.getNodes().get(1);
            first.setX(80);
            first.setY(80);
            second.setX(380);
            second.setY(80);
            var edge = left.getEdges().get(0);
            var primary = a.edge(edge);
            var peer = b.edge(right.getEdges().get(0));
            a.canvas.setSize(640, 320);
            arrange(a.canvas);
            a.canvas.setZoom(1);
            a.canvas.setViewPoint(new PointD(0, 0));
            var item = a.node(first);
            var center = item.getLayout().getCenter();
            var blank = new PointD(50, 230);
            mouseMove(a, blank);
            mouseMove(a, center);
            check(
                edgeWidth(primary) == 5 && edgeWidth(peer) == 5,
                "node hover highlights incident edges on both sides");
            check(
                !first.isSelected() && a.canvas.getSelection().isEmpty(), "hover does not select");
            a.highlightSearch(first);
            var pen = ((ShapeNodeStyle) item.getStyle()).getPen();
            check(
                pen.getThickness() == 5 && Colors.SEARCH_HIGHLIGHT_COLOR.equals(pen.getPaint()),
                "search and hover compose");
            edge.setColor(Color.PINK);
            check(edgeWidth(primary) == 5, "color change while hovered");
            mouseMove(a, blank);
            checkEdgePen(primary, DashStyle.getSolid(), Color.PINK);
            check(
                edgeWidth(peer) == 2
                    && Colors.SEARCH_HIGHLIGHT_COLOR.equals(
                        ((ShapeNodeStyle) item.getStyle()).getPen().getPaint()),
                "leaving node keeps search but clears peer hover");
            a.clearSearch();
            mouseMove(a, new PointD(250, center.getY()));
            check(edgeWidth(primary) == 5 && edgeWidth(peer) == 2, "edge hover stays local");
            mouseMove(a, center);
            views.setSynchronized(false);
            check(
                edgeWidth(primary) == 5 && edgeWidth(peer) == 2,
                "retain local hover when sync stops");
            views.setSynchronized(true);
            check(
                edgeWidth(primary) == 5 && edgeWidth(peer) == 5, "reapply peer when sync resumes");
            views.setTabActive(false);
            check(edgeWidth(primary) == 2 && edgeWidth(peer) == 2, "tab deactivation clears hover");
            views.setTabActive(true);
            mouseMove(a, blank);
            mouseMove(a, center);
            check(edgeWidth(primary) == 5 && edgeWidth(peer) == 5, "hover after reactivation");
            first.setVisible(false);
            first.setVisible(true);
            check(edgeWidth(primary) == 2 && edgeWidth(peer) == 2, "filter clears stale hover");
          }
        });
  }

  private static void mouseClick(SwingGraphView view, INode node, int button, int count) {
    mouseClick(view, node, button, count, 0);
  }

  private static void mouseClick(
      SwingGraphView view, INode node, int button, int count, int modifiers) {
    mouseClick(view, node.getLayout().getCenter(), button, count, modifiers);
  }

  private static void mouseClick(
      SwingGraphView view, PointD world, int button, int count, int modifiers) {
    var canvas = view.canvas;
    var point = canvas.worldToViewCoordinates(world);
    int x = (int) Math.round(point.getX());
    int y = (int) Math.round(point.getY());
    var surface = inputSurface(view, x, y);
    var local = SwingUtilities.convertPoint(canvas, x, y, surface);
    for (int id :
        new int[] {MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
      surface.dispatchEvent(
          new MouseEvent(
              surface,
              id,
              System.currentTimeMillis(),
              modifiers
                  | (id == MouseEvent.MOUSE_PRESSED ? InputEvent.getMaskForButton(button) : 0),
              local.x,
              local.y,
              x,
              y,
              count,
              false,
              button));
    }
  }

  private static void dispatchOverviewShortcut(JMenuItem item) {
    var key = KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0);
    check(key.equals(item.getAccelerator()), "F11 without modifiers");
    var actionKey = item.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW).get(key);
    var action = item.getActionMap().get(actionKey);
    check(actionKey != null && action != null, "menu accelerator input/action mapping");
    check(
        SwingUtilities.notifyAction(
            action,
            key,
            new KeyEvent(
                item, KeyEvent.KEY_PRESSED, 1L, 0, key.getKeyCode(), KeyEvent.CHAR_UNDEFINED),
            item,
            key.getModifiers()),
        "menu accelerator action dispatch");
  }

  private static void checkWindowMenu(SwingGraphTab tab) {
    check(
        tab.getParent() instanceof JTabbedPane
            && ((JTabbedPane) tab.getParent()).getSelectedComponent() == tab,
        "window shortcut belongs to selected graph tab");
    var menu = menu(tab, "Window");
    check(menu != null && "Window".equals(menu.getText()), "window menu in application");
    var split = (JSplitPane) tab.getNormalViewPanel().getComponent(0);
    var primary = (GraphPanelLayout) split.getLeftComponent();
    var secondary = (GraphPanelLayout) split.getRightComponent();
    var showPrimary = menu.getItem(0);
    var showSecondary = menu.getItem(1);
    var menuBar = tab.getMenuBar();
    var focus =
        menuBar
            .getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW)
            .get(showSecondary.getAccelerator());
    check(menuBar.getActionMap().get(focus) == null, "F10 reserved for the Window menu");
    var overviews = menu.getItem(2);
    var reset = menu.getItem(4);
    check(
        showPrimary.getAccelerator().getKeyCode() == KeyEvent.VK_F9
            && showSecondary.getAccelerator().getKeyCode() == KeyEvent.VK_F10
            && overviews.getAccelerator().getKeyCode() == KeyEvent.VK_F11
            && reset.getAccelerator().getKeyCode() == KeyEvent.VK_F12,
        "window accelerators");
    var width = primary.getWidth();
    showPrimary.doClick(0);
    arrange(tab);
    check(primary.getWidth() > width && secondary.getWidth() == 0, "primary only");
    showSecondary.doClick(0);
    arrange(tab);
    check(secondary.getWidth() > width && primary.getWidth() == 0, "secondary only");
    var right = tab.getController().view(SECONDARY_GRAPH);
    right.canvas.setViewPoint(new PointD(8000, 6000));
    var function =
        ((CallGraphViewData) tab.getView()).getRawGraph(SECONDARY).getFunction(new CAddress(1));
    check(
        tab.getController().findText("Longer B1", false, false)
            && sameCenter(right.canvas.getCenter(), right.node(function).getLayout().getCenter()),
        "search centers the expanded secondary pane");
    var center = right.canvas.getCenter();
    right.canvas.zoomTo(1.6, center);
    menu(tab, "Graphs").getItem(6).doClick(0);
    check(
        Math.abs(right.canvas.getZoom() - 2.0) < 1e-9
            && sameCenter(center, right.canvas.getCenter()),
        "zoom acts on the expanded secondary camera");
    var size = tab.getSize();
    tab.setSize(size.width + 160, size.height);
    arrange(tab);
    check(primary.getWidth() == 0, "hidden primary remains collapsed on resize");
    tab.setSize(size);
    arrange(tab);
    reset.doClick(0);
    arrange(tab);
    check(Math.abs(primary.getWidth() - width) <= 1, "reset restores both");
    var sidebar = primary.getMainSplitter().getLeftComponent();
    var other = secondary.getMainSplitter().getRightComponent();
    dispatchOverviewShortcut(overviews);
    arrange(tab);
    check(sidebar.getWidth() == 0 && other.getWidth() == 0, "show graphs only");
    dispatchOverviewShortcut(overviews);
    arrange(tab);
    check(sidebar.getWidth() > 0 && other.getWidth() > 0, "restore both overviews");
    overviews.doClick(0);
    arrange(tab);
    check(sidebar.getWidth() == 0 && other.getWidth() == 0, "menu hides both overviews");
    overviews.doClick(0);
    arrange(tab);
    check(sidebar.getWidth() > 0 && other.getWidth() > 0, "menu restores both overviews");
    var toolbar =
        (JToolBar) ((BorderLayout) tab.getLayout()).getLayoutComponent(BorderLayout.NORTH);
    var modes = (JToolBar) toolbar.getComponent(0);
    click(modes, 1, SwitchToCombinedViewModeAction.class);
    arrange(tab);
    check(
        !showPrimary.isEnabled() && !showSecondary.isEnabled(),
        "no split controls in combined view");
    var combined = (GraphPanelLayout) tab.getCombinedViewPanel().getComponent(0);
    dispatchOverviewShortcut(overviews);
    arrange(tab);
    check(
        combined.getMainSplitter().getLeftComponent().getWidth() == 0 && sidebar.getWidth() > 0,
        "toggle combined only");
    dispatchOverviewShortcut(overviews);
    arrange(tab);
    check(combined.getMainSplitter().getLeftComponent().getWidth() > 0, "toggle combined back");
    reset.doClick(0);
    arrange(tab);
    check(combined.getMainSplitter().getLeftComponent().getWidth() > 0, "reset combined");
    click(modes, 0, SwitchToNormalViewModeAction.class);
    arrange(tab);
    check(showPrimary.isEnabled() && showSecondary.isEnabled(), "restore normal menu");
  }

  private static JTextField searchEditor(SwingGraphTab tab, int menuItem) {
    menu(tab, "Search").getItem(menuItem).doClick(0);
    var toolbar =
        (JToolBar) ((BorderLayout) tab.getLayout()).getLayoutComponent(BorderLayout.NORTH);
    var bar = (SwingGraphSearch) toolbar.getComponent(toolbar.getComponentCount() - 1);
    var cards = (JPanel) ((BorderLayout) bar.getLayout()).getLayoutComponent(BorderLayout.CENTER);
    for (var child : cards.getComponents()) {
      if (child.isVisible()) {
        return (JTextField) ((JComboBox<?>) child).getEditor().getEditorComponent();
      }
    }
    throw new AssertionError("no active search editor");
  }

  private static void enter(JTextField editor, String text, int modifiers) {
    editor.setText(text);
    var key = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, modifiers);
    var action = editor.getActionMap().get(editor.getInputMap().get(key));
    check(
        SwingUtilities.notifyAction(
            action,
            key,
            new KeyEvent(editor, KeyEvent.KEY_PRESSED, 1L, modifiers, KeyEvent.VK_ENTER, '\n'),
            editor,
            key.getModifiers()),
        "search keyboard action");
  }

  private static JPopupMenu popup(SwingGraphView view, INode node, int trigger) {
    var canvas = view.canvas;
    canvas.setSize(600, 400);
    canvas.doLayout();
    var center = node.getLayout().getCenter();
    canvas.zoomTo(1.5, center);
    var shown = new AtomicInteger();
    var menu =
        new JPopupMenu() {
          @Override
          public void show(Component invoker, int x, int y) {
            // Capture the SDK request without opening a window.
            shown.incrementAndGet();
          }
        };
    var mode = (SwingGraphInputMode) canvas.getInputMode();
    ((PopupMenuInputMode) mode.getPopupMenuInputMode()).setMenu(menu);
    mouseMove(view, center);
    var point = canvas.worldToViewCoordinates(center);
    int x = (int) Math.round(point.getX());
    int y = (int) Math.round(point.getY());
    var surface = inputSurface(view, x, y);
    var local = SwingUtilities.convertPoint(canvas, x, y, surface);
    for (int id : new int[] {MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED}) {
      surface.dispatchEvent(
          new MouseEvent(
              surface,
              id,
              System.currentTimeMillis(),
              id == MouseEvent.MOUSE_PRESSED ? InputEvent.BUTTON3_DOWN_MASK : 0,
              local.x,
              local.y,
              x,
              y,
              1,
              id == trigger,
              MouseEvent.BUTTON3));
    }
    check(shown.get() == 1, "one popup display request: " + shown);
    return menu;
  }

  private static JMenuItem menuItem(JPopupMenu menu, String name) {
    for (Component item : menu.getComponents()) {
      if (item instanceof JMenuItem && name.equals(((JMenuItem) item).getText())) {
        return (JMenuItem) item;
      }
    }
    throw new AssertionError("Missing node command: " + name);
  }

  private static List<String> menuNames(JPopupMenu popup) {
    var names = new ArrayList<String>();
    for (var item : popup.getComponents()) {
      if (item instanceof JMenuItem) {
        names.add(((JMenuItem) item).getText());
      }
    }
    return names;
  }

  @Test
  public void graphNodePopupActions() throws Exception {
    runOnEdt(
        () -> {
          var a = function(10, PRIMARY);
          var b = function(20, SECONDARY);
          var match = new FunctionMatchData(1, 10, 20, 1, 1, 0, 0, 0, 0, 0);
          a.setMatch(b, match);
          b.setMatch(a, match);
          var primary = new RawCallGraph(List.of(a), List.of(), PRIMARY);
          var secondary = new RawCallGraph(List.of(b), List.of(), SECONDARY);
          var graph =
              RawCombinedCallGraphBuilder.buildCombinedCallgraph(
                  new MatchData(List.of(match), metadata()), primary, secondary);
          var data = new CallGraphViewData(diff(primary, secondary), graph);
          var requests = new ArrayList<Pair<IAddress, IAddress>>();
          var copied = new ArrayList<String>();
          var tab =
              new SwingGraphTab(
                  new Workspace(),
                  data,
                  null,
                  (left, right) -> requests.add(Pair.make(left, right)),
                  copied::add);
          JMenuItem open;
          try {
            var canvas = tab.getController().view(COMBINED_GRAPH);
            var item = canvas.node(graph.getCombinedFunction(a.getAddress(), b.getAddress()));
            var menu = popup(canvas, item, MouseEvent.MOUSE_RELEASED);
            check(
                menuNames(menu)
                    .equals(
                        List.of(
                            "Open Flow Graphs View",
                            "Zoom to Function",
                            "Copy Primary Function Address",
                            "Copy Primary Function Name",
                            "Copy Secondary Function Address",
                            "Copy Secondary Function Name")),
                "combined popup: " + menuNames(menu));
            check(requests.isEmpty(), "opening menu does not navigate");
            for (String name : menuNames(menu)) {
              if (name.startsWith("Copy ")) {
                menuItem(menu, name).doClick(0);
              }
            }
            check(
                copied.equals(List.of("0000000A", "A10", "00000014", "Longer B20")),
                "copy uses the requested side and keeps hexadecimal formatting");
            open = menuItem(menu, "Open Flow Graphs View");
            open.doClick(0);
            check(
                requests.equals(List.of(Pair.make(a.getAddress(), b.getAddress()))),
                "popup navigation uses paired addresses");
            canvas.canvas.setViewPoint(new PointD(1700, 2000));
            menuItem(menu, "Zoom to Function").doClick(0);
            check(
                sameCenter(canvas.canvas.getCenter(), item.getLayout().getCenter()),
                "zoom to popup target");
            var side = tab.getController().view(SECONDARY_GRAPH);
            var single = popup(side, side.node(b), MouseEvent.MOUSE_PRESSED);
            check(
                menuNames(single)
                    .equals(
                        List.of(
                            "Open Flow Graphs View",
                            "Zoom to Function",
                            "Copy Function Address",
                            "Copy Function Name")),
                "side popup: " + menuNames(single));
            check(!side.populateNodeMenu(new JPopupMenu(), a), "reject unrelated node menu");
            menuItem(single, "Copy Function Name").doClick(0);
            check(
                copied.size() == 5 && copied.get(4).equals("Longer B20"), "copy from single side");
            menuItem(single, "Open Flow Graphs View").doClick(0);
            check(
                requests.size() == 2 && requests.get(1).equals(requests.get(0)), "secondary order");
          } finally {
            tab.dispose();
          }
          open.doClick(0);
          check(requests.size() == 2, "stale popup after disposal");
        });
  }

  @Test
  public void unmatchedBlockMenu() throws Exception {
    runOnEdt(
        () -> {
          var graph =
              RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, flow(SECONDARY));
          var data = new FlowGraphViewData(flowOwner(), graph);
          var copied = new ArrayList<String>();
          var tab =
              new SwingGraphTab(
                  new Workspace(),
                  data,
                  null,
                  (l, r) -> {
                    throw new AssertionError();
                  },
                  copied::add);
          try {
            var view = tab.getController().view(COMBINED_GRAPH);
            var pair = graph.getNodes().get(1);
            var item = view.node(pair);
            pair.setX(450);
            var menu = popup(view, item, MouseEvent.MOUSE_RELEASED);
            check(
                menuNames(menu)
                    .equals(List.of("Zoom to Basic Block", "Copy Secondary Basic Block Address")),
                "only present side in block popup: " + menuNames(menu));
            menuItem(menu, "Copy Secondary Basic Block Address").doClick(0);
            check(
                copied.equals(List.of(pair.getAddress(SECONDARY).toHexString())),
                "one-sided block address");
            var history = combinedHistory(tab);
            pair.setSelected(true);
            tab.getController().selectionChanged(COMBINED_GRAPH);
            var saved = history.menuFor(history.getPathForRow(0));
            check(
                menuNames(saved)
                    .equals(
                        List.of(
                            "Copy Primary Basic Block Addresses",
                            "Copy Secondary Basic Block Addresses")),
                "no function actions on a flow history");
            menuItem(saved, "Copy Primary Basic Block Addresses").doClick(0);
            check(copied.size() == 1, "no clipboard write for the absent primary");
            menuItem(saved, "Copy Secondary Basic Block Addresses").doClick(0);
            check(
                copied.get(1).equals(pair.getAddress(SECONDARY).toHexString() + "\n"),
                "copy one-sided saved block");
            pair.setVisible(false);
            menuItem(menu, "Zoom to Basic Block").doClick(0);
            check(
                pair.isVisible()
                    && sameCenter(view.canvas.getCenter(), item.getLayout().getCenter()),
                "block zoom restores hidden row and centers it");
          } finally {
            tab.dispose();
          }
        });
  }

  private static void checkFunctionNavigation(boolean matched) throws Exception {
    var a = function(10, PRIMARY);
    var b = function(matched ? 20 : 10, SECONDARY);
    var match = new FunctionMatchData(1, 10, 20, 1, 1, 0, 0, 0, 0, 0);
    if (matched) {
      a.setMatch(b, match);
      b.setMatch(a, match);
    }
    var primary = new RawCallGraph(List.of(a), List.of(), PRIMARY);
    var secondary = new RawCallGraph(List.of(b), List.of(), SECONDARY);
    var calls =
        RawCombinedCallGraphBuilder.buildCombinedCallgraph(
            new MatchData(matched ? List.of(match) : List.of(), metadata()), primary, secondary);
    var data = new CallGraphViewData(diff(primary, secondary), calls);
    var requests = new ArrayList<Pair<IAddress, IAddress>>();
    var tab =
        new SwingGraphTab(
            new Workspace(), data, null, (left, right) -> requests.add(Pair.make(left, right)));
    try {
      var left = tab.getController().view(PRIMARY_GRAPH);
      var right = tab.getController().view(SECONDARY_GRAPH);
      var combined = tab.getController().view(COMBINED_GRAPH);
      var pair = calls.getCombinedFunction(matched ? a.getAddress() : null, b.getAddress());
      if (!matched) {
        pair.setX(500);
      }
      for (var view : List.of(left, right, combined)) {
        view.canvas.setSize(500, 300);
        view.canvas.doLayout();
      }
      left.canvas.zoomTo(1.75, left.node(a).getLayout().getCenter());
      mouseClick(left, left.node(a), MouseEvent.BUTTON3, 1);
      mouseClick(left, left.node(a), MouseEvent.BUTTON3, 2);
      check(requests.isEmpty(), "right clicks do not open flows");
      activate(left, left.node(a));
      activate(right, right.node(b));
      activate(combined, combined.node(pair));
      var fromLeft = Pair.make(a.getAddress(), matched ? b.getAddress() : null);
      var fromRight = Pair.make(matched ? a.getAddress() : null, b.getAddress());
      check(
          requests.equals(List.of(fromLeft, fromRight, fromRight)),
          matched
              ? "matched address order from all panes"
              : "equal unmatched addresses stay one-sided");
    } finally {
      tab.dispose();
    }
  }

  private static void activate(SwingGraphView view, INode node) {
    view.canvas.zoomTo(1.75, node.getLayout().getCenter());
    mouseClick(view, node, MouseEvent.BUTTON1, 1);
    mouseClick(view, node, MouseEvent.BUTTON1, 2);
  }

  private static JMenu menu(SwingGraphTab tab, String name) {
    var bar = tab.getMenuBar();
    for (int i = 0; i < bar.getMenuCount(); i++) {
      var item = bar.getMenu(i);
      if (name.equals(item.getText())) {
        return item;
      }
    }
    throw new AssertionError("Missing menu: " + name);
  }

  @Test
  public void graphModesDirectionalRangeKeepsIndependentDepths() throws Exception {
    runOnEdt(
        () -> {
          var a = block(1, PRIMARY);
          var b = block(2, PRIMARY);
          var c = block(3, PRIMARY);
          var d = block(4, PRIMARY);
          var e = block(5, PRIMARY);
          var graph =
              new RawFlowGraph(
                  new CAddress(1),
                  "Range",
                  EFunctionType.NORMAL,
                  List.of(a, b, c, d, e),
                  List.of(
                      new RawJump(a, b, EJumpType.JUMP_TRUE),
                      new RawJump(a, b, EJumpType.JUMP_FALSE),
                      new RawJump(b, b, EJumpType.UNCONDITIONAL),
                      new RawJump(b, c, EJumpType.UNCONDITIONAL),
                      new RawJump(c, b, EJumpType.UNCONDITIONAL),
                      new RawJump(c, d, EJumpType.UNCONDITIONAL),
                      new RawJump(e, c, EJumpType.UNCONDITIONAL)),
                  PRIMARY);
          try (var pane = new SwingGraphView(PRIMARY, graph, node -> "Block")) {
            c.setVisible(false);
            check(pane.neighborhood(List.of(b), 0, 0).equals(Set.of(b)), "only the root");
            assertThrows(
                IllegalArgumentException.class,
                () -> pane.neighborhood(List.of(block(2, PRIMARY)), 0, 0));
            assertThrows(
                IllegalArgumentException.class,
                () -> pane.neighborhood(List.of(b, block(2, SECONDARY)), 1, 2));
            check(
                pane.neighborhood(List.of(b), 1, 0).equals(Set.of(a, b, c)),
                "parents through parallel edges");
            check(
                pane.neighborhood(List.of(b), 1, 2).equals(Set.of(a, b, c, d)),
                "no turn at shared parent and child");
            check(
                pane.neighborhood(List.of(a, e), 0, -1).equals(Set.of(a, b, c, d, e)),
                "multiple starts and directed cycle");
            check(
                pane.neighborhood(List.of(b), -1, 0).equals(Set.of(a, b, c, e)),
                "unbounded parents");
            check(!c.isVisible() && !b.isSelected(), "range query leaves display intact");
          }
        });
  }

  @Test
  public void graphModesApplyBrowsingSettingsToLivePanes() throws Exception {
    runOnEdt(
        () -> {
          var side = flow(PRIMARY);
          var graph = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, side, null);
          var data = new FlowGraphViewData(flowOwner(), graph);
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.getLayoutSettings().setAutomaticLayouting(false);
          try (var views = SwingGraphViews.forFlows(data, null)) {
            views.bind(settings);
            var root = side.getBasicBlock(new CAddress(1));
            var child = side.getBasicBlock(new CAddress(2));
            root.setSelected(true);
            views.selectionChanged(PRIMARY_GRAPH);
            settings.getProximitySettings().setProximityBrowsing(true);
            check(!child.isVisible() && root.isVisible(), "zero depth shows only the root");
            GraphSettingsDialogTest.checkBrowsing(settings);
            check(
                child.isVisible() && root.isSelected(), "live settings apply to the selected root");
            for (var role : List.of(PRIMARY_GRAPH, COMBINED_GRAPH, SUPER_GRAPH)) {
              check(
                  views.view(role).canvas.getGraph().getNodes().size() == 2,
                  "linked depth " + role);
            }
          }
        });
  }

  @Test
  public void expansionCountTakesPrecedenceOverCrossingEdge() throws Exception {
    runOnEdt(
        () -> {
          var root = block(1, PRIMARY);
          var shown = block(2, PRIMARY);
          var hidden = block(3, PRIMARY);
          var graph =
              new RawFlowGraph(
                  new CAddress(1),
                  "Expansion",
                  EFunctionType.NORMAL,
                  List.of(root, shown, hidden),
                  List.of(
                      new RawJump(root, shown, EJumpType.JUMP_TRUE),
                      new RawJump(root, hidden, EJumpType.JUMP_FALSE)),
                  PRIMARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, graph, null);
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
          settings.getLayoutSettings().setAutomaticLayouting(false);
          var proximity = settings.getProximitySettings();
          proximity.setProximityBrowsingParents(1);
          proximity.setProximityBrowsingChildren(0);
          try (var views = new SwingGraphViews(model, n -> "Node")) {
            views.bind(settings);
            var pane = views.view(PRIMARY_GRAPH);
            pane.canvas.setSize(640, 480);
            arrange(pane.canvas);
            shown.setY(160);
            shown.setSelected(true);
            views.selectionChanged(PRIMARY_GRAPH);
            proximity.setProximityBrowsing(true);
            var node = pane.node(root);
            var count = node.getLabels().getItem(1);
            var point = count.getLayout().getBounds().getCenter();
            pane.canvas.zoomTo(1.5, point);
            // Expanding exactly one neighbor at a threshold of one needs no confirmation.
            settings.getLayoutSettings().setVisibilityWarningThreshold(1);
            check(
                !hidden.isVisible() && shown.isVisible() && count.getText().equals("1"),
                "crossing edge");
            mouseMove(pane, point);
            mouseClick(pane, point, MouseEvent.BUTTON1, 1, 0);
            check(hidden.isVisible() && shown.isSelected(), "activate count, not underlying edge");
          }
        });
  }

  @Test
  public void graphModesExpandOnlyDistinctHiddenNeighbors() throws Exception {
    runOnEdt(
        () -> {
          var parent = block(1, PRIMARY);
          var root = block(2, PRIMARY);
          var a = block(3, PRIMARY);
          var b = block(4, PRIMARY);
          var grandchild = block(5, PRIMARY);
          var graph =
              new RawFlowGraph(
                  new CAddress(1),
                  "Expansion",
                  EFunctionType.NORMAL,
                  List.of(parent, root, a, b, grandchild),
                  List.of(
                      new RawJump(parent, root, EJumpType.UNCONDITIONAL),
                      new RawJump(root, a, EJumpType.JUMP_TRUE),
                      new RawJump(root, a, EJumpType.JUMP_FALSE),
                      new RawJump(root, b, EJumpType.UNCONDITIONAL),
                      new RawJump(a, grandchild, EJumpType.UNCONDITIONAL)),
                  PRIMARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, graph, null);
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.getLayoutSettings().setAutomaticLayouting(true);
          settings.getLayoutSettings().setVisibilityWarningThreshold(5);
          var proximity = settings.getProximitySettings();
          proximity.setProximityBrowsingParents(0);
          proximity.setProximityBrowsingChildren(0);
          try (var views =
              SwingGraphViews.forFlows(new FlowGraphViewData(flowOwner(), model), null)) {
            views.bind(settings);
            var pane = views.view(PRIMARY_GRAPH);
            pane.canvas.setSize(640, 480);
            pane.canvas.doLayout();
            root.setSelected(true);
            views.selectionChanged(PRIMARY_GRAPH);
            var text = views.selectedText(PRIMARY_GRAPH);
            proximity.setProximityBrowsing(true);
            var node = pane.node(root);
            check(node.getLabels().size() == 3, "one incoming and one outgoing count");
            check(text.equals(views.selectedText(PRIMARY_GRAPH)), "copy excludes expansion counts");
            check(pane.canvas.getGraph().getNodes().size() == 1, "markers are not model nodes");
            var count = node.getLabels().getItem(2);
            check(count.getText().equals("2"), "parallel jumps count one neighbor");
            pane.canvas.zoomTo(1.25, node.getLayout().getCenter());
            var point = count.getLayout().getBounds().getCenter();
            mouseMove(pane, point);
            mouseClick(pane, point, MouseEvent.BUTTON1, 1, 0);
            check(
                root.isSelected()
                    && a.isVisible()
                    && b.isVisible()
                    && !parent.isVisible()
                    && !grandchild.isVisible(),
                "only direct children revealed");
            check(
                node.getLabels().size() == 2 && pane.node(a).getLabels().size() == 2,
                "remaining parent and next child counts");
            check(
                views.view(COMBINED_GRAPH).canvas.getGraph().getNodes().size() == 3
                    && views.view(SUPER_GRAPH).canvas.getGraph().getNodes().size() == 3,
                "linked projection of newly visible nodes");
            settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
            settings.getLayoutSettings().setAutomaticLayouting(false);
            pane.canvas.zoomTo(1.0, node.getLayout().getCenter());
            var incoming = node.getLabels().getItem(1);
            check(incoming.getText().equals("1"), "one hidden parent");
            var before = node.getLayout().toRectD();
            var parentPoint = incoming.getLayout().getBounds().getCenter();
            mouseMove(pane, parentPoint);
            mouseClick(pane, parentPoint, MouseEvent.BUTTON1, 1, InputEvent.SHIFT_DOWN_MASK);
            check(
                parent.isVisible() && !grandchild.isVisible() && node.getLabels().size() == 1,
                "incoming expansion does not follow other edges");
            check(
                before.equals(node.getLayout().toRectD())
                    && views.view(COMBINED_GRAPH).canvas.getGraph().getNodes().size() == 3,
                "manual layout and independent combined pane preserved");
            proximity.setProximityBrowsing(false);
            check(pane.node(a).getLabels().size() == 1 && grandchild.isVisible(), "counts cleared");
          }
        });
  }

  @Test
  public void graphModesInitialSecondaryOnlyAndSearchReveal() throws Exception {
    runOnEdt(
        () -> {
          var entry = block(1, SECONDARY);
          var neighbor = block(2, SECONDARY);
          var last = block(3, SECONDARY);
          var instruction = addInstruction(last, List.of());
          var graph =
              new RawFlowGraph(
                  new CAddress(1),
                  "Secondary",
                  EFunctionType.NORMAL,
                  List.of(last, neighbor, entry),
                  List.of(
                      new RawJump(entry, neighbor, EJumpType.JUMP_TRUE),
                      new RawJump(neighbor, last, EJumpType.UNCONDITIONAL)),
                  SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, graph);
          var data = new FlowGraphViewData(flowOwner(), model);
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.getLayoutSettings().setAutomaticLayouting(true);
          var proximity = settings.getProximitySettings();
          settings.getLayoutSettings().setVisibilityWarningThreshold(3);
          proximity.setAutoProximityBrowsingActivationThreshold(3);
          proximity.setProximityBrowsingChildren(1);
          proximity.setProximityBrowsingParents(0);
          try (var views = SwingGraphViews.forFlows(data, null)) {
            views.bind(settings);
            views.configureViews();
            views.applyInitialLayout();
            check(
                proximity.getProximityBrowsing()
                    && entry.isVisible()
                    && neighbor.isVisible()
                    && !last.isVisible(),
                "threshold includes equality and starts at the entry");
            var canvas = views.view(SECONDARY_GRAPH).canvas;
            canvas.setSize(560, 260);
            canvas.doLayout();
            check(
                canvas.getGraph().getEdges().size() == 1 && !entry.isSelected(),
                "initial edge, no implicit selection");
            check(
                !views.jumpToAddress(SECONDARY, last.getAddress()) && !last.isVisible(),
                "non-instruction address does not reveal a block");
            check(
                views.jumpToAddress(SECONDARY, instruction.getAddress()),
                "jump to filtered instruction block");
            check(
                entry.isVisible()
                    && last.isVisible()
                    && canvas.getGraph().getEdges().size() == 2
                    && views.view(SUPER_GRAPH).canvas.getGraph().getNodes().size() == 3
                    && views.view(COMBINED_GRAPH).canvas.getGraph().getNodes().size() == 3,
                "address navigation adds to the visible region in all linked views");
            neighbor.setSelected(true);
            views.selectionChanged(SECONDARY_GRAPH);
            check(
                !entry.isVisible() && neighbor.isVisible() && last.isVisible(),
                "single sided selection auto-layout");
            proximity.setProximityBrowsingChildren(0);
            check(
                neighbor.isVisible()
                    && !last.isVisible()
                    && canvas.getGraph().getEdges().size() == 0,
                "depth change replaces the visible set");
            neighbor.setSelected(false);
            views.selectionChanged(SECONDARY_GRAPH);
            check(neighbor.isVisible() && !entry.isVisible(), "clear keeps a usable viewport");
            proximity.setProximityBrowsing(false);
            check(
                entry.isVisible() && last.isVisible() && canvas.getGraph().getEdges().size() == 2,
                "show all");
          }
        });
  }

  @Test
  public void graphModesIndependentAndCombinedSources() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var a = data.getRawGraph(PRIMARY).getFunction(new CAddress(1));
          var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
          var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
          var single = data.getCombinedRawGraph().getCombinedFunction(null, lone.getAddress());
          var pair = data.getCombinedRawGraph().getCombinedFunction(a.getAddress(), b.getAddress());
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
          settings.setFocusSide(SECONDARY);
          var proximity = settings.getProximitySettings();
          proximity.setAutoProximityBrowsingActivationThreshold(3);
          var views = SwingGraphViews.forCalls(data);
          try (views) {
            views.bind(settings);
            views.applyInitialLayout();
            check(!proximity.getProximityBrowsing(), "below threshold");
            proximity.setProximityBrowsing(true);
            b.setSelected(true);
            views.selectionChanged(SECONDARY_GRAPH);
            check(
                !lone.isVisible() && a.isVisible() && single.isVisible() && !a.isSelected(),
                "secondary filters independently");
            settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
            single.setSelected(true);
            views.selectionChanged(COMBINED_GRAPH);
            check(
                single.isVisible() && !pair.isVisible() && b.isSelected() && !lone.isSelected(),
                "combined filters independently");
            settings.setGraphSyncMode(EGraphSynchronization.SYNC);
            check(
                lone.isSelected()
                    && lone.isVisible()
                    && !b.isSelected()
                    && !b.isVisible()
                    && !a.isVisible(),
                "relink from combined uses the combined selection");
            // A hidden pair but no visible edges: switching off should not prompt at one.
            settings.getLayoutSettings().setVisibilityWarningThreshold(1);
            proximity.setProximityBrowsing(false);
            check(
                single.isVisible() && pair.isVisible() && a.isVisible() && b.isVisible(),
                "all restored");
          }
          proximity.setProximityBrowsing(true);
          check(a.isVisible() && b.isVisible(), "closed views ignore setting changes");
        });
  }

  @Test
  public void horizontalCombinedRoutesSeparateMatchedAndOneSidedCalls() throws Exception {
    runOnEdt(
        () -> {
          var first = new RawCombinedFunction(function(1, PRIMARY), function(1, SECONDARY));
          var last = new RawCombinedFunction(function(2, PRIMARY), function(2, SECONDARY));
          var lone = new RawCombinedFunction(function(3, PRIMARY), null);
          var edges = new ArrayList<RawCombinedCall>();
          for (var side : ESide.values()) {
            var edge =
                new RawCall(first.getRawNode(side), last.getRawNode(side), new CAddress(3), side);
            edges.add(
                new RawCombinedCall(
                    first, last, side == PRIMARY ? edge : null, side == SECONDARY ? edge : null));
          }
          edges.add(
              new RawCombinedCall(
                  first,
                  last,
                  new RawCall(
                      first.getRawNode(PRIMARY),
                      last.getRawNode(PRIMARY),
                      new CAddress(4),
                      PRIMARY),
                  new RawCall(
                      first.getRawNode(SECONDARY),
                      last.getRawNode(SECONDARY),
                      new CAddress(4),
                      SECONDARY)));
          edges.add(
              new RawCombinedCall(
                  first,
                  lone,
                  new RawCall(
                      first.getRawNode(PRIMARY),
                      lone.getRawNode(PRIMARY),
                      new CAddress(5),
                      PRIMARY),
                  null));
          var graph = new RawCombinedCallGraph(List.of(first, last, lone), edges);
          try (var views = new SwingGraphViews(graph, node -> node.getAddress().toHexString())) {
            var settings = SwingSettingsTest.settings();
            settings.setGraphSyncMode(EGraphSynchronization.SYNC);
            settings.getLayoutSettings().setDefaultGraphLayout(EGraphLayout.HIERARCHICAL);
            settings.getLayoutSettings().setHierarchicOrientation(ELayoutOrientation.HORIZONTAL);
            views.bind(settings);
            views.layout(COMBINED_GRAPH);
            var combined = views.view(COMBINED_GRAPH);
            int[] expectedSource = {1, -1, 0, 1};
            int[] expectedTarget = {1, -1, 0, 0};
            for (int i = 0; i < edges.size(); i++) {
              var edge = combined.edge(edges.get(i));
              var a = edge.getSourceNode().getLayout();
              var b = edge.getTargetNode().getLayout();
              double source =
                  (edge.getSourcePort().getLocation().getY() - a.getCenter().getY())
                      / a.getHeight();
              double target =
                  (edge.getTargetPort().getLocation().getY() - b.getCenter().getY())
                      / b.getHeight();
              check(
                  Math.abs(source - expectedSource[i] / 3.0) < 1.0 / 6,
                  "source region for edge " + i + ": " + source);
              check(
                  Math.abs(target - expectedTarget[i] / 3.0) < .0001,
                  "target region for edge " + i + ": " + target);
            }
            var paired = combined.edge(edges.get(0)).getSourcePort().getLocation();
            var separate = combined.edge(edges.get(3)).getSourcePort().getLocation();
            check(paired.getY() < separate.getY(), "paired links stay near the shared band");
          }
        });
  }

  @Test
  public void combinedRoutesKeepNestedBypassesOnTheOutsideOfTheirBranch() throws Exception {
    runOnEdt(
        () -> {
          for (var side : ESide.values()) {
            for (boolean bypassFirst : new boolean[] {true, false}) {
              var entry = block(1, side);
              var state =
                  side == PRIMARY ? EMatchState.PRIMARY_UNMATCHED : EMatchState.SECONDRAY_UNMATCHED;
              var fork = block(2, side).clone(state);
              var step = block(3, side).clone(state);
              var exit = block(4, side).clone(state);
              var address = new CAddress(1);
              var bypassJump = new RawJump(entry, exit, EJumpType.JUMP_FALSE);
              var next = new RawJump(entry, fork, EJumpType.JUMP_TRUE);
              var branch =
                  new RawFlowGraph(
                      address,
                      "Nested",
                      EFunctionType.NORMAL,
                      List.of(entry, fork, step, exit),
                      List.of(
                          bypassFirst ? bypassJump : next,
                          bypassFirst ? next : bypassJump,
                          new RawJump(fork, step, EJumpType.JUMP_TRUE),
                          new RawJump(fork, exit, EJumpType.JUMP_FALSE),
                          new RawJump(step, exit, EJumpType.UNCONDITIONAL)),
                      side);
              var other = side == PRIMARY ? SECONDARY : PRIMARY;
              var single =
                  new RawFlowGraph(
                      address,
                      "Single",
                      EFunctionType.NORMAL,
                      List.of(block(1, other)),
                      List.of(),
                      other);
              var match = match(1).withBasicBlockMatches(List.of(pair(1)));
              var model =
                  RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
                      match, side == PRIMARY ? branch : single, side == PRIMARY ? single : branch);
              try (var views = new SwingGraphViews(model, node -> "Block")) {
                var settings = SwingSettingsTest.settings();
                settings.setGraphSyncMode(EGraphSynchronization.SYNC);
                var layout = settings.getLayoutSettings();
                layout.setDefaultGraphLayout(EGraphLayout.HIERARCHICAL);
                layout.setHierarchicOrientation(ELayoutOrientation.HORIZONTAL);
                views.bind(settings);
                views.layout(COMBINED_GRAPH);
                var combined = views.view(COMBINED_GRAPH);
                var jumps = model.getEdges();
                var bypass = combined.edge(jumps.get(bypassFirst ? 0 : 1));
                var continuation = combined.edge(jumps.get(bypassFirst ? 1 : 0));
                int sign = side == PRIMARY ? 1 : -1;
                check(
                    sign * bypass.getSourcePort().getLocation().getY()
                        > sign * continuation.getSourcePort().getLocation().getY(),
                    side + " bypass leaves outside the continuing branch");
                double outside = sign * bypass.getTargetPort().getLocation().getY();
                for (var inner : jumps.subList(3, 5)) {
                  check(
                      outside > sign * combined.edge(inner).getTargetPort().getLocation().getY(),
                      side + " bypass stays outside the inner paths at the exit");
                }
              }
            }
          }
        });
  }

  @Test
  public void combinedRoutesOrderBranchesBySideAtSplitsAndJoins() throws Exception {
    runOnEdt(
        () -> {
          for (boolean join : new boolean[] {false, true}) {
            for (var order : List.of(List.of(PRIMARY, SECONDARY), List.of(SECONDARY, PRIMARY))) {
              var root = new RawCombinedFunction(function(1, PRIMARY), function(1, SECONDARY));
              var nodes = new ArrayList<RawCombinedFunction>();
              nodes.add(root);
              var calls = new ArrayList<RawCombinedCall>();
              for (var side : order) {
                int i = nodes.size() + 1;
                var leaf = new RawCombinedFunction(function(i, PRIMARY), function(i, SECONDARY));
                nodes.add(leaf);
                var from = join ? leaf : root;
                var to = join ? root : leaf;
                var call =
                    new RawCall(from.getRawNode(side), to.getRawNode(side), new CAddress(i), side);
                calls.add(
                    new RawCombinedCall(
                        from, to, side == PRIMARY ? call : null, side == SECONDARY ? call : null));
              }
              var model = new RawCombinedCallGraph(nodes, calls);
              try (var views =
                  new SwingGraphViews(model, node -> node.getAddress().toHexString())) {
                var settings = SwingSettingsTest.settings();
                settings.setGraphSyncMode(EGraphSynchronization.SYNC);
                var layout = settings.getLayoutSettings();
                layout.setDefaultGraphLayout(EGraphLayout.HIERARCHICAL);
                layout.setHierarchicOrientation(ELayoutOrientation.HORIZONTAL);
                views.bind(settings);
                var combined = views.view(COMBINED_GRAPH);
                for (boolean orthogonal : new boolean[] {false, true}) {
                  layout.setHierarchicalOrthogonalEdgeRouting(orthogonal);
                  views.layout(COMBINED_GRAPH);
                  var a = route(combined.edge(calls.get(0)));
                  var b = route(combined.edge(calls.get(1)));
                  for (int i = 1; i < a.size(); i++) {
                    for (int j = 1; j < b.size(); j++) {
                      check(
                          !Line2D.linesIntersect(
                              a.get(i - 1).getX(), a.get(i - 1).getY(),
                              a.get(i).getX(), a.get(i).getY(),
                              b.get(j - 1).getX(), b.get(j - 1).getY(),
                              b.get(j).getX(), b.get(j).getY()),
                          "crossing at " + (join ? "join" : "split") + " in " + order);
                    }
                  }
                }
              }
            }
          }
        });
  }

  @Test
  public void combinedRoutesPreserveOrderWithinOneSideOfAFanOut() throws Exception {
    runOnEdt(
        () -> {
          var root = new RawCombinedFunction(function(1, PRIMARY), function(1, SECONDARY));
          var nodes = new ArrayList<RawCombinedFunction>();
          nodes.add(root);
          var calls = new ArrayList<RawCombinedCall>();
          for (int i = 2; i <= 4; i++) {
            var leaf = new RawCombinedFunction(function(i, PRIMARY), function(i, SECONDARY));
            nodes.add(leaf);
            var call =
                new RawCall(
                    root.getRawNode(PRIMARY), leaf.getRawNode(PRIMARY), new CAddress(i), PRIMARY);
            calls.add(new RawCombinedCall(root, leaf, call, null));
          }
          var model = new RawCombinedCallGraph(nodes, calls);
          try (var views = new SwingGraphViews(model, node -> node.getAddress().toHexString())) {
            var settings = SwingSettingsTest.settings();
            settings.setGraphSyncMode(EGraphSynchronization.SYNC);
            settings.getLayoutSettings().setDefaultGraphLayout(EGraphLayout.HIERARCHICAL);
            settings.getLayoutSettings().setHierarchicOrientation(ELayoutOrientation.HORIZONTAL);
            views.bind(settings);
            views.layout(COMBINED_GRAPH);
            var combined = views.view(COMBINED_GRAPH);
            var ports = new TreeMap<Double, Double>();
            for (var call : calls) {
              var edge = combined.edge(call);
              ports.put(
                  edge.getTargetNode().getLayout().getCenter().getY(),
                  edge.getSourcePort().getLocation().getY());
            }
            check(ports.size() == calls.size(), "distinct destinations");
            double previous = Double.NEGATIVE_INFINITY;
            for (double port : ports.values()) {
              check(port > previous, "ports follow destination order within the primary band");
              previous = port;
            }
          }
        });
  }

  @Test
  public void combinedRoutesKeepReturnPathsClearOfTheForwardJump() throws Exception {
    runOnEdt(
        () -> {
          for (var side : ESide.values()) {
            for (boolean forwardFirst : new boolean[] {true, false}) {
              for (boolean detour : new boolean[] {false, true}) {
                var a = block(1, side);
                var state =
                    side == PRIMARY
                        ? EMatchState.PRIMARY_UNMATCHED
                        : EMatchState.SECONDRAY_UNMATCHED;
                var b = block(2, side).clone(state);
                var forward =
                    new RawJump(a, b, detour ? EJumpType.JUMP_TRUE : EJumpType.UNCONDITIONAL);
                var back = new RawJump(b, a, EJumpType.UNCONDITIONAL);
                var address = new CAddress(1);
                var blocks = new ArrayList<>(List.of(a, b));
                var paths =
                    new ArrayList<>(forwardFirst ? List.of(forward, back) : List.of(back, forward));
                if (detour) {
                  var c = block(3, side).clone(state);
                  blocks.add(c);
                  paths.add(new RawJump(a, c, EJumpType.JUMP_FALSE));
                  paths.add(new RawJump(c, b, EJumpType.UNCONDITIONAL));
                }
                var branch =
                    new RawFlowGraph(address, "Pair", EFunctionType.NORMAL, blocks, paths, side);
                var other = side == PRIMARY ? SECONDARY : PRIMARY;
                var single = block(1, other);
                var selfJump = new RawJump(single, single, EJumpType.UNCONDITIONAL);
                var loop =
                    new RawFlowGraph(
                        address,
                        "Loop",
                        EFunctionType.NORMAL,
                        List.of(single),
                        List.of(selfJump),
                        other);
                var model =
                    RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
                        match(1).withBasicBlockMatches(List.of(pair(1))),
                        side == PRIMARY ? branch : loop,
                        side == PRIMARY ? loop : branch);
                try (var views = new SwingGraphViews(model, node -> "Block")) {
                  var settings = SwingSettingsTest.settings();
                  settings.setGraphSyncMode(EGraphSynchronization.SYNC);
                  var layout = settings.getLayoutSettings();
                  layout.setDefaultGraphLayout(EGraphLayout.HIERARCHICAL);
                  layout.setHierarchicOrientation(ELayoutOrientation.HORIZONTAL);
                  views.bind(settings);
                  var combined = views.view(COMBINED_GRAPH);
                  var jumps = new IdentityHashMap<RawJump, IEdge>();
                  for (var jump : model.getEdges()) {
                    jumps.put(
                        jump.getPrimaryEdge() != null
                            ? jump.getPrimaryEdge()
                            : jump.getSecondaryEdge(),
                        combined.edge(jump));
                  }
                  var first = jumps.get(forward);
                  var second = jumps.get(back);
                  var self = jumps.get(selfJump);
                  for (boolean orthogonal : new boolean[] {false, true}) {
                    layout.setHierarchicalOrthogonalEdgeRouting(orthogonal);
                    views.layout(COMBINED_GRAPH);
                    double left =
                        first.getSourcePort().getLocation().getY()
                            - second.getTargetPort().getLocation().getY();
                    double right =
                        first.getTargetPort().getLocation().getY()
                            - second.getSourcePort().getLocation().getY();
                    check(left * right > 0, side + " reciprocal jumps keep their relative order");
                    var box = self.getSourceNode().getLayout();
                    var points = route(self);
                    check(
                        points.stream().allMatch(p -> p.getY() <= box.getY() + 0.001)
                            && points.stream().anyMatch(p -> p.getY() < box.getY() - 0.001),
                        side + " loop stays above the block and clear of ordinary ports");
                  }
                }
              }
            }
          }
        });
  }

  @Test
  public void combinedRoutesShareSlotsWithReversedEdges() throws Exception {
    runOnEdt(
        () -> {
          var a = new RawCombinedFunction(function(1, PRIMARY), function(1, SECONDARY));
          var b = new RawCombinedFunction(function(2, PRIMARY), function(2, SECONDARY));
          var c = new RawCombinedFunction(function(3, PRIMARY), function(3, SECONDARY));
          var calls = new ArrayList<RawCombinedCall>();
          for (var from : List.of(a, b, c)) {
            var to = from == a ? b : from == b ? c : a;
            for (var side : ESide.values()) {
              var call =
                  new RawCall(
                      from.getRawNode(side), to.getRawNode(side), new CAddress(calls.size()), side);
              calls.add(
                  new RawCombinedCall(
                      from, to, side == PRIMARY ? call : null, side == SECONDARY ? call : null));
            }
          }
          var model = new RawCombinedCallGraph(List.of(a, b, c), calls);
          try (var views = new SwingGraphViews(model, node -> node.getAddress().toHexString())) {
            var settings = SwingSettingsTest.settings();
            settings.setGraphSyncMode(EGraphSynchronization.SYNC);
            var layout = settings.getLayoutSettings();
            layout.setDefaultGraphLayout(EGraphLayout.HIERARCHICAL);
            views.bind(settings);
            var combined = views.view(COMBINED_GRAPH);
            for (var orientation : ELayoutOrientation.values()) {
              layout.setHierarchicOrientation(orientation);
              views.layout(COMBINED_GRAPH);
              boolean horizontal = orientation == ELayoutOrientation.HORIZONTAL;
              int sharedSides = 0;
              for (var node : combined.canvas.getGraph().getNodes()) {
                var box = node.getLayout();
                var before = new ArrayList<Double>();
                var after = new ArrayList<Double>();
                for (var edge : combined.canvas.getGraph().edgesAt(node)) {
                  var port =
                      edge.getSourceNode() == node ? edge.getSourcePort() : edge.getTargetPort();
                  var point = port.getLocation();
                  double offset =
                      horizontal
                          ? (point.getY() - box.getCenter().getY()) / box.getHeight()
                          : (point.getX() - box.getCenter().getX()) / box.getWidth();
                  double side =
                      horizontal
                          ? (point.getX() - box.getCenter().getX()) / box.getWidth()
                          : (point.getY() - box.getCenter().getY()) / box.getHeight();
                  check(Math.abs(Math.abs(side) - .5) < .001, "port is on the layer-facing side");
                  boolean reversed = (edge.getSourceNode() == node) != (side > 0);
                  if (horizontal && reversed) {
                    var call = (RawCombinedCall) edge.getTag();
                    double expected = call.getPrimaryEdge() != null ? 7.0 / 18 : -7.0 / 18;
                    check(Math.abs(offset - expected) < .001, "back edges use the outside slots");
                  }
                  (side > 0 ? after : before).add(offset);
                }
                // Both ends of the reversed edge share a face with a forward edge.
                var offsets = before.isEmpty() ? after : before;
                if (offsets.size() == 4) {
                  offsets.sort(null);
                  double[] expected =
                      horizontal
                          ? new double[] {-7.0 / 18, -5.0 / 18, 5.0 / 18, 7.0 / 18}
                          : new double[] {-.1, -1.0 / 30, 1.0 / 30, .1};
                  for (int i = 0; i < expected.length; i++) {
                    check(
                        Math.abs(offsets.get(i) - expected[i]) < .001,
                        orientation + " separate shared ports: " + offsets);
                  }
                  sharedSides++;
                }
              }
              check(sharedSides == 2, "cycle has two shared sides");
            }
          }
        });
  }

  @Test
  public void initialLayoutMatchesSynchronousRoutes() throws Exception {
    for (var sync : EGraphSynchronization.values()) {
      for (var type : EGraphLayout.values()) {
        var reference = layoutFixture(sync, type);
        var worker = layoutFixture(sync, type);
        try {
          runOnEdt(reference::applyInitialLayout);
          worker.applyInitialLayout();
          runOnEdt(
              () -> {
                for (var role : EGraph.values()) {
                  var a = reference.view(role).canvas.getGraph();
                  var b = worker.view(role).canvas.getGraph();
                  for (int i = 0; i < a.getNodes().size(); i++) {
                    var expected = a.getNodes().getItem(i).getLayout();
                    var actual = b.getNodes().getItem(i).getLayout();
                    check(
                        expected.toRectD().equals(actual.toRectD()),
                        type + " " + role + " positions " + expected + " vs " + actual);
                  }
                  check(
                      route(a.getEdges().getItem(0)).equals(route(b.getEdges().getItem(0))),
                      type + " " + role + " routes");
                }
              });
        } finally {
          runOnEdt(
              () -> {
                reference.close();
                worker.close();
              });
        }
      }
    }
  }

  private static SwingGraphViews layoutFixture(EGraphSynchronization sync, EGraphLayout type)
      throws Exception {
    var function = match(1);
    function.loadBasicBlockMatches(List.of(pair(1), pair(2)));
    var graph =
        RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
            function, flow(PRIMARY), flow(SECONDARY));
    return ViewTabPanelInitializer.onEdt(
        () -> {
          var views = new SwingGraphViews(graph, n -> "Node");
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(sync);
          settings.getLayoutSettings().setDefaultGraphLayout(type);
          settings.getLayoutSettings().setAutomaticLayouting(true);
          views.bind(settings);
          return views;
        });
  }

  @Test
  public void automaticLayoutReplacesBothPendingSidesAndRejectsLateResults() throws Exception {
    var views = layoutFixture(EGraphSynchronization.ASYNC, EGraphLayout.HIERARCHICAL);
    try {
      var ready = new CountDownLatch(1);
      runOnEdt(
          () -> {
            for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH)) {
              var graph = views.view(role).canvas.getGraph();
              var canvas = views.view(role).canvas;
              canvas.setSize(400, 240);
              arrange(canvas);
              canvas.setViewPoint(new PointD(9000, 9000));
              var node = graph.getNodes().getItem(0);
              graph.setNodeLayout(node, new RectD(-799, 0, 80, 40));
            }
            views.scheduleLayout(List.of(PRIMARY_GRAPH));
            var replacement = views.scheduleLayout(List.of(SECONDARY_GRAPH));
            replacement.addPropertyChangeListener(
                event -> {
                  if (event.getNewValue() == javax.swing.SwingWorker.StateValue.DONE) {
                    ready.countDown();
                  }
                });
          });
      check(ready.await(10, TimeUnit.SECONDS), "automatic layout never completed");
      var stopped = new CountDownLatch(1);
      runOnEdt(
          () -> {
            for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH)) {
              var graph = views.view(role).canvas.getGraph();
              check(graph.getNodes().getItem(0).getLayout().getX() != -799, "pending side " + role);
              var pane = views.view(role);
              check(
                  pane.canvas.getViewport().contains(pane.graphBounds(), .001),
                  "automatic fit " + role);
            }
            var late = views.scheduleLayout(List.of(PRIMARY_GRAPH));
            late.addPropertyChangeListener(
                event -> {
                  if (event.getNewValue() == javax.swing.SwingWorker.StateValue.DONE) {
                    stopped.countDown();
                  }
                });
            views.close();
          });
      check(stopped.await(10, TimeUnit.SECONDS), "late worker completion after close");
    } finally {
      runOnEdt(views::close);
    }
  }

  @Test
  public void animatedLayoutKeepsLinkedFramesAndMatchesInstantRoutes() throws Exception {
    for (var sync : EGraphSynchronization.values()) {
      for (var type : EGraphLayout.values()) {
        var instant = layoutFixture(sync, type);
        var animated = layoutFixture(sync, type);
        runOnEdt(
            () -> {
              try (instant;
                  animated) {
                for (var views : List.of(instant, animated)) {
                  var left = views.view(PRIMARY_GRAPH);
                  var right = views.view(SECONDARY_GRAPH);
                  var combined = views.view(COMBINED_GRAPH);
                  var shared = views.view(SUPER_GRAPH);
                  var panes = List.of(left, right, combined, shared);
                  for (var pane : panes) {
                    pane.canvas.setSize(pane == left ? 480 : 700, 400);
                    pane.canvas.doLayout();
                    var graph = pane.canvas.getGraph();
                    var n = graph.getNodes().getItem(0);
                    var box = n.getLayout();
                    graph.setNodeLayout(n, new RectD(-500.5, 10, box.getWidth(), box.getHeight()));
                  }
                  boolean linked = sync == EGraphSynchronization.SYNC;
                  combined.canvas.setViewPoint(new PointD(9000, 9000));
                  var combinedBefore = combined.canvas.getViewport();
                  var targets = linked ? List.of(shared, combined) : List.of(left);
                  var settings = SwingSettingsTest.settings().getLayoutSettings();
                  settings.setDefaultGraphLayout(type);
                  var layout =
                      new SwingGraphLayout(
                          panes,
                          targets,
                          SwingGraphLayout.create(settings, linked),
                          linked ? combined : null);
                  layout.execute();
                  var motion = views.applyLayout(PRIMARY_GRAPH, layout, views == instant ? 0 : 5);
                  check(!layout.commit(), "layout result reused");
                  if (views == instant) {
                    check(motion == null, "animation disabled");
                  } else {
                    var expected =
                        instant.view(PRIMARY_GRAPH).canvas.getGraph().getNodes().getItem(0);
                    var moving = left.canvas.getGraph().getNodes().getItem(0);
                    var peer = right.canvas.getGraph().getNodes().getItem(0);
                    var previous = left.canvas.getViewport();
                    motion.advance(.5);
                    check(!previous.equals(left.canvas.getViewport()), "camera moved with layout");
                    if (linked) {
                      check(
                          sameCenter(left.canvas.getCenter(), right.canvas.getCenter())
                              && left.canvas.getZoom() == right.canvas.getZoom(),
                          "linked cameras at midpoint");
                    }
                    check(
                        Math.abs(
                                moving.getLayout().getX()
                                    - (expected.getLayout().getX() - 500.5) / 2)
                            < .001,
                        "interpolated position " + type + " " + moving.getLayout().getX());
                    check(
                        linked
                            ? moving.getLayout().toRectD().equals(peer.getLayout().toRectD())
                            : peer.getLayout().getX() == -500.5,
                        "peer at midpoint");
                    views.setTabActive(false);
                    motion.advance(.25);
                  }
                  check(
                      linked
                          ? combined.canvas.getViewport().contains(combined.graphBounds(), .001)
                          : combined.canvas.getViewport().equals(combinedBefore),
                      "fit the hidden combined view only when it was laid out: " + type);
                }
                for (var role : EGraph.values()) {
                  var a = instant.view(role).canvas.getGraph();
                  var b = animated.view(role).canvas.getGraph();
                  var expectedViewport = instant.view(role).canvas.getViewport();
                  var actualViewport = animated.view(role).canvas.getViewport();
                  check(
                      sameCenter(expectedViewport.getCenter(), actualViewport.getCenter())
                          && Math.abs(expectedViewport.getWidth() - actualViewport.getWidth())
                              < 1e-9
                          && Math.abs(expectedViewport.getHeight() - actualViewport.getHeight())
                              < 1e-9,
                      "final viewport "
                          + role
                          + " "
                          + type
                          + " "
                          + sync
                          + " "
                          + expectedViewport
                          + " vs "
                          + actualViewport);
                  for (int i = 0; i < a.getNodes().size(); i++) {
                    check(
                        a.getNodes()
                            .getItem(i)
                            .getLayout()
                            .toRectD()
                            .equals(b.getNodes().getItem(i).getLayout().toRectD()),
                        "end position " + role);
                  }
                  check(
                      route(a.getEdges().getItem(0)).equals(route(b.getEdges().getItem(0))),
                      "final route " + role + " " + type);
                }
              }
            });
      }
    }
  }

  @Test
  public void cameraNavigationKeepsUnequalPanesLinkedAndStopsOnInputOrClose() throws Exception {
    for (var sync : EGraphSynchronization.values()) {
      var views = layoutFixture(sync, EGraphLayout.HIERARCHICAL);
      runOnEdt(
          () -> {
            try (views) {
              var left = views.view(PRIMARY_GRAPH);
              var right = views.view(SECONDARY_GRAPH);
              left.canvas.setSize(611, 300);
              right.canvas.setSize(407, 260);
              arrange(left.canvas);
              arrange(right.canvas);
              var from = new PointD(-15.25, 80.5);
              var to = new PointD(230.75, 321.5);
              views.navigate(PRIMARY_GRAPH, from, 1, 0);
              var previous = right.canvas.getViewport();
              var motion = views.navigate(PRIMARY_GRAPH, to, 2, 5);
              motion.advance(.5);
              check(Math.abs(left.canvas.getZoom() - 1.5) < .001, "navigation intermediate zoom");
              if (sync == EGraphSynchronization.SYNC) {
                check(
                    left.canvas.getCenter().distanceTo(right.canvas.getCenter()) < .001,
                    "navigation mirrors the center, not the pane origin");
              } else {
                check(previous.equals(right.canvas.getViewport()), "independent navigation");
              }
              motion.advance(1);
              check(left.canvas.getCenter().distanceTo(to) < .001, "exact destination");
              var interrupted = views.navigate(PRIMARY_GRAPH, from, 1, 4);
              interrupted.advance(.25);
              wheel(left, 0);
              var actual = left.canvas.getViewport();
              interrupted.advance(1);
              check(actual.equals(left.canvas.getViewport()), "wheel cancels stale camera motion");
              var closing = views.navigate(PRIMARY_GRAPH, to, 1.25, 4);
              views.close();
              closing.advance(1);
            }
          });
    }
  }

  @Test
  public void animatedLayoutTimerCommitsOnlyFinalPositions() throws Exception {
    var views = layoutFixture(EGraphSynchronization.SYNC, EGraphLayout.HIERARCHICAL);
    var finished = new CountDownLatch(1);
    try {
      runOnEdt(
          () -> {
            var primary = views.view(PRIMARY_GRAPH);
            var shared = views.view(SUPER_GRAPH);
            var combined = views.view(COMBINED_GRAPH);
            var targets = List.of(shared, combined);
            var raw = (RawBasicBlock) primary.canvas.getGraph().getNodes().getItem(0).getTag();
            raw.setX(-500);
            var graph = shared.canvas.getGraph();
            var first = graph.getNodes().getItem(0);
            graph.setNodeLayout(first, new RectD(-500, 0, 60, 40));
            var layout = new SwingGraphLayout(targets, targets, new HierarchicalLayout());
            layout.execute();
            graph.addNodeLayoutChangedListener(
                (sender, item, old) -> {
                  if (item == first) {
                    check(raw.getX() == -500, "intermediate geometry leaked to model");
                    SwingUtilities.invokeLater(
                        () -> {
                          if (raw.getX() != -500 && raw.getX() == first.getLayout().getX()) {
                            finished.countDown();
                          }
                        });
                  }
                });
            views.applyLayout(PRIMARY_GRAPH, layout, 1);
          });
      check(finished.await(5, TimeUnit.SECONDS), "timer did not store final node positions");
    } finally {
      runOnEdt(views::close);
    }
  }

  @Test
  public void animatedLayoutRejectsStaleFramesAndClosure() throws Exception {
    var views = layoutFixture(EGraphSynchronization.SYNC, EGraphLayout.CIRCULAR);
    runOnEdt(
        () -> {
          try {
            var shared = views.view(SUPER_GRAPH);
            var combined = views.view(COMBINED_GRAPH);
            var targets = List.of(shared, combined);
            var stale = new SwingGraphLayout(targets, targets, new CircularLayout());
            stale.execute();
            shared.invalidateLayout();
            check(views.applyLayout(COMBINED_GRAPH, stale, 1) == null, "stale animation rejected");
            var layout = new SwingGraphLayout(targets, targets, new CircularLayout());
            layout.execute();
            var motion = views.applyLayout(COMBINED_GRAPH, layout, 1);
            motion.advance(.5);
            views.close();
            motion.advance(1);
            check(combined.canvas.getGraph().getNodes().size() == 0, "late tick after close");
          } finally {
            views.close();
          }
        });
  }

  @Test
  public void initialLayoutRejectsStaleAndFailedResults() throws Exception {
    var views = layoutFixture(EGraphSynchronization.SYNC, EGraphLayout.HIERARCHICAL);
    try {
      var first = ViewTabPanelInitializer.onEdt(() -> views.view(PRIMARY_GRAPH));
      var second = ViewTabPanelInitializer.onEdt(() -> views.view(SECONDARY_GRAPH));
      var shared = ViewTabPanelInitializer.onEdt(() -> views.view(SUPER_GRAPH));
      var combined = ViewTabPanelInitializer.onEdt(() -> views.view(COMBINED_GRAPH));
      var panes = List.of(first, second, shared, combined);
      var targets = List.of(shared, combined);
      var original =
          ViewTabPanelInitializer.onEdt(
              () -> shared.canvas.getGraph().getNodes().getItem(0).getLayout().toRectD());
      var calls = new AtomicInteger();
      var failure = new IllegalStateException("second layout");
      var failing =
          ViewTabPanelInitializer.onEdt(
              () ->
                  new SwingGraphLayout(
                      panes,
                      targets,
                      graph -> {
                        check(
                            !SwingUtilities.isEventDispatchThread(), "calculation ran on the EDT");
                        if (calls.incrementAndGet() == 2) {
                          throw failure;
                        }
                        new HierarchicalLayout().applyLayout(graph);
                      }));
      check(
          assertThrows(IllegalStateException.class, failing::execute) == failure,
          "algorithm failure propagated");
      runOnEdt(() -> check(!failing.commit(), "partially computed layout rejected"));
      var cancelled =
          ViewTabPanelInitializer.onEdt(
              () ->
                  new SwingGraphLayout(
                      panes,
                      targets,
                      graph -> {
                        throw new AssertionError("cancelled algorithm started");
                      }));
      cancelled.cancel();
      cancelled.execute();
      runOnEdt(() -> check(cancelled.wasCanceled() && !cancelled.commit(), "cancelled result"));
      var completed =
          ViewTabPanelInitializer.onEdt(
              () -> new SwingGraphLayout(panes, targets, new HierarchicalLayout()));
      completed.execute();
      runOnEdt(
          () -> {
            completed.cancel();
            check(!completed.commit(), "cancellation between calculation and commit");
          });
      var layout =
          ViewTabPanelInitializer.onEdt(
              () -> new SwingGraphLayout(panes, targets, new HierarchicalLayout()));
      layout.execute();
      runOnEdt(
          () -> {
            var node = first.canvas.getGraph().getNodes().getItem(0);
            first.canvas.getGraph().setNodeLayout(node, new RectD(300, 50, 40, 20));
            check(!layout.commit(), "stale linked result rejected");
            check(
                node.getLayout().getX() == 300
                    && shared
                        .canvas
                        .getGraph()
                        .getNodes()
                        .getItem(0)
                        .getLayout()
                        .toRectD()
                        .equals(original),
                "no partial layout applied");
          });
      var relinked =
          ViewTabPanelInitializer.onEdt(
              () -> new SwingGraphLayout(panes, targets, new HierarchicalLayout()));
      relinked.execute();
      runOnEdt(
          () -> {
            views.setSynchronized(false);
            check(!relinked.commit(), "stale synchronization mode");
          });
      var closing =
          ViewTabPanelInitializer.onEdt(
              () -> new SwingGraphLayout(panes, targets, new HierarchicalLayout()));
      runOnEdt(views::close);
      closing.execute();
      runOnEdt(() -> check(!closing.commit(), "closed layout ignored"));
    } finally {
      runOnEdt(views::close);
    }
  }

  @Test
  public void graphModesRelinkGeometryAndCameras() throws Exception {
    runOnEdt(
        () -> {
          var match = match(1);
          match.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, left, right);
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
          settings.setFocusSide(SECONDARY);
          settings.getLayoutSettings().setAutomaticLayouting(true);
          try (var views = new SwingGraphViews(model, n -> "Block")) {
            views.bind(settings);
            var a = views.view(PRIMARY_GRAPH);
            var b = views.view(SECONDARY_GRAPH);
            a.canvas.setSize(420, 280);
            b.canvas.setSize(650, 310);
            a.canvas.doLayout();
            b.canvas.doLayout();
            views.layout(PRIMARY_GRAPH);
            views.layout(SECONDARY_GRAPH);
            left.getNodes().get(0).setX(-500);
            right.getNodes().get(0).setX(500);
            a.canvas.zoomTo(0.5, new PointD(14.5, 20));
            b.canvas.zoomTo(1.25, new PointD(98.25, 204));
            var center = b.canvas.getCenter();
            settings.setGraphSyncMode(EGraphSynchronization.SYNC);
            check(
                a.canvas.getZoom() == 1.25
                    && b.canvas.getZoom() == 1.25
                    && sameCenter(center, a.canvas.getCenter())
                    && sameCenter(center, b.canvas.getCenter()),
                "relink adopts focused camera");
            for (int i = 0; i < 2; i++) {
              check(
                  a.node(left.getNodes().get(i))
                      .getLayout()
                      .toRectD()
                      .equals(b.node(right.getNodes().get(i)).getLayout().toRectD()),
                  "restored shared coordinates");
            }
            check(
                route(a.edge(left.getEdges().get(0)))
                    .equals(route(b.edge(right.getEdges().get(0)))),
                "restored shared edge routes");
            views.pan(PRIMARY_GRAPH, 1, -1);
            check(sameCenter(a.canvas.getCenter(), b.canvas.getCenter()), "pan after relink");
            views.zoom(SECONDARY_GRAPH, true);
            check(
                a.canvas.getZoom() == b.canvas.getZoom()
                    && sameCenter(a.canvas.getCenter(), b.canvas.getCenter()),
                "zoom after relink");
            settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
            settings.getLayoutSettings().setAutomaticLayouting(false);
            left.getNodes().get(0).setX(-900);
            settings.setGraphSyncMode(EGraphSynchronization.SYNC);
            check(
                a.node(left.getNodes().get(0)).getLayout().getX() == -900,
                "relink respects manual layout");
          }
        });
  }

  private static JButton toolbarButton(JToolBar bar, String tip) {
    return controls(bar, JButton.class).stream()
        .filter(button -> tip.equals(button.getToolTipText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing toolbar button: " + tip));
  }

  @Test
  public void debugPreviewTracksOnlyTheCurrentSharedGraph() throws Exception {
    runOnEdt(
        () -> {
          try (var first = SwingGraphViews.forCalls(callsWithUnmatchedPeer());
              var second = SwingGraphViews.forCalls(callsWithUnmatchedPeer())) {
            var panel = new SuperGraphPanel();
            panel.setSize(640, 480);
            arrange(panel);
            var preview = (com.yworks.yfiles.view.GraphComponent) panel.getComponent(0);
            for (var views : List.of(first, second)) {
              var shared = views.view(SUPER_GRAPH).canvas;
              var before = shared.getViewport();
              panel.showGraph(shared.getGraph());
              check(
                  preview.getGraph() == shared.getGraph() && preview.getInputMode() == null,
                  "inspect the shared graph without graph input");
              preview.setZoom(1.75);
              check(
                  shared.getViewport().equals(before) && shared.getParent() == null,
                  "inspection must not move or reparent the layout canvas");
            }
            panel.detach();
            check(
                preview.getGraph().getNodes().size() == 0
                    && second.view(SUPER_GRAPH).canvas.getGraph().getNodes().size() == 2,
                "closing the preview releases the graph without clearing it");
          }
        });
  }

  @Test
  public void graphToolbarCommandsFollowTheLoadedTab() throws Exception {
    runOnEdt(
        () -> {
          var tab =
              new SwingGraphTab(new Workspace(), callsWithUnmatchedPeer(), null, (a, b) -> {});
          try {
            var toolbar = (JToolBar) tab.getComponent(0);
            for (var tip :
                List.of(
                    "Reset Window Layout",
                    "Select Ancestors",
                    "Select Successors",
                    "Select by Criteria",
                    "Invert Selection",
                    "Search Settings")) {
              check(toolbarButton(toolbar, tip).getIcon() != null, "toolbar icon: " + tip);
            }
            var modes = menu(tab, "Mode");
            for (String name :
                List.of(
                    "Automatic Layout",
                    "Proximity Browsing",
                    "Proximity Freeze-Mode",
                    "Synchronize Graphs")) {
              var item = menuItem(modes, name);
              var button = toolbarButton(toolbar, name);
              boolean before = item.isSelected();
              if (name.equals("Proximity Freeze-Mode") && !button.isEnabled()) {
                menuItem(modes, "Proximity Browsing").doClick(0);
              }
              check(button.getSelectedIcon().getIconWidth() > 0, "active icon: " + name);
              button.doClick(0);
              check(
                  before != item.isSelected() && button.isSelected() != before, "toolbar: " + name);
              item.doClick(0);
              check(before == item.isSelected() && button.isSelected() == before, "menu: " + name);
            }
            var results = toolbarButton(toolbar, "Search Results");
            var clear = toolbarButton(toolbar, "Clear Search Results");
            check(!results.isEnabled() && !clear.isEnabled(), "empty toolbar search");
            var field = searchEditor(tab, 0);
            enter(field, "A1", 0);
            check(results.isEnabled() && clear.isEnabled(), "toolbar results available");
            clear.doClick(0);
            check(field.getText().isEmpty() && !results.isEnabled(), "cleared from toolbar");
          } finally {
            tab.dispose();
          }
        });
  }

  @Test
  public void graphModesInLoadedTab() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {});
          try {
            var modes = menu(tab, "Mode");
            var normal = menuItem(modes, "Normal View Mode");
            var combined = menuItem(modes, "Combined View Mode");
            var auto = menuItem(modes, "Automatic Layout");
            var proximity = menuItem(modes, "Proximity Browsing");
            var freeze = menuItem(modes, "Proximity Freeze-Mode");
            var sync = menuItem(modes, "Synchronize Graphs");
            check(
                auto.getAccelerator().getKeyCode() == KeyEvent.VK_F5
                    && proximity.getAccelerator().getKeyCode() == KeyEvent.VK_F6
                    && freeze.getAccelerator().getKeyCode() == KeyEvent.VK_F7
                    && sync.getAccelerator().getKeyCode() == KeyEvent.VK_F8,
                "mode shortcuts");
            check(normal.isSelected() && !combined.isSelected(), "normal at startup");
            combined.doClick(0);
            check(tab.getCombinedViewPanel().isVisible() && !normal.isSelected(), "combined card");
            var toolbar = (JToolBar) tab.getComponent(0);
            click((JToolBar) toolbar.getComponent(0), 0, SwitchToNormalViewModeAction.class);
            check(normal.isSelected() && !combined.isSelected(), "toolbar updates Mode menu");

            if (auto.isSelected()) auto.doClick(0);
            if (!sync.isSelected()) sync.doClick(0);
            if (proximity.isSelected()) proximity.doClick(0);
            var views = tab.getController();
            var a = data.getRawGraph(PRIMARY).getFunction(new CAddress(1));
            var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
            var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
            proximity.doClick(0);
            check(
                a.isVisible() && b.isVisible() && lone.isVisible(),
                "empty selection keeps all visible");
            a.setSelected(true);
            views.selectionChanged(PRIMARY_GRAPH);
            check(
                a.isVisible() && b.isVisible() && !lone.isVisible() && b.isSelected(),
                "paired visibility");
            for (var role : EGraph.values()) {
              check(
                  views.view(role).canvas.getGraph().getNodes().size() == 1,
                  "linked display " + role);
            }
            freeze.doClick(0);
            b.setSelected(false);
            lone.setSelected(true);
            views.selectionChanged(SECONDARY_GRAPH);
            check(b.isVisible() && !lone.isVisible(), "frozen visibility");
            freeze.doClick(0);
            check(
                !a.isVisible() && !b.isVisible() && lone.isVisible(),
                "unfreeze uses latest selection");
            var print = menuItem(menu(tab, "View"), "Print Primary Graph...");
            check(!print.isEnabled(), "cannot print a pane emptied by proximity");
            views.undoSelection();
            check(print.isEnabled(), "restored pane is printable");
            check(a.isVisible() && b.isVisible() && !lone.isVisible(), "undo recomputes range");
            views.redoSelection();
            check(!b.isVisible() && lone.isVisible(), "redo recomputes range");
            proximity.doClick(0);
            check(
                a.isVisible() && b.isVisible() && lone.isVisible(), "deactivation restores nodes");
            sync.doClick(0);
            a.setSelected(true);
            views.selectionChanged(PRIMARY_GRAPH);
            check(a.isSelected() && !b.isSelected() && lone.isSelected(), "independent selection");
            sync.doClick(0);
            check(a.isSelected() && b.isSelected() && lone.isSelected(), "union on re-link");
            views.undoSelection();
            check(
                !a.isSelected() && !b.isSelected() && lone.isSelected(),
                "undo skips equivalent linked states");
            views.redoSelection();
            check(
                a.isSelected() && b.isSelected() && lone.isSelected(),
                "redo of projected selection");
            sync.doClick(0);
            views.undoSelection();
            check(!a.isSelected() && !b.isSelected() && lone.isSelected(), "undo on unlink");
            sync.doClick(0);
            views.redoSelection();
            check(
                a.isSelected() && b.isSelected() && lone.isSelected(),
                "redo survives re-link at earlier snapshot");
            sync.doClick(0);
            views.undoSelection();
            views.redoSelection();
            check(a.isSelected() && b.isSelected() && lone.isSelected(), "redo on unlink");
            tab.dispose();
            check(!proximity.isEnabled() && !sync.isEnabled(), "detached mode controls");
          } finally {
            tab.dispose();
          }
        });
  }

  private static JMenuItem menuItem(JMenu menu, String name) {
    for (int i = 0; i < menu.getItemCount(); i++) {
      var item = menu.getItem(i);
      if (item != null && name.equals(item.getText())) {
        return item;
      }
    }
    throw new AssertionError("Missing menu item: " + name);
  }

  private static JSplitPane sidebar(SwingGraphTab tab, EGraph role) {
    var normal = (JSplitPane) tab.getNormalViewPanel().getComponent(0);
    var panel =
        (GraphPanelLayout)
            (role == COMBINED_GRAPH
                ? tab.getCombinedViewPanel().getComponent(0)
                : role == PRIMARY_GRAPH ? normal.getLeftComponent() : normal.getRightComponent());
    var split = panel.getMainSplitter();
    var overview =
        (JSplitPane)
            (role == SECONDARY_GRAPH ? split.getRightComponent() : split.getLeftComponent());
    return (JSplitPane) overview.getBottomComponent();
  }

  private static GraphSelectionHistoryTree combinedHistory(SwingGraphTab tab) {
    var side = sidebar(tab, COMBINED_GRAPH);
    return (GraphSelectionHistoryTree)
        ((JScrollPane) side.getBottomComponent()).getViewport().getView();
  }

  private static javax.swing.Icon historyIcon(JTree tree, Object item) {
    var label =
        (javax.swing.JLabel)
            tree.getCellRenderer()
                .getTreeCellRendererComponent(
                    tree, item, false, false, tree.getModel().isLeaf(item), 0, false);
    check(label.getIcon() != null && label.getIcon().getIconWidth() > 0, "loaded history icon");
    return label.getIcon();
  }

  private static void clickHistoryRow(JTree tree, int index) {
    var row = tree.getRowBounds(index);
    for (int id :
        new int[] {MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
      tree.dispatchEvent(
          new MouseEvent(
              tree, id, 1, 0, row.x + 5, row.y + row.height / 2, 1, false, MouseEvent.BUTTON1));
    }
  }

  @Test
  public void sameTurnSelectionChangesFlushOnceBeforeCopyAndClose() throws Exception {
    var data = callsWithUnmatchedPeer();
    runOnEdt(
        () -> {
          var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {});
          var views = tab.getController();
          var pane = views.view(COMBINED_GRAPH);
          var matching =
              data.getCombinedRawGraph().getCombinedFunction(new CAddress(1), new CAddress(1));
          var lone = data.getCombinedRawGraph().getCombinedFunction(null, new CAddress(9));
          try {
            menuItem(menu(tab, "Mode"), "Combined View Mode").doClick(0);
            var history = combinedHistory(tab);
            int before = history.getRowCount();
            var selection = pane.canvas.getSelection();
            selection.add(pane.node(matching));
            selection.add(pane.node(lone));
            selection.remove(pane.node(matching));
            var text = views.selectedText(SECONDARY_GRAPH);
            check(
                text.contains("Longer B9") && !text.contains("Longer B1"),
                "copy flushes the last batch");
            check(history.getRowCount() == before + 1, "one history entry per batch");
            views.undoSelection();
            check(selection.isEmpty(), "one undo clears the batch");
            selection.add(pane.node(matching));
          } finally {
            tab.dispose();
          }
          check(pane.canvas.getGraph().getNodes().size() == 0, "close clears a pending selection");
        });
    runOnEdt(
        () ->
            check(
                !data.getDiff().getViewManager().containsView(null, null),
                "deferred callbacks cannot reopen a disposed tab"));
  }

  @Test
  public void historyMemberClickPreservesRedoAndSnapshot() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {});
          try {
            var views = tab.getController();
            var tree = combinedHistory(tab);
            var matched =
                data.getCombinedRawGraph().getCombinedFunction(new CAddress(1), new CAddress(1));
            var other = data.getCombinedRawGraph().getCombinedFunction(null, new CAddress(9));
            matched.setSelected(true);
            views.selectionChanged(COMBINED_GRAPH);
            views.selectVisible(COMBINED_GRAPH);
            views.undoSelection();
            var snapshot = tree.getPathForRow(1);
            var selectedIcon = historyIcon(tree, snapshot.getLastPathComponent());
            matched.setVisible(false);
            var hiddenIcon = historyIcon(tree, snapshot.getLastPathComponent());
            check(hiddenIcon != selectedIcon, "history tracks visibility without recording");
            matched.setVisible(true);
            check(
                tree.getModel().getChildCount(snapshot.getLastPathComponent()) == 0,
                "unopened snapshots do not allocate child rows");
            tree.setSize(500, 400);
            clickHistoryRow(tree, 1);
            check(!matched.isSelected() && !other.isSelected(), "active group toggles off");
            check(tree.getRowCount() == 3, "clearing a group preserves the redo branch");
            clickHistoryRow(tree, 1);
            check(matched.isSelected() && !other.isSelected(), "same group can be restored");
            tree.expandPath(snapshot);
            var row = tree.getRowBounds(2);
            check(
                row != null && tree.getPathForRow(2).getParentPath().equals(snapshot),
                "visible row under single-member snapshot");
            clickHistoryRow(tree, 2);
            check(
                !matched.isSelected()
                    && !matched.getRawNode(PRIMARY).isSelected()
                    && !matched.getRawNode(SECONDARY).isSelected()
                    && !other.isSelected(),
                "history member toggles in all linked panes");
            var clearedIcon = historyIcon(tree, snapshot.getLastPathComponent());
            check(
                clearedIcon != selectedIcon && clearedIcon != hiddenIcon, "deselected folder icon");
            var sync = menuItem(menu(tab, "Mode"), "Synchronize Graphs");
            sync.doClick(0);
            sync.doClick(0);
            check(
                !matched.isSelected() && tree.getSelectionPath() == null,
                "relink preserves the live preview, not a saved selection");
            var restored = tree.getPathForRow(1);
            tree.expandPath(restored);
            tree.setSelectionPath(restored);
            check(matched.isSelected() && !other.isSelected(), "restore unchanged saved group");
            views.redoSelection();
            check(
                matched.isSelected() && other.isSelected() && tree.getRowCount() == 4,
                "member click did not replace redo");
          } finally {
            tab.dispose();
          }
        });
  }

  @Test
  public void historyGroupsKeepSavedMembersAndCopyEachSide() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var copies = new ArrayList<String>();
          var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {}, copies::add);
          try {
            var views = tab.getController();
            var tree = combinedHistory(tab);
            var model = tree.getModel();
            var root = model.getRoot();
            views.selectVisible(COMBINED_GRAPH);
            var all = tree.getPathForRow(0);
            tree.expandPath(all);
            check(model.getChildCount(all.getLastPathComponent()) == 2, "saved members");
            var pair =
                data.getCombinedRawGraph().getCombinedFunction(new CAddress(1), new CAddress(1));
            var unmatched = data.getCombinedRawGraph().getCombinedFunction(null, new CAddress(9));
            check(
                pair.isSelected() && unmatched.isSelected(), "expansion does not toggle selection");
            pair.setSelected(false);
            views.selectionChanged(COMBINED_GRAPH);
            check(model.getChildCount(root) == 3, "new snapshot above saved group");
            var menu = tree.menuFor(all);
            menuItem(menu, "Copy Primary Function Names").doClick(0);
            menuItem(menu, "Copy Secondary Function Names").doClick(0);
            menuItem(menu, "Copy Primary Function Addresses").doClick(0);
            check(
                copies.get(0).equals("A1\n") && copies.get(2).equals("00000001\n"),
                "missing primary skipped; names are not addresses");
            check(
                Set.of(copies.get(1).split("\n")).equals(Set.of("Longer B1", "Longer B9")),
                "secondary members in the saved selection");
            check(!pair.isSelected() && unmatched.isSelected(), "copy did not restore snapshot");
            var child = all.pathByAddingChild(model.getChild(all.getLastPathComponent(), 0));
            check(
                menuNames(tree.menuFor(child)).contains("Zoom to Function"),
                "member uses the graph menu");
            tree.setSelectionPath(all);
            check(
                pair.isSelected() && unmatched.isSelected() && model.getChildCount(root) == 3,
                "restore without duplicating selection history");
            views.undoSelection();
            unmatched.setSelected(true);
            views.selectionChanged(COMBINED_GRAPH);
            check(
                model.getChildCount(root) == 2 && tree.menuFor(child).getComponentCount() == 0,
                "a new branch forgets the removed group's children");
            menuItem(menu, "Copy Primary Function Names").doClick(0);
            check(copies.size() == 3, "no stale copy after branching");
            var activeMenu = tree.menuFor(tree.getPathForRow(0));
            tab.dispose();
            menuItem(activeMenu, "Copy Secondary Function Names").doClick(0);
            check(copies.size() == 3 && model.getChildCount(root) == 0, "closed history detached");
          } finally {
            tab.dispose();
          }
        });
  }

  private static JComboBox<?> nodeFilter(JScrollPane tree) {
    check(tree.getColumnHeader() != null, "node filter in graph sidebar");
    var toolbar = (JPanel) tree.getColumnHeader().getView();
    return (JComboBox<?>) toolbar.getComponent(0);
  }

  private static JToggleButton nodeHeader(JScrollPane tree) {
    var header = (JPanel) tree.getColumnHeader().getView();
    var layout = (java.awt.BorderLayout) header.getLayout();
    var toggle = (JToggleButton) layout.getLayoutComponent(java.awt.BorderLayout.SOUTH);
    check(toggle != null, "node group header");
    return toggle;
  }

  @Test
  public void sidebarCopiesOnlyAvailableGraphMetadata() throws Exception {
    runOnEdt(
        () -> {
          var copies = new ArrayList<String>();
          var data = callsWithUnmatchedPeer();
          var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {}, copies::add);
          JMenuItem stale;
          try {
            for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
              var pane = sidebar(tab, role);
              var tree = (JScrollPane) ((JPanel) pane.getTopComponent()).getComponent(0);
              var header = nodeHeader(tree);
              var popup = header.getComponentPopupMenu();
              if (role == COMBINED_GRAPH) {
                menuItem(popup, "Copy Primary Image Name").doClick(0);
                menuItem(popup, "Copy Secondary IDB Name").doClick(0);
                menuItem(popup, "Copy Secondary Image Hash").doClick(0);
              } else {
                check(
                    menuNames(popup)
                        .equals(List.of("Copy Image Name", "Copy Image Hash", "Copy IDB Name")),
                    "a single pane offers only its own fields");
                menuItem(popup, "Copy Image Hash").doClick(0);
              }
            }
            check(
                copies.equals(List.of("source-A", "source-B", "A", "B", "source-B")),
                "copy the hash instead of repeating the name");
            var tree =
                (JScrollPane)
                    ((JPanel) sidebar(tab, COMBINED_GRAPH).getTopComponent()).getComponent(0);
            stale = menuItem(nodeHeader(tree).getComponentPopupMenu(), "Copy Primary Image Name");
          } finally {
            tab.dispose();
          }
          stale.doClick(0);
          check(copies.size() == 5, "closed tab ignores an old copy action");
          var graph =
              RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, flow(SECONDARY));
          var flowTab =
              new SwingGraphTab(
                  new Workspace(),
                  new FlowGraphViewData(flowOwner(), graph),
                  null,
                  (a, b) -> {},
                  copies::add);
          try {
            var tree =
                (JScrollPane)
                    ((JPanel) sidebar(flowTab, COMBINED_GRAPH).getTopComponent()).getComponent(0);
            var header = nodeHeader(tree);
            var popup = header.getComponentPopupMenu();
            check(
                header.isOpaque() && Colors.FUNCTION_TYPE_NORMAL.equals(header.getBackground()),
                "one-sided flow header keeps the available function type");
            check(
                menuNames(popup)
                    .equals(
                        List.of("Copy Secondary Function Address", "Copy Secondary Function Name")),
                "missing primary offers no actions");
            menuItem(popup, "Copy Secondary Function Address").doClick(0);
            menuItem(popup, "Copy Secondary Function Name").doClick(0);
            check(copies.subList(5, 7).equals(List.of("00000001", "Fixture")), "function metadata");
          } finally {
            flowTab.dispose();
          }
        });
  }

  private static void filterNodes(JScrollPane tree, String text) {
    var editor = (JTextField) nodeFilter(tree).getEditor().getEditorComponent();
    editor.setText(text);
    editor.postActionEvent();
  }

  private static <T> List<T> controls(Container root, Class<T> type) {
    var result = new ArrayList<T>();
    for (var child : root.getComponents()) {
      if (type.isInstance(child)) {
        result.add(type.cast(child));
      } else if (child instanceof Container) {
        result.addAll(controls((Container) child, type));
      }
    }
    return result;
  }

  @Test
  public void sidebarEnterRevealsFilteredNodeWithoutChangingHistory() throws Exception {
    runOnEdt(
        () -> {
          for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
            var data = callsWithUnmatchedPeer();
            var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {});
            try {
              var side = sidebar(tab, role);
              var tree = (JScrollPane) ((JPanel) side.getTopComponent()).getComponent(0);
              var rows = (JList<?>) tree.getViewport().getView();
              var history =
                  (JTree) ((JScrollPane) side.getBottomComponent()).getViewport().getView();
              var pane = tab.getController().view(role);
              pane.canvas.setSize(560, 320);
              pane.canvas.doLayout();
              var target =
                  role == PRIMARY_GRAPH
                      ? data.getRawGraph(PRIMARY).getFunction(new CAddress(1))
                      : role == SECONDARY_GRAPH
                          ? data.getRawGraph(SECONDARY).getFunction(new CAddress(9))
                          : data.getCombinedRawGraph().getCombinedFunction(null, new CAddress(9));
              filterNodes(tree, role == PRIMARY_GRAPH ? "A1" : "B9");
              check(rows.getModel().getSize() == 1, "filtered sidebar " + role);
              var header = nodeHeader(tree);
              var title = header.getText();
              check(
                  title.endsWith(role == PRIMARY_GRAPH ? "(1 / 1)" : "(1 / 2)"),
                  "filtered and total node counts");
              rows.setSize(300, 240);
              rows.setSelectedIndex(0);
              check(target.isSelected(), "selection uses original row");
              var key = KeyStroke.getKeyStroke("ENTER");
              var action = rows.getActionMap().get(rows.getInputMap().get(key));
              int length = history.getRowCount();
              header.doClick(0);
              check(!rows.isVisible() && target.isSelected(), "collapse does not deselect");
              header.doClick(0);
              check(
                  rows.isVisible()
                      && rows.getModel().getSize() == 1
                      && rows.isSelectedIndex(0)
                      && history.getRowCount() == length,
                  "expand preserves filtered selection");
              target.setVisible(false);
              pane.canvas.setViewPoint(new PointD(-800, -800));
              action.actionPerformed(new java.awt.event.ActionEvent(rows, 0, "enter"));
              check(
                  target.isVisible() && target.isSelected() && history.getRowCount() == length,
                  "revealing a node preserves selection and history");
              check(
                  sameCenter(pane.canvas.getCenter(), pane.node(target).getLayout().getCenter()),
                  "Enter focuses the displayed row");
              tab.dispose();
              check(rows.getActionMap().get("focusNode") == null, "shortcut detached");
              action.actionPerformed(new java.awt.event.ActionEvent(rows, 0, "stale"));
            } finally {
              tab.dispose();
            }
          }
        });
  }

  @Test
  public void sidebarSortDefaultsAndCancel() throws Exception {
    runOnEdt(
        () -> {
          for (boolean combined : List.of(true, false)) {
            for (boolean calls : List.of(true, false)) {
              var panel = new SortingTabPanel(combined, calls);
              var rows = controls(panel, SortingComboboxPanel.class);
              check(rows.size() == 5, "five sort levels");
              var defaults = rows.stream().map(SortingComboboxPanel::getValue).toArray();
              for (var row : rows) {
                row.setSelectItem("Selection", ESortOrder.DESCENDING);
                check(row.getSortOrder() == ESortOrder.DESCENDING, "choose descending");
              }
              panel.storeInitialSettings();
              panel.setDefaults();
              for (int i = 0; i < rows.size(); i++) {
                check(
                    panel.getSortByCriterion(i).toString().equals(defaults[i])
                        && panel.getSortOrder(i) == ESortOrder.ASCENDING,
                    "reset level " + i);
              }
              panel.restoreInitialSettings();
              for (int i = 0; i < rows.size(); i++) {
                check(
                    panel.getSortByCriterion(i) == ESortByCriterion.SELECTION
                        && panel.getSortOrder(i) == ESortOrder.DESCENDING,
                    "cancel level " + i);
              }
            }
          }
        });
  }

  private static void checkbox(Container options, String name, boolean enabled) {
    controls(options, JCheckBox.class).stream()
        .filter(box -> box.getText().equals(name))
        .findFirst()
        .orElseThrow()
        .setSelected(enabled);
  }

  @Test
  public void sidebarVisibilityAndMatchFilters() throws Exception {
    var f = match(1);
    f.loadBasicBlockMatches(
        List.of(
            new BasicBlockMatchData(1, 1, 0, new Matches<InstructionMatchData>(List.of())),
            new BasicBlockMatchData(2, 2, 0, new Matches<InstructionMatchData>(List.of()))));
    var left = flow(PRIMARY);
    var right = flow(SECONDARY);
    var block = right.getBasicBlock(new CAddress(2));
    addInstruction(block, List.of());
    var graph = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(f, left, right);
    var data = new FlowGraphViewData(flowOwner(), graph);
    var views = ViewTabPanelInitializer.onEdt(() -> SwingGraphViews.forFlows(data, f));
    var selection =
        ViewTabPanelInitializer.onEdt(
            () -> {
              var nodes = new ArrayList<SuperViewNode>();
              graph.getNodes().forEach(node -> nodes.add(new SuperViewNode(node)));
              return new SwingGraphSelection(nodes, views::view, false, role -> {}, index -> {});
            });
    try {
      var tree =
          ViewTabPanelInitializer.onEdt(() -> selection.nodes(SECONDARY_GRAPH, data, text -> {}));
      runOnEdt(
          () -> {
            var list = (JList<?>) tree.getViewport().getView();
            selection.editOptions(
                SECONDARY_GRAPH,
                options -> {
                  var filters = controls(options, FilterComboboxPanel.class);
                  filters.get(0).setValue("Matched with Changes");
                  filters.get(2).setValue("Visible");
                  return true;
                });
            check(
                list.getModel().getSize() == 1
                    && list.getModel().getElementAt(0).equals("00000002"),
                "side uses paired block counts from this tab");
            views
                .view(SECONDARY_GRAPH)
                .onNodeVisibilityChanged(() -> selection.visibilityChanged(SECONDARY_GRAPH));
            block.setVisible(false);
          });
      runOnEdt(
          () -> {
            var list = (JList<?>) tree.getViewport().getView();
            check(
                list.getModel().getSize() == 0, "hidden node removed when Swing drains the queue");
            block.setVisible(true);
            block.setVisible(false);
            block.setVisible(true);
          });
      runOnEdt(
          () -> {
            var list = (JList<?>) tree.getViewport().getView();
            check(list.getModel().getSize() == 1, "batched visibility uses final state");
            var buttons = (JPanel) ((JPanel) tree.getColumnHeader().getView()).getComponent(1);
            ((JButton) buttons.getComponent(0)).doClick(0);
            check(
                list.getModel().getSize() == 2 && selection.position() == 0,
                "clear options without text");
          });
    } finally {
      runOnEdt(
          () -> {
            selection.close();
            views.close();
          });
    }
  }

  private static void rowClick(JList<?> list, int index, int modifiers) {
    int y = list.getFixedCellHeight() * index + 3;
    for (int id :
        new int[] {MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
      int down = id == MouseEvent.MOUSE_PRESSED ? InputEvent.BUTTON1_DOWN_MASK : 0;
      list.dispatchEvent(
          new MouseEvent(
              list,
              id,
              System.currentTimeMillis(),
              modifiers | down,
              10,
              y,
              1,
              false,
              MouseEvent.BUTTON1));
    }
  }

  @Test
  public void sidebarMouseUsesOnlyRealRowsAndKeepsRangeAnchor() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var tab = new SwingGraphTab(new Workspace(), data, null, (a, b) -> {});
          try {
            var pane = sidebar(tab, SECONDARY_GRAPH);
            var tree = (JScrollPane) ((JPanel) pane.getTopComponent()).getComponent(0);
            var list = (JList<?>) tree.getViewport().getView();
            list.setSize(320, 240);
            var history = combinedHistory(tab);
            rowClick(list, 0, 0);
            check(Arrays.equals(list.getSelectedIndices(), new int[] {0}), "first row");
            rowClick(list, 1, InputEvent.SHIFT_DOWN_MASK);
            check(
                list.getSelectedIndices().length == 2 && list.getAnchorSelectionIndex() == 0,
                "Shift includes first row and preserves range anchor");
            rowClick(list, 0, InputEvent.CTRL_DOWN_MASK);
            check(
                Arrays.equals(list.getSelectedIndices(), new int[] {1}),
                "Ctrl toggles only its row");
            rowClick(list, 1, 0);
            check(list.isSelectionEmpty(), "plain click on a selected row clears the selection");
            int count = history.getRowCount();
            rowClick(list, 8, 0);
            check(
                list.isSelectionEmpty() && history.getRowCount() == count,
                "empty space below rows cannot select the last node");
            tab.getController().undoSelection();
            check(
                Arrays.equals(list.getSelectedIndices(), new int[] {1}),
                "undo restores the preceding mouse gesture");
            rowClick(list, 0, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
            check(
                list.getSelectedIndices().length == 2, "additive reverse range includes first row");
          } finally {
            tab.dispose();
          }
        });
  }

  private static void rowPopup(JList<?> list, int y) {
    list.dispatchEvent(
        new MouseEvent(
            list,
            MouseEvent.MOUSE_RELEASED,
            System.currentTimeMillis(),
            0,
            4,
            y,
            4,
            y,
            1,
            true,
            MouseEvent.BUTTON3));
  }

  private static <T> Color rowBackground(JList<T> list, int row, boolean selected) {
    return list.getCellRenderer()
        .getListCellRendererComponent(list, list.getModel().getElementAt(row), row, selected, false)
        .getBackground();
  }

  @Test
  public void sortAndNarrowSidebarResults() throws Exception {
    runOnEdt(
        () -> {
          var a = function(1, PRIMARY);
          var b =
              new RawFunction(new CAddress(12), "Longer B12", EFunctionType.IMPORTED, SECONDARY);
          var c =
              new RawFunction(new CAddress(0x100000000L), "Large", EFunctionType.NORMAL, PRIMARY);
          var d = function(3, SECONDARY);
          var match = new FunctionMatchData(1, 1, 12, 1, 1, 0, 0, 0, 0, 0);
          a.setMatch(b, match);
          b.setMatch(a, match);
          var matched = new RawCombinedFunction(a, b);
          var left = new RawCombinedFunction(c, null);
          var right = new RawCombinedFunction(null, d);
          var graph = new RawCombinedCallGraph(List.of(right, left, matched), List.of());
          var data =
              new CallGraphViewData(
                  diff(
                      new RawCallGraph(List.of(a, c), List.of(), PRIMARY),
                      new RawCallGraph(List.of(b, d), List.of(), SECONDARY)),
                  graph);
          try (var views = SwingGraphViews.forCalls(data)) {
            var selection =
                new SwingGraphSelection(
                    List.of(
                        new SuperViewNode(right),
                        new SuperViewNode(left),
                        new SuperViewNode(matched)),
                    views::view,
                    true,
                    role -> {},
                    index -> {});
            var tree = selection.nodes(COMBINED_GRAPH, data, text -> {});
            var list = (JList<?>) tree.getViewport().getView();
            var canvas = views.view(COMBINED_GRAPH);
            check(
                rowBackground(list, 2, false).equals(Colors.TABLE_CELL_CHANGED_BACKGROUND),
                "combined row distinguishes mismatched function types");
            check(
                rowBackground(list, 2, true).equals(list.getSelectionBackground()),
                "selection stays legible on a mixed row");
            check(
                rowBackground(list, 0, false).equals(Colors.FUNCTION_TYPE_NORMAL),
                "reused renderer clears previous type color");
            var highlighted =
                (java.util.function.BooleanSupplier)
                    () ->
                        Colors.SEARCH_HIGHLIGHT_COLOR.equals(
                            ((ShapeNodeStyle) canvas.node(matched).getStyle()).getPen().getPaint());
            try {
              matched.setSelected(true);
              selection.record();
              selection.editOptions(
                  COMBINED_GRAPH,
                  options -> {
                    controls(options, SortingComboboxPanel.class)
                        .get(0)
                        .setSelectItem("Address", ESortOrder.ASCENDING);
                    checkbox(options, "Regular Expression", true);
                    checkbox(options, "Case Sensitive", true);
                    checkbox(options, "Primary Side", false);
                    checkbox(options, "Highlight Graph Nodes", true);
                    return true;
                  });
              check(
                  list.getModel().getSize() == 3
                      && list.getSelectedIndex() == 0
                      && list.getModel().getElementAt(1).toString().contains("Large"),
                  "full-length permutation preserves selected node");
              list.setSize(320, 300);
              var nodeHits = new ArrayList<Object>();
              canvas.onNodePopup((menu, node) -> nodeHits.add(node));
              rowPopup(list, 2);
              rowPopup(list, list.getFixedCellHeight() + 2);
              rowPopup(list, 280);
              check(
                  nodeHits.equals(List.of(matched, left)) && list.getSelectedIndex() == 0,
                  "popup uses sorted row without selecting it or mapping blank space to the last"
                      + " row");
              list.setSelectedIndex(1);
              selection.record();
              check(
                  left.isSelected() && !right.isSelected() && !matched.isSelected(),
                  "sorted click uses original identity");
              selection.restore(1);
              check(list.getSelectedIndex() == 0 && matched.isSelected(), "undo sorted click");
              filterNodes(tree, "A1|b12");
              check(list.getModel().getSize() == 0, "primary disabled and case sensitive");
              filterNodes(tree, "B1[0-9]$");
              rowPopup(list, 2);
              check(nodeHits.equals(List.of(matched, left, matched)), "popup uses filtered row");
              check(
                  list.getModel().getSize() == 1
                      && list.isSelectedIndex(0)
                      && highlighted.getAsBoolean(),
                  "secondary label and highlight");
              canvas.highlightSearch(matched);
              filterNodes(tree, "[");
              check(
                  list.getModel().getSize() == 0 && highlighted.getAsBoolean(),
                  "invalid expression keeps toolbar highlight");
              canvas.clearSearch();
              check(!highlighted.getAsBoolean(), "no stale sidebar highlight");
              filterNodes(tree, "B12");
              canvas.highlightSearch(matched);
              canvas.clearSearch();
              check(highlighted.getAsBoolean(), "toolbar clear keeps sidebar highlight");
              selection.editOptions(
                  COMBINED_GRAPH,
                  options -> {
                    checkbox(options, "Search within previous results", true);
                    return true;
                  });
              filterNodes(tree, "B");
              check(list.getModel().getSize() == 1, "narrow previous results");
              filterNodes(tree, "");
              filterNodes(tree, "B");
              check(list.getModel().getSize() == 2, "clear resets previous results");
              filterNodes(tree, "");
              selection.editOptions(
                  COMBINED_GRAPH,
                  options -> {
                    var fields = controls(options, AddressRangeFieldPanel.class);
                    fields.get(0).setValue(new CAddress(0x100000000L));
                    fields.get(1).setValue(new CAddress(0x100000000L));
                    return true;
                  });
              check(
                  list.getModel().getSize() == 1
                      && list.getModel().getElementAt(0).toString().contains("Large"),
                  "inclusive 64-bit address range");
              selection.editOptions(
                  COMBINED_GRAPH,
                  options -> {
                    options.resetFilters();
                    var filters = controls(options, FilterComboboxPanel.class);
                    filters.get(0).setValue("Unmatched");
                    filters.get(3).setValue("Secondary");
                    return true;
                  });
              check(
                  list.getModel().getSize() == 1
                      && list.getModel().getElementAt(0).toString().contains("B3"),
                  "combined matching and side filters intersect");
              selection.editOptions(
                  COMBINED_GRAPH,
                  options -> {
                    options.resetFilters();
                    controls(options, FilterComboboxPanel.class).get(1).setValue("Selected");
                    return true;
                  });
              check(
                  list.getModel().getSize() == 1 && list.getSelectedIndex() == 0,
                  "selection filter");
              selection.restore(2);
              check(
                  list.getSelectedValue().toString().contains("Large") && selection.position() == 2,
                  "selection filter reevaluates after restore");
              selection.editOptions(
                  COMBINED_GRAPH,
                  options -> {
                    options.resetFilters();
                    controls(options, FilterComboboxPanel.class).get(2).setValue("Visible");
                    return true;
                  });
              right.setVisible(false);
              selection.visibilityChanged(COMBINED_GRAPH);
            } finally {
              selection.close();
            }
          }
        });
  }

  @Test
  public void filteredSidebarKeepsGraphIdentity() throws Exception {
    runOnEdt(
        () -> {
          var first = function(1, PRIMARY);
          var second = function(2, PRIMARY);
          var opposite = function(2, SECONDARY);
          var matched = new RawCombinedFunction(first, function(1, SECONDARY));
          var primaryOnly = new RawCombinedFunction(second, null);
          var secondaryOnly = new RawCombinedFunction(null, opposite);
          var model =
              new RawCombinedCallGraph(List.of(matched, secondaryOnly, primaryOnly), List.of());
          var data =
              new CallGraphViewData(
                  diff(
                      new RawCallGraph(List.of(first, second), List.of(), PRIMARY),
                      new RawCallGraph(
                          List.of(matched.getRawNode(SECONDARY), opposite), List.of(), SECONDARY)),
                  model);
          var views = SwingGraphViews.forCalls(data);
          var changes = new AtomicInteger();
          var selection =
              new SwingGraphSelection(
                  List.of(
                      new SuperViewNode(matched),
                      new SuperViewNode(secondaryOnly),
                      new SuperViewNode(primaryOnly)),
                  views::view,
                  true,
                  role -> changes.incrementAndGet(),
                  index -> {});
          var tree = selection.nodes(COMBINED_GRAPH, data, text -> {});
          var items = (JList<?>) tree.getViewport().getView();
          var peer = selection.nodes(SECONDARY_GRAPH, data, text -> {});
          var peerItems = (JList<?>) peer.getViewport().getView();
          try {
            matched.setSelected(true);
            selection.record();
            filterNodes(tree, "a2");
            check(
                items.getModel().getSize() == 1
                    && items.getSelectedIndex() == -1
                    && peerItems.getModel().getSize() == 2
                    && changes.get() == 0,
                "case-insensitive filtering does not select or change another pane");
            items.setSelectedIndex(0);
            selection.record();
            check(
                changes.get() == 1
                    && matched.isSelected()
                    && primaryOnly.isSelected()
                    && !secondaryOnly.isSelected(),
                "only projected nodes change, even for equal addresses");
            filterNodes(tree, "longer b2");
            check(
                items.getModel().getSize() == 1 && items.isSelectionEmpty(),
                "combined list can match the other side");
            filterNodes(tree, "no such node");
            check(
                items.getModel().getSize() == 0 && selection.position() == 2,
                "empty projection keeps selection history");
            selection.restore(1);
            filterNodes(tree, "");
            check(
                items.getModel().getSize() == 3
                    && items.getSelectedIndices().length == 1
                    && items.getSelectedValue().toString().contains("A1"),
                "undo while filtered");
            selection.restore(2);
            check(
                items.getSelectedIndices().length == 2 && !secondaryOnly.isSelected(),
                "redo uses original identities");
            var filters = nodeFilter(tree);
            filters.setSelectedItem("a2");
            check(
                items.getModel().getSize() == 1 && items.isSelectedIndex(0) && changes.get() == 1,
                "recalled filter maps selection without recording it");
            filterNodes(peer, "00000002");
            check(
                peerItems.getModel().getSize() == 1
                    && peerItems.getModel().getElementAt(0).toString().contains("B2"),
                "address filter belongs to the requested pane");
          } finally {
            selection.close();
            views.close();
          }
          filterNodes(tree, "A1");
          check(
              items.getModel().getSize() == 0 && changes.get() == 1,
              "closed sidebar ignores stale actions");
        });
  }

  private static void checkCallLoader() throws Exception {
    var diff = flowOwner();
    var primary = diff.getFunction(new CAddress(1), PRIMARY);
    diff.setMatches(new MatchData(List.of(primary.getMatch()), metadata()));
    primary.setX(573.25);
    primary.setY(-39.5);
    var request = new DiffRequestMessage(diff);
    request.setFunctionAddress(1, PRIMARY);
    request.setFunctionAddress(99, SECONDARY);
    var active = new AtomicReference<TabPanel>();
    var closed = new AtomicInteger();
    var listener =
        new DiffListener() {
          @Override
          public void closedView(Diff owner) {
            if (owner != diff) {
              throw new AssertionError("foreign owner closed");
            }
            closed.incrementAndGet();
          }
        };
    diff.addListener(listener);
    var manager =
        ViewTabPanelInitializer.onEdt(
            () -> {
              var tabs = new TabPanelManager(new Workspace(), active::set);
              tabs.addTab(
                  new TabPanel() {
                    private static final long serialVersionUID = 1L;

                    @Override
                    public String getTitle() {
                      return "Workspace";
                    }

                    @Override
                    public Icon getIcon() {
                      return null;
                    }

                    @Override
                    public JMenuBar getMenuBar() {
                      return null;
                    }
                  });
              return tabs;
            });
    var loader = new CallGraphViewLoader(request, manager);
    loader.start();
    loader.join(15000);
    check(
        !loader.isAlive() && loader.getException() == null,
        "call loader: " + loader.getException());
    var tab =
        ViewTabPanelInitializer.onEdt(() -> (SwingGraphTab) manager.getTabPanel(null, null, diff));
    SwingUtilities.invokeAndWait(
        () -> {
          var tabs = manager.getTabbedPane();
          var canvas = tab.getController().view(PRIMARY_GRAPH).canvas;
          check(
              tab.getDiff() == diff
                  && tab.getView() == diff.getViewManager().getCallGraphViewData(diff),
              "loader registered its model");
          check(
              manager.getViewTabPanels().equals(List.of(tab)) && active.get() == tab,
              "manager tracks call tab");
          check(canvas.getWidth() == 0, "loader waits for a sized tab");
          tabs.setSize(1100, 600);
          arrange(tabs);
          paintTab(tabs);
          check(tabs.getSelectedComponent() == tab, "loader selected the new tab");
        });
    SwingUtilities.invokeAndWait(
        () -> {
          var views = tab.getController();
          var left = views.view(PRIMARY_GRAPH);
          check(
              sameCenter(left.canvas.getCenter(), left.node(primary).getLayout().getCenter()),
              "loader focused requested node after resize");
          check(left.canvas.getZoom() > 0 && left.canvas.getZoom() <= 3, "bounded initial zoom");
          var graphs = menu(tab, "Graphs");
          check(graphs != null && "Graphs".equals(graphs.getText()), "loader exposes Graphs menu");
          check(
              graphs.getItem(9).getAccelerator().getKeyCode() == KeyEvent.VK_F2,
              "graph settings shortcut");
          var zoomSelected = graphs.getItem(5);
          check(zoomSelected.getAccelerator().getKeyCode() == KeyEvent.VK_S, "selection shortcut");
          var original = left.canvas.getViewport();
          zoomSelected.doClick(0);
          check(original.equals(left.canvas.getViewport()), "no selection leaves camera alone");
          double zoom = left.canvas.getZoom();
          var center = left.canvas.getCenter();
          graphs.getItem(7).doClick(0);
          check(
              Math.abs(left.canvas.getZoom() - 0.8 * zoom) < 1e-9
                  && sameCenter(center, left.canvas.getCenter()),
              "zoom out keeps center");
          graphs.getItem(6).doClick(0);
          check(
              Math.abs(left.canvas.getZoom() - zoom) < 1e-9
                  && sameCenter(center, left.canvas.getCenter()),
              "zoom in reverses zoom out");
          left.canvas.zoomTo(2.9, center);
          graphs.getItem(6).doClick(0);
          check(left.canvas.getZoom() == 3.0, "zoom in stops at 300%");
          for (int i = 0; i < 12; i++) {
            graphs.getItem(7).doClick(0);
          }
          double floor = left.canvas.getZoom();
          graphs.getItem(7).doClick(0);
          check(floor > 0 && floor == left.canvas.getZoom(), "zoom out stops at the graph limit");
          var combined =
              ((CallGraphViewData) tab.getView()).getCombinedRawGraph().getNodes().get(0);
          views.selectFunctions(Set.of(Pair.make(primary.getAddress(), null)));
          check(!combined.isSelected(), "partial address does not match a pair");
          views.selectFunctions(Set.of(Pair.make(primary.getAddress(), primary.getAddress())));
          check(combined.isSelected(), "workspace selection reached controller");
          left.canvas.setViewPoint(new PointD(-900, -500));
          zoomSelected.doClick(0);
          check(
              combined.isSelected()
                  && sameCenter(
                      left.canvas.getCenter(), left.node(primary).getLayout().getCenter()),
              "menu fits selection without changing it");
          check(
              tab.getMenuBar().getMenuCount() >= 3
                  && menu(tab, "Search").getText().equals("Search"),
              "loaded tab exposes graph search");
          var menu = menu(tab, "Selection");
          for (var name :
              List.of(
                  "Color Selected Nodes...",
                  "Color Unselected Nodes...",
                  "Color Invisible Nodes...")) {
            check(menuItem(menu, name).isEnabled(), "available: " + name);
          }
          var criteria = menuItem(menu, "Select by Criteria...");
          check(
              criteria.getText().equals("Select by Criteria...")
                  && criteria.getAccelerator().getKeyCode() == KeyEvent.VK_F3,
              "loaded tab offers selection criteria");
          var reset = menuItem(menu, "Reset Default Node Colors");
          var defaultColor = primary.getColor();
          primary.setColor(Color.MAGENTA);
          reset.doClick(0);
          check(
              defaultColor.equals(primary.getColor()) && combined.isSelected(),
              "reset restores call colors and keeps selection");
          menu.getItem(5).doClick(0);
          check(!combined.isSelected(), "selection menu uses live graph");
          views.setSearchOption(GraphViewCommands.SearchOption.SELECTED_ONLY, true);
          String name = primary.getName();
          check(!views.findText(name, false, false), "nothing selected before undo");
          menu.getItem(0).doClick(0);
          check(combined.isSelected(), "selection undo restores paired graph");
          check(views.findText(name, false, false), "undo refreshes selected-only results");
          menu.getItem(1).doClick(0);
          check(!combined.isSelected(), "selection redo");
          check(!views.findText(name, false, false), "redo refreshes selected-only results");
          views.setSearchOption(GraphViewCommands.SearchOption.SELECTED_ONLY, false);
          views.clearSearch();
          checkWindowMenu(tab);
          var split = (JSplitPane) tab.getNormalViewPanel().getComponent(0);
          var panel = (GraphPanelLayout) split.getLeftComponent();
          var overview = (JSplitPane) panel.getMainSplitter().getLeftComponent();
          var sidebar = (JSplitPane) overview.getBottomComponent();
          var tree = (javax.swing.JScrollPane) ((JPanel) sidebar.getTopComponent()).getComponent(0);
          var items = (JList<?>) tree.getViewport().getView();
          var snapshots =
              (JTree)
                  ((javax.swing.JScrollPane) sidebar.getBottomComponent()).getViewport().getView();
          check(
              snapshots.getRowCount() == 3 && items.getModel().getSize() == 1,
              "one snapshot per action");
          filterNodes(tree, "missing");
          check(
              items.getModel().getSize() == 0 && snapshots.getRowCount() == 3,
              "filter in loaded call tab");
          var buttons = (JPanel) ((JPanel) tree.getColumnHeader().getView()).getComponent(1);
          var clearFilter = (JButton) buttons.getComponent(0);
          var options = (JButton) buttons.getComponent(1);
          check(
              options.getIcon().getIconWidth() > 0 && options.getActionListeners().length == 1,
              "node options available in the app");
          check(
              clearFilter.isEnabled() && clearFilter.getIcon().getIconWidth() > 0,
              "node filter clear action available");
          clearFilter.doClick(0);
          check(
              items.getModel().getSize() == 1 && !clearFilter.isEnabled(),
              "clear returns all rows");
          snapshots.setSelectionRow(1);
          check(
              combined.isSelected() && snapshots.getRowCount() == 3,
              "history click does not record a new selection");
          snapshots.setSelectionRow(2);
          items.setSelectedIndex(0);
          check(
              primary.isSelected() && left.canvas.getSelection().contains(left.node(primary)),
              "sidebar selects the original node");
          menu.getItem(1).doClick(0);
          check(
              primary.isSelected() && snapshots.getRowCount() == 2, "new selection truncates redo");
          for (int i = 0; i < 35; i++) {
            if (i % 2 == 0) {
              items.clearSelection();
            } else {
              items.setSelectedIndex(0);
            }
          }
          check(
              snapshots.getRowCount() == GraphSettings.MAX_SELECTION_UNDO_CACHE, "bounded history");
        });
    var graph = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, flow(SECONDARY));
    var data = new FlowGraphViewData(diff, graph);
    var address = data.getAddress(SECONDARY);
    manager.openFlowGraph(data, null, message -> {});
    SwingUtilities.invokeAndWait(
        () -> {
          var tabs = manager.getTabbedPane();
          arrange(tabs);
          paintTab(tabs);
          var flowTab = (SwingGraphTab) manager.getTabPanel(null, address, diff);
          check(
              active.get() == flowTab && manager.getViewTabPanels(false).size() == 2,
              "real manager opened one-sided flow");
          check(
              !flowTab.getController().jumpToAddress(PRIMARY, address),
              "missing side is not the peer");
          check(
              manager.getTabPanel(address, null, diff) == null
                  && manager.getTabPanel(null, address, flowOwner()) == null,
              "lookup requires owner and both addresses");
          var pane = flowTab.getController().view(SECONDARY_GRAPH);
          var block = data.getRawGraph(SECONDARY).getBasicBlock(address);
          activate(pane, pane.node(block));
          check(
              active.get() == flowTab && tabs.getTabCount() == 3,
              "flow nodes do not open more flows");
          var window = menu(flowTab, "Window");
          check(
              !window.getItem(0).isEnabled() && !window.getItem(1).isEnabled(),
              "one-sided flow cannot switch to an empty pane");
          var menu = flowTab.getMenuBar().getMenu(0);
          check(
              !menu.getItem(0).isEnabled() && menu.getItem(1).isEnabled(),
              "print only populated sides");
          check(
              tabs.getBackgroundAt(1).equals(tabs.getBackgroundAt(2)),
              "same project shares tab color");
          manager.selectTabPanel(null, null, diff);
          check(active.get() == tab, "reactivated call tab");
          var header = (JPanel) tabs.getTabComponentAt(2);
          var right = flowTab.getController().view(SECONDARY_GRAPH);
          ((JButton) header.getComponent(1)).doClick(0);
          check(!diff.getViewManager().containsView(null, address), "background flow unregistered");
          check(right.canvas.getInputMode() == null, "background flow input detached");
          check(closed.get() == 1, "flow close notification count: " + closed.get());
          check(
              manager.getViewTabPanels().equals(List.of(tab)) && active.get() == tab,
              "call sibling survived close");
          var left = tab.getController().view(PRIMARY_GRAPH);
          var viewMenu = tab.getMenuBar().getMenu(0);
          viewMenu.getItem(viewMenu.getItemCount() - 1).doClick(0);
          check(
              closed.get() == 2
                  && !tab.requestClose()
                  && tabs.getTabCount() == 1
                  && manager.getViewTabPanels().isEmpty(),
              "menu close unregisters exactly once");
          check(
              !diff.getViewManager().containsView(null, null) && left.canvas.getInputMode() == null,
              "loader model and input released");
        });

    var match = match(1);
    match.loadBasicBlockMatches(
        List.of(
            new BasicBlockMatchData(1, 1, 0, new Matches<InstructionMatchData>(List.of())),
            new BasicBlockMatchData(2, 2, 0, new Matches<InstructionMatchData>(List.of()))));
    var leftGraph = flow(PRIMARY);
    var rightGraph = flow(SECONDARY);
    var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, leftGraph, rightGraph);
    var function =
        new FlowGraphViewData(diff, model, "Function", EViewType.SINGLE_FUNCTION_DIFF_VIEW);
    check(
        MatchesGetter.getFlowGraphsMatchType(function, match) == EMatchType.IDENTICAL,
        "identical function");
    check(
        MatchesGetter.getFlowGraphsMatchType(data, match) == EMatchType.STRUCTURAL_CHANGED,
        "missing side changes structure");
    for (var side : List.of(PRIMARY, SECONDARY)) {
      var block = function.getRawGraph(side).getBasicBlock(new CAddress(1));
      for (int row = 0; row < 3; row++) {
        var position = new CAddress(10 + row);
        block
            .getInstructions()
            .put(
                position,
                new RawInstruction(
                    position,
                    (side == PRIMARY ? "left" : "right") + row,
                    12,
                    new byte[0],
                    new long[0],
                    List.of()));
      }
    }
    check(
        MatchesGetter.getFlowGraphsMatchType(function, match) == EMatchType.INSTRUCTIONS_CHANGED,
        "unmatched lines change function");
    manager.openFlowGraph(function, match, message -> {});
    SwingUtilities.invokeAndWait(
        () -> {
          var detached = (SwingGraphTab) active.get();
          check(
              detached.isFunctionDiffTab() && detached.getIcon().getIconWidth() > 0,
              "function diff icon");
          var combined = detached.getController().view(COMBINED_GRAPH);
          detached.getController().layout(COMBINED_GRAPH);
          detached.getController().layout(COMBINED_GRAPH);
          var item = combined.node(model.getNodes().get(0));
          check(item.getLabels().size() == 2, "matched node has independent columns");
          var first = item.getLabels().getItem(0);
          var second = item.getLabels().getItem(1);
          check(
              first.getText().contains("left2") && second.getText().contains("right2"),
              "paired multiline labels");
          for (var label : item.getLabels()) {
            check(
                item.getLayout().toRectD().contains(label.getLayout().getBounds(), 0.001),
                "combined label must fit inside node");
          }
          var a = first.getLayout().getBounds();
          var b = second.getLayout().getBounds();
          check(
              a.getMaxX() < b.getX() && Math.abs(a.getY() - b.getY()) < 0.001,
              "non-overlapping aligned columns");
          arrange(manager.getTabbedPane());
          var right = detached.getController().view(SECONDARY_GRAPH);
          var raw = rightGraph.getBasicBlock(address);
          raw.setVisible(false);
          var jump = searchEditor(detached, 3);
          enter(jump, "c", 0);
          check(
              raw.isVisible()
                  && sameCenter(right.canvas.getCenter(), right.node(raw).getLayout().getCenter()),
              "secondary jump resolves an interior instruction");
          var camera = right.canvas.getViewport();
          enter(jump, "ffffffffffffffff", 0);
          check(
              right.canvas.getViewport().equals(camera)
                  && jump.getBackground().equals(Colors.GRAY224),
              "unknown unsigned address leaves the camera unchanged");
          enter(jump, "", 0);
          check(!jump.getBackground().equals(Colors.GRAY224), "blank address clears feedback");
          var primaryJump = searchEditor(detached, 2);
          check(
              primaryJump != jump && primaryJump.getText().isEmpty(), "independent address fields");
          enter(primaryJump, "B", 0);
          check(!primaryJump.getBackground().equals(Colors.GRAY224), "primary address field");
          var search = searchEditor(detached, 0);
          var searchMenu = menu(detached, "Search");
          check(searchMenu.getItemCount() == 12, "loaded Search menu exposes filters and results");
          var regex = searchMenu.getItem(5);
          var matchCase = searchMenu.getItem(6);
          var onlyVisible = searchMenu.getItem(7);
          var onlySelected = searchMenu.getItem(8);
          var showResults = searchMenu.getItem(10);
          var clearResults = searchMenu.getItem(11);
          check(!showResults.isEnabled() && !clearResults.isEnabled(), "initially empty results");
          regex.doClick(0);
          matchCase.doClick(0);
          var cameraBeforeInvalid = right.canvas.getViewport();
          enter(search, "[", 0);
          check(
              search.getToolTipText().contains("Invalid regular expression")
                  && !showResults.isEnabled()
                  && cameraBeforeInvalid.equals(right.canvas.getViewport()),
              "malformed regex is recoverable");
          enter(search, "RIGHT[12]", 0);
          check(!showResults.isEnabled(), "case sensitive");
          matchCase.doClick(0);
          enter(search, "RIGHT[12]", 0);
          check(
              showResults.isEnabled() && clearResults.isEnabled(),
              "valid regex with original case");
          var table = detached.getController().searchResultsTable();
          check(
              table.getRowCount() == 2 && table.getValueAt(0, 0).equals("Secondary"),
              "secondary matches only");
          var firstResult = (SearchResult) table.getValueAt(0, 3);
          check(
              firstResult.getText().contains("right1") && firstResult.getSide() == SECONDARY,
              "preserve original case");
          right.canvas.setViewPoint(new PointD(4500, 3700));
          table.setRowSelectionInterval(1, 1);
          check(
              sameCenter(right.canvas.getCenter(), right.node(raw).getLayout().getCenter()),
              "results table navigates matched side");
          clearResults.doClick(0);
          right.canvas.setViewPoint(new PointD(4900, 8000));
          var afterClear = right.canvas.getViewport();
          table.setRowSelectionInterval(0, 0);
          check(afterClear.equals(right.canvas.getViewport()), "stale result navigation ignored");
          check(search.getText().isEmpty() && !showResults.isEnabled(), "clear graph results");
          enter(search, "(?=right)", 0);
          check(
              !showResults.isEnabled() && afterClear.equals(right.canvas.getViewport()),
              "zero-width matches neither highlight nor move the camera");
          regex.doClick(0);
          onlyVisible.doClick(0);
          onlySelected.doClick(0);
          enter(search, "right2", 0);
          check(!showResults.isEnabled(), "both filters applied");
          onlyVisible.doClick(0);
          onlySelected.doClick(0);
          var left = detached.getController().view(PRIMARY_GRAPH);
          left.canvas.setZoom(0.5);
          enter(search, "LeFt2", InputEvent.SHIFT_DOWN_MASK);
          check(left.canvas.getZoom() > 0.5, "Shift+Enter zooms");
          var before = left.canvas.getViewport();
          check(!search.getBackground().equals(Colors.GRAY224), "multiline node search");
          enter(search, "LeFt2", InputEvent.CTRL_DOWN_MASK);
          check(
              sameCenter(
                  left.canvas.getCenter(),
                  left.node(leftGraph.getBasicBlock(address)).getLayout().getCenter()),
              "Ctrl+Enter cycles results");
          var afterCycle = left.canvas.getViewport();
          check(
              sameCenter(before.getCenter(), afterCycle.getCenter())
                  && Math.abs(before.getWidth() - afterCycle.getWidth()) < 1e-9
                  && Math.abs(before.getHeight() - afterCycle.getHeight()) < 1e-9,
              "cycling one result preserves zoom and center");
          enter(search, "left[2]", 0);
          check(
              search.getBackground().equals(Colors.GRAY224)
                  && afterCycle.equals(left.canvas.getViewport()),
              "literal miss leaves viewport unchanged");
          var another = searchEditor(detached, 2);
          check(
              another.getText().equalsIgnoreCase("B"), "preserve jump field across mode switches");
        });
    var reopened = new CallGraphViewLoader(request, manager);
    reopened.start();
    reopened.join(15000);
    check(
        !reopened.isAlive() && reopened.getException() == null, "call loader reopens after close");
    SwingUtilities.invokeAndWait(
        () -> {
          var tabs = manager.getTabbedPane();
          var second = (SwingGraphTab) manager.getTabPanel(null, null, diff);
          var flowTab = manager.getTabPanel(address, address, diff);
          check(flowTab != null, "matched flow still open");
          check(
              second != tab && active.get() == second && !primary.isSelected(),
              "reopen creates a clean tab");
          var left = second.getController().view(PRIMARY_GRAPH);
          check(
              left.canvas.getInputMode() != null && left.node(primary) != null,
              "new input handler and node owner");
          arrange(tabs);
          paintTab(tabs);
          left.canvas.zoomTo(1.75, left.node(primary).getLayout().getCenter());
          mouseClick(left, left.node(primary), MouseEvent.BUTTON1, 1);
          check(
              active.get() == second && primary.isSelected(),
              "single click selects without opening");
          mouseClick(left, left.node(primary), MouseEvent.BUTTON1, 2);
          check(
              active.get() == flowTab && tabs.getTabCount() == 3,
              "double click reuses matched flow");
          var staleSearch = searchEditor((SwingGraphTab) flowTab, 0);
          check(flowTab.requestClose(), "detached close");
          enter(staleSearch, "left2", 0);
          check(active.get() == second && tabs.getTabCount() == 2, "closed search cannot navigate");
          check(second.requestClose() && closed.get() == 4, "close after reopen");
          diff.removeListener(listener);
          int before = tabs.getChangeListeners().length;
          manager.removeListener();
          manager.removeListener();
          check(
              tabs.getChangeListeners().length == before - 1,
              "manager detaches only its own listener");
        });
  }

  private static void checkCallStartupFailure() throws Exception {
    var diff = flowOwner();
    var model =
        RawCombinedCallGraphBuilder.buildCombinedCallgraph(
            new MatchData(
                List.of(diff.getCallGraph(PRIMARY).getNodes().get(0).getMatch()), metadata()),
            diff.getCallGraph(PRIMARY),
            diff.getCallGraph(SECONDARY));
    var data = new CallGraphViewData(diff, model);
    var tabs = new JTabbedPane();
    tabs.addTab("Workspace", new JPanel());
    try (var views = SwingGraphViews.forCalls(data)) {
      views.bind(SwingSettingsTest.settings());
      var tab = tabFor(data, views);
      views.mount(tab, role -> new JTree(), role -> new JList<>());
      var canvas = views.view(PRIMARY_GRAPH);
      var failed = new IllegalStateException("configuration failed");
      try {
        ViewTabPanelInitializer.open(
            tab,
            message -> {
              throw failed;
            },
            view -> tabs.addTab(view.getTitle(), view),
            tabs::remove,
            () -> tabs.setSelectedComponent(tab));
        throw new AssertionError("ignored failed call startup");
      } catch (GraphCreationException expected) {
        check(expected.getCause() == failed, "setup failure preserved");
        check(
            tabs.getTabCount() == 1 && !diff.getViewManager().containsView(null, null),
            "failed call graph left a tab or view registration");
        check(
            tab.getView() == null && canvas.overview.getGraphComponent() == null,
            "failed call released views");
      }
    }
  }

  private static void graphKey(SwingGraphView view, int key, int modifiers) {
    var canvas = view.canvas;
    var event =
        new KeyEvent(
            canvas,
            KeyEvent.KEY_PRESSED,
            System.currentTimeMillis(),
            modifiers,
            key,
            KeyEvent.CHAR_UNDEFINED);
    java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(canvas, event);
  }

  private static void command(SwingGraphView view, Command command) {
    check(view.canvas.canExecuteCommand(command), "canvas command not available: " + command);
    view.canvas.executeCommand(command);
  }

  private static void wheel(SwingGraphView pane, int modifiers) {
    var surface = inputSurface(pane, 100, 80);
    surface.dispatchEvent(
        new MouseWheelEvent(
            surface,
            MouseEvent.MOUSE_WHEEL,
            System.currentTimeMillis(),
            modifiers,
            100,
            80,
            100,
            80,
            0,
            false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL,
            1,
            -1));
  }

  @Test
  public void graphWheelModifiersRespectModeAndSelection() throws Exception {
    runOnEdt(
        () -> {
          var settings = SwingSettingsTest.settings();
          var data = callsWithUnmatchedPeer();
          try (var views = SwingGraphViews.forCalls(data)) {
            views.bind(settings);
            views.setSynchronized(false);
            var pane = views.view(PRIMARY_GRAPH);
            var canvas = pane.canvas;
            canvas.setSize(600, 400);
            arrange(canvas);
            canvas.setNoFocusMouseWheelRecognizer(
                com.yworks.yfiles.view.input.IEventRecognizer.ALWAYS);
            canvas.setContentBounds(new RectD(-3000, -3000, 6000, 6000));
            var wheelEvents = new ArrayList<Double>();
            canvas.addWheelListener(event -> wheelEvents.add(event.getWheelDeltaY()));
            var target = pane.node(data.getRawGraph(PRIMARY).getFunction(new CAddress(1)));
            canvas.getSelection().add(target);
            for (var mode : List.of(EMouseAction.ZOOM, EMouseAction.SCROLL)) {
              settings.getMouseSettings().setMouseWheelAction(mode);
              int zoom = mode == EMouseAction.ZOOM ? 0 : InputEvent.CTRL_DOWN_MASK;
              int scroll = zoom ^ InputEvent.CTRL_DOWN_MASK;
              canvas.zoomTo(1, new PointD(300, 200));
              var initial = canvas.getCenter();
              wheel(pane, scroll);
              check(!wheelEvents.isEmpty(), "wheel reached graph component");
              var vertical = canvas.getCenter();
              check(
                  canvas.getZoom() == 1
                      && vertical.getY() < initial.getY()
                      && vertical.getX() == initial.getX(),
                  "vertical wheel scroll: "
                      + mode
                      + " scale="
                      + canvas.getZoom()
                      + " "
                      + initial
                      + " -> "
                      + vertical);
              wheel(pane, scroll | InputEvent.ALT_DOWN_MASK);
              var horizontal = canvas.getCenter();
              check(
                  canvas.getZoom() == 1
                      && horizontal.getX() < vertical.getX()
                      && horizontal.getY() == vertical.getY(),
                  "Alt-wheel scroll: " + mode);
              var cursor = new PointD(100, 80);
              var anchor = canvas.viewToWorldCoordinates(cursor);
              wheel(pane, zoom);
              var scale = canvas.getZoom();
              check(scale > 1, "wheel zoom: " + mode);
              check(
                  sameCenter(anchor, canvas.viewToWorldCoordinates(cursor)),
                  "ordinary wheel zoom keeps pointer anchored: " + mode);
              wheel(pane, zoom | InputEvent.SHIFT_DOWN_MASK);
              check(
                  canvas.getZoom() > scale
                      && sameCenter(canvas.getCenter(), target.getLayout().getCenter()),
                  "Shift-wheel centers selection: " + mode);
              canvas.setZoom(3);
              wheel(pane, zoom);
              check(canvas.getZoom() == 3, "wheel and keyboard share the zoom limit");
            }
          }
        });
  }

  @Test
  public void selectTextInsideEitherLabelWithoutChangingTheGraph() throws Exception {
    check(SearchLabelStyle.caretAt("ab\n\ncd", 50, 0) == 2, "line ends before newline");
    check(SearchLabelStyle.caretAt("ab\n\ncd", 0, 1000) == 4, "last line after a blank row");
    var copies = new ArrayList<String>();
    var fixture = callsWithUnmatchedPeer();
    var tab =
        ViewTabPanelInitializer.onEdt(
            () -> new SwingGraphTab(new Workspace(), fixture, null, (a, b) -> {}, copies::add));
    try {
      runOnEdt(
          () -> {
            var root = new javax.swing.JRootPane();
            root.setContentPane(tab);
            root.setSize(1250, 700);
            menuItem(menu(tab, "Mode"), "Combined View Mode").doClick(0);
            arrange(root);
          });
      for (int column : List.of(1, 0)) {
        var pane = ViewTabPanelInitializer.onEdt(() -> tab.getController().view(COMBINED_GRAPH));
        var label =
            ViewTabPanelInitializer.onEdt(
                () -> {
                  var data = (CallGraphViewData) tab.getView();
                  var pair =
                      data.getCombinedRawGraph()
                          .getCombinedFunction(new CAddress(1), new CAddress(1));
                  pair.setX(40);
                  pair.setY(50);
                  pane.canvas.setZoom(1.25);
                  pane.canvas.setViewPoint(PointD.ORIGIN);
                  return pane.node(pair).getLabels().getItem(column);
                });
        runOnEdt(
            () ->
                mouseClick(
                    pane,
                    label.getLayout().getBounds().getCenter(),
                    column == 0 ? MouseEvent.BUTTON1 : MouseEvent.BUTTON2,
                    1,
                    column == 0 ? InputEvent.ALT_DOWN_MASK : 0));
        runOnEdt(
            () -> {
              var input = (SwingGraphInputMode) pane.canvas.getInputMode();
              var mode =
                  input.getSortedModes().stream()
                      .filter(com.yworks.yfiles.view.input.TextEditorInputMode.class::isInstance)
                      .map(com.yworks.yfiles.view.input.TextEditorInputMode.class::cast)
                      .findFirst()
                      .orElseThrow();
              var editor = mode.getTextArea();
              paintCanvas(pane.canvas);
              check(
                  mode.isEditing() && editor.isVisible() && editor.getParent() != null,
                  "live text selection: "
                      + column
                      + " active="
                      + mode.isEditing()
                      + " parent="
                      + editor.getParent());
              check(
                  !editor.isEditable() && editor.getText().equals(label.getText()),
                  "only the requested column can be selected");
              check(editor.getCaretPosition() > 0, "caret starts near the clicked text");
              editor.setCaretPosition(1);
              var shiftRight =
                  KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, InputEvent.SHIFT_DOWN_MASK);
              var extend = editor.getActionMap().get(editor.getInputMap().get(shiftRight));
              for (int i = 0; i < 4; i++) {
                extend.actionPerformed(new java.awt.event.ActionEvent(editor, 0, "extend"));
              }
              check(
                  label.getText().substring(1, 5).equals(editor.getSelectedText()),
                  "keyboard range");
              int mask = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
              var key = KeyStroke.getKeyStroke(KeyEvent.VK_C, mask);
              var copy = editor.getActionMap().get(editor.getInputMap().get(key));
              check(
                  SwingUtilities.notifyAction(
                      copy,
                      key,
                      new KeyEvent(editor, KeyEvent.KEY_PRESSED, 1L, mask, KeyEvent.VK_C, 'C'),
                      editor,
                      key.getModifiers()),
                  "copy shortcut is bound");
              check(
                  copies.get(copies.size() - 1).equals(label.getText().substring(1, 5)),
                  "copy selected range only");
              var all = KeyStroke.getKeyStroke(KeyEvent.VK_A, mask);
              editor
                  .getActionMap()
                  .get(editor.getInputMap().get(all))
                  .actionPerformed(new java.awt.event.ActionEvent(editor, 0, "select-all"));
              check(
                  label.getText().equals(editor.getSelectedText()),
                  "select all only the active label");
              var insert = KeyStroke.getKeyStroke(KeyEvent.VK_INSERT, InputEvent.CTRL_DOWN_MASK);
              editor
                  .getActionMap()
                  .get(editor.getInputMap().get(insert))
                  .actionPerformed(new java.awt.event.ActionEvent(editor, 0, "copy"));
              check(
                  copies.get(copies.size() - 1).equals(label.getText()),
                  "Ctrl+Insert copies the active label");
              check(editor.getTransferHandler() == null, "no drag/drop or paste into graph labels");
              var escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);
              editor
                  .getActionMap()
                  .get(editor.getInputMap().get(escape))
                  .actionPerformed(new java.awt.event.ActionEvent(editor, 0, "escape"));
              check(!mode.isEditing(), "Escape dismisses the text selection");
              check(
                  pane.canvas.getSelection().getNodes().isEmpty() && !tab.hasChanged(),
                  "inspection never edits the graph");
            });
      }
    } finally {
      runOnEdt(tab::dispose);
    }
  }

  @Test
  public void arrowAndWheelPanningStopAtTheContentBoundary() throws Exception {
    runOnEdt(
        () -> {
          var settings = SwingSettingsTest.settings();
          settings.getMouseSettings().setMouseWheelAction(EMouseAction.SCROLL);
          try (var views = SwingGraphViews.forCalls(callsWithUnmatchedPeer())) {
            views.bind(settings);
            views.setSynchronized(false);
            var pane = views.view(PRIMARY_GRAPH);
            var canvas = pane.canvas;
            canvas.setSize(600, 400);
            arrange(canvas);
            canvas.setNoFocusMouseWheelRecognizer(
                com.yworks.yfiles.view.input.IEventRecognizer.ALWAYS);
            var content = new RectD(-500, -500, 1000, 1000);
            canvas.setContentBounds(content);
            canvas.zoomTo(1.25, PointD.ORIGIN);
            for (int i = 0; i < 40; i++) {
              views.pan(PRIMARY_GRAPH, 1, 0);
            }
            var right = canvas.getViewPoint();
            check(right.getX() > 0 && right.getX() < content.getMaxX(), "graph still visible");
            views.pan(PRIMARY_GRAPH, 1, 0);
            check(sameCenter(right, canvas.getViewPoint()), "stop at right boundary");
            views.pan(PRIMARY_GRAPH, -1, 0);
            check(
                sameCenter(new PointD(right.getX() - 40, right.getY()), canvas.getViewPoint()),
                "reverse by one step");
            canvas.zoomTo(2, PointD.ORIGIN);
            for (int i = 0; i < 40; i++) {
              wheel(pane, 0);
            }
            var top = canvas.getViewport();
            check(
                top.getCenter().getY() < 0 && top.getMaxY() > content.getY(),
                "wheel keeps content in view");
            wheel(pane, 0);
            check(sameCenter(top.getCenter(), canvas.getCenter()), "stop at upper boundary");
            check(canvas.getZoom() == 2, "scrolling does not zoom");
          }
        });
  }

  @Test
  public void graphKeyboardNavigation() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var copy = new ArrayList<String>();
          var tab = new SwingGraphTab(new Workspace(), data, null, (l, r) -> {}, copy::add);
          try {
            var views = tab.getController();
            views.setSynchronized(false);
            var left = views.view(PRIMARY_GRAPH);
            var right = views.view(SECONDARY_GRAPH);
            for (var view : List.of(left, right)) {
              view.canvas.setSize(600, 400);
              view.canvas.doLayout();
              view.canvas.setZoom(1.25);
              view.canvas.setViewPoint(new PointD(0, 0));
            }
            var a = data.getRawGraph(PRIMARY).getFunction(new CAddress(1));
            var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
            var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
            check(
                sameCenter(left.canvas.getViewPoint(), PointD.ORIGIN)
                    && sameCenter(right.canvas.getViewPoint(), PointD.ORIGIN)
                    && right.canvas.getZoom() == 1.25
                    && !b.isSelected(),
                "independent starting cameras");
            command(right, Command.MOVE_RIGHT);
            check(
                sameCenter(right.canvas.getViewPoint(), new PointD(40, 0))
                    && sameCenter(left.canvas.getViewPoint(), PointD.ORIGIN)
                    && !b.isSelected(),
                "arrow pans just the focused pane by 50 pixels; target="
                    + right.canvas.getViewPoint()
                    + ", other="
                    + left.canvas.getViewPoint()
                    + ", selected="
                    + b.isSelected());
            views.setSynchronized(true);
            command(right, Command.MOVE_UP);
            check(
                sameCenter(right.canvas.getViewPoint(), new PointD(40, -40))
                    && sameCenter(left.canvas.getViewPoint(), new PointD(0, -40)),
                "linked keyboard pan preserves offset");
            command(right, Command.MOVE_LEFT);
            command(right, Command.MOVE_DOWN);
            check(
                sameCenter(right.canvas.getViewPoint(), PointD.ORIGIN),
                "reverse pan at fractional zoom");
            lone.setVisible(false);
            command(right, Command.SELECT_ALL);
            check(
                a.isSelected() && b.isSelected() && !lone.isSelected(),
                "select visible nodes and sync immediately");
            views.undoSelection();
            check(!a.isSelected() && !b.isSelected(), "single undo for visible selection");
            lone.setVisible(true);
            views.setSynchronized(false);
            command(right, Command.SELECT_ALL);
            check(
                !a.isSelected() && b.isSelected() && lone.isSelected(),
                "independent selection follows keyboard owner");
            command(right, Command.COPY);
            check(
                copy.equals(List.of("00000001 Longer B1\n\n00000009 Longer B9\n\n")),
                "copy selected owner text in stable order: " + copy);
            views.undoSelection();
            check(!b.isSelected() && !lone.isSelected(), "undo multi-node command");
            command(right, Command.COPY);
            check(copy.size() == 1, "empty selection leaves clipboard unchanged");
            var combined = views.view(COMBINED_GRAPH);
            command(combined, Command.SELECT_ALL);
            command(combined, Command.COPY);
            check(
                copy.size() == 2
                    && copy.get(1)
                        .equals("00000001 A1\n00000001 Longer B1\n\n00000009 Longer B9\n\n"),
                "combined columns and one-sided row: " + copy);
            command(right, Command.INCREASE_ZOOM);
            check(
                right.canvas.getZoom() == 1.5625 && left.canvas.getZoom() == 1.25,
                "zoom on keyboard owner");
            right.canvas.setZoom(3);
            command(right, Command.INCREASE_ZOOM);
            check(right.canvas.getZoom() == 3, "keyboard zoom cap");
          } finally {
            tab.dispose();
          }
        });
  }

  @Test
  public void graphFitKeys() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var copied = new ArrayList<String>();
          var tab = new SwingGraphTab(new Workspace(), data, null, (l, r) -> {}, copied::add);
          try {
            var views = tab.getController();
            views.setSynchronized(false);
            var right = views.view(SECONDARY_GRAPH);
            var left = views.view(PRIMARY_GRAPH);
            var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
            var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
            lone.setX(750);
            for (var view : List.of(left, right)) {
              view.canvas.setSize(600, 400);
              view.canvas.doLayout();
              view.canvas.setZoom(1.25);
              // Keep the initial offset inside the scrollable area so Right can take a full step.
              view.canvas.setContentBounds(new RectD(0, 0, 3000, 3000));
              view.canvas.setViewPoint(new PointD(1300, 2400));
            }
            var peer = left.canvas.getViewport();
            graphKey(right, KeyEvent.VK_RIGHT, 0);
            check(
                sameCenter(right.canvas.getViewPoint(), new PointD(1340, 2400))
                    && peer.equals(left.canvas.getViewport()),
                "right arrow routes to pan");
            var before = right.canvas.getViewport();
            graphKey(right, KeyEvent.VK_M, 0);
            check(
                !before.equals(right.canvas.getViewport())
                    && peer.equals(left.canvas.getViewport()),
                "M fits the keyboard pane");
            b.setSelected(true);
            graphKey(right, KeyEvent.VK_S, 0);
            check(
                sameCenter(right.canvas.getCenter(), right.node(b).getLayout().getCenter())
                    && right.canvas.getZoom() <= 3,
                "S zooms to selected");
            right.canvas.setZoom(1);
            graphKey(right, KeyEvent.VK_PLUS, 0);
            check(right.canvas.getZoom() == 1.25, "plus zooms in");
            graphKey(right, KeyEvent.VK_SUBTRACT, 0);
            check(right.canvas.getZoom() == 1, "numeric minus zooms out");
            graphKey(right, KeyEvent.VK_EQUALS, InputEvent.SHIFT_DOWN_MASK);
            check(right.canvas.getZoom() == 1.25, "US keyboard plus");
            graphKey(right, KeyEvent.VK_MINUS, 0);
            check(right.canvas.getZoom() == 1, "minus zooms out");
            int shortcut = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
            graphKey(right, KeyEvent.VK_A, shortcut);
            check(b.isSelected() && lone.isSelected(), "keyboard selects all shown");
            graphKey(right, KeyEvent.VK_C, shortcut);
            check(
                copied.equals(List.of("00000001 Longer B1\n\n00000009 Longer B9\n\n")),
                "copy shortcut emits only text from this pane");
            views.undoSelection();
            check(b.isSelected() && !lone.isSelected(), "restore pre-shortcut selection");
            check(peer.equals(left.canvas.getViewport()), "shortcuts leave independent peer alone");
          } finally {
            tab.dispose();
          }
        });
  }

  private static CallGraphViewData callsWithUnmatchedPeer() throws Exception {
    var a = function(1, PRIMARY);
    var b = function(1, SECONDARY);
    var match = match(1);
    a.setMatch(b, match);
    b.setMatch(a, match);
    var lone = function(9, SECONDARY);
    var primary = new RawCallGraph(List.of(a), List.of(), PRIMARY);
    var secondary = new RawCallGraph(List.of(b, lone), List.of(), SECONDARY);
    var graph =
        RawCombinedCallGraphBuilder.buildCombinedCallgraph(
            new MatchData(List.of(match), metadata()), primary, secondary);
    return new CallGraphViewData(diff(primary, secondary), graph);
  }

  private static int highlightedPixels(
      BufferedImage image, RectD label, double from, double to, int row, int rows) {
    int hits = 0;
    int x0 = (int) Math.ceil(label.getX() + from * label.getWidth());
    int x1 = (int) Math.floor(label.getX() + to * label.getWidth());
    int y0 = (int) Math.ceil(label.getY() + row * label.getHeight() / rows);
    int y1 = (int) Math.floor(label.getY() + (row + 1) * label.getHeight() / rows);
    for (int y = y0 + 1; y < y1 - 1; y++) {
      for (int x = x0 + 1; x < x1 - 1; x++) {
        if (image.getRGB(x, y) == Colors.SEARCH_HIGHLIGHT_COLOR.getRGB()) {
          hits++;
        }
      }
    }
    return hits;
  }

  @Test
  public void inlineSearchKeepsColumnsAndRepeatedHitsInPlace() throws Exception {
    runOnEdt(
        () -> {
          var a = function(1, PRIMARY);
          var b =
              new RawFunction(
                  new CAddress(1), "BBB\n\nBBB   BBB   \n", EFunctionType.NORMAL, SECONDARY);
          var match = match(1);
          a.setMatch(b, match);
          b.setMatch(a, match);
          var primary = new RawCallGraph(List.of(a), List.of(), PRIMARY);
          var secondary = new RawCallGraph(List.of(b), List.of(), SECONDARY);
          var model =
              RawCombinedCallGraphBuilder.buildCombinedCallgraph(
                  new MatchData(List.of(match), metadata()), primary, secondary);
          var data = new CallGraphViewData(diff(primary, secondary), model);
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
          try (var views = SwingGraphViews.forCalls(data)) {
            views.bind(settings);
            var pane = views.view(COMBINED_GRAPH);
            var pair = model.getCombinedFunction(a.getAddress(), b.getAddress());
            pair.setX(30);
            pair.setY(35);
            var node = pane.node(pair);
            var left = node.getLabels().getItem(0);
            var right = node.getLabels().getItem(1);
            var original = right.getStyle();
            var box = node.getLayout().toRectD();
            var bounds = right.getLayout().getBounds();
            var text = right.getText();
            var canvas = pane.canvas;
            canvas.setSize(550, 240);
            canvas.doLayout();
            canvas.setViewPoint(PointD.ORIGIN);
            var before = render(pane, true);
            int divider = (int) box.getCenter().getX() - 1;
            check(
                before.getRGB(divider, (int) box.getY() + 3) == Color.BLACK.getRGB()
                    && before.getRGB(divider, (int) box.getMaxY() - 3) == Color.BLACK.getRGB(),
                "combined divider spans unequal labels");
            var full = render(pane, false);
            canvas.setZoom(.25);
            canvas.setViewPoint(PointD.ORIGIN);
            var zoomed = render(pane, true);
            check(
                zoomed.getRGB(divider / 4, (int) box.getCenter().getY() / 4)
                    != Color.BLACK.getRGB(),
                "small labels are hidden in the viewport");
            var atLowZoom = render(pane, false);
            check(
                Arrays.equals(
                    full.getRGB(0, 0, full.getWidth(), full.getHeight(), null, 0, full.getWidth()),
                    atLowZoom.getRGB(
                        0,
                        0,
                        atLowZoom.getWidth(),
                        atLowZoom.getHeight(),
                        null,
                        0,
                        atLowZoom.getWidth())),
                "full export remains detailed regardless of viewport scale");
            canvas.setZoom(1);
            canvas.setViewPoint(PointD.ORIGIN);
            check(views.findText("bbb", false, false), "secondary search");
            canvas.setViewPoint(PointD.ORIGIN);
            var result = render(pane, true);
            check(
                highlightedPixels(result, bounds, .75, 1, 0, 3) > 50
                    && highlightedPixels(result, bounds, 0, .25, 2, 3) > 50
                    && highlightedPixels(result, bounds, .5, .75, 2, 3) > 50,
                "three separate inline hits");
            check(
                highlightedPixels(result, bounds, 0, 1, 1, 3) == 0
                    && highlightedPixels(result, bounds, .25, .5, 2, 3) == 0
                    && highlightedPixels(result, left.getLayout().getBounds(), 0, 1, 0, 1) == 0,
                "blank row, gap and primary text stay unmarked");
            check(
                node.getLayout().toRectD().equals(box)
                    && right.getLayout().getBounds().equals(bounds)
                    && right.getText().equals(text)
                    && !pair.isSelected(),
                "highlight is presentation only");
            views.clearSearch();
            var after = render(pane, true);
            int w = before.getWidth();
            int h = before.getHeight();
            check(
                right.getStyle() == original
                    && Arrays.equals(
                        before.getRGB(0, 0, w, h, null, 0, w),
                        after.getRGB(0, 0, w, h, null, 0, w)),
                "clear restores the same label and pixels");
          }
        });
  }

  private static BufferedImage paintCanvas(Component canvas) {
    var result =
        new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_ARGB);
    var g = result.createGraphics();
    try {
      canvas.paint(g);
    } finally {
      g.dispose();
    }
    return result;
  }

  @Test
  public void lastCharacterSurvivesFractionalZoom() throws Exception {
    runOnEdt(
        () -> {
          var block = block(1, PRIMARY);
          block.setX(20);
          block.setY(50);
          String prefix = "00001000  primary_matched_" + "0".repeat(32);
          try (var pane =
              SwingGraphView.side(PRIMARY, List.of(block), List.of(), n -> prefix + "M")) {
            var node = pane.node(block);
            var canvas = pane.canvas;
            canvas.setSize(1400, 240);
            arrange(canvas);
            for (double zoom : List.of(.85, .95, 1.0, 1.125, 1.4, 1.75)) {
              canvas.setZoom(zoom);
              canvas.setViewPoint(PointD.ORIGIN);
              var label = node.getLabels().getItem(0);
              canvas.getGraph().setLabelText(label, prefix + "M");
              canvas.getGraph().adjustLabelPreferredSize(label);
              var before = List.of(paintCanvas(canvas), render(pane, true));
              canvas.getGraph().setLabelText(label, prefix + "I");
              canvas.getGraph().adjustLabelPreferredSize(label);
              var after = List.of(paintCanvas(canvas), render(pane, true));
              // The two monospace labels differ only at the last character.
              var bounds = node.getLabels().getItem(0).getLayout().getBounds();
              int x = (int) Math.floor((bounds.getMaxX() - 14) * zoom);
              int y = (int) Math.floor(bounds.getY() * zoom);
              int width = (int) Math.ceil(14 * zoom);
              int height = (int) Math.ceil(bounds.getHeight() * zoom);
              for (int i = 0; i < before.size(); i++) {
                check(
                    !Arrays.equals(
                        before.get(i).getRGB(x, y, width, height, null, 0, width),
                        after.get(i).getRGB(x, y, width, height, null, 0, width)),
                    (i == 0 ? "canvas" : "export") + " final character clipped at zoom " + zoom);
              }
            }
          }
        });
  }

  @Test
  public void inlineSearchFollowsSecondaryOnlyLabelAtZoom() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
          try (var views = SwingGraphViews.forCalls(data)) {
            views.bind(settings);
            var unmatched = data.getCombinedRawGraph().getCombinedFunction(null, new CAddress(9));
            var other =
                data.getCombinedRawGraph().getCombinedFunction(new CAddress(1), new CAddress(1));
            other.setX(-400);
            var combined = views.view(COMBINED_GRAPH);
            var right = views.view(SECONDARY_GRAPH);
            var label = combined.node(unmatched).getLabels().getItem(0);
            var rightLabel = right.node(unmatched.getRawNode(SECONDARY)).getLabels().getItem(0);
            var original = label.getStyle();
            var originalRight = rightLabel.getStyle();
            var canvas = combined.canvas;
            canvas.setSize(600, 320);
            arrange(canvas);
            views.setSearchOption(GraphViewCommands.SearchOption.REGEX, true);
            check(views.findText("Longer B[9]", false, false), "secondary-only match");
            check(
                rightLabel.getStyle() != originalRight,
                "linked single pane highlights the same result");
            canvas.setZoom(1.75);
            unmatched.setX(32.5);
            for (double y : List.of(33.25, 108.75)) {
              unmatched.setY(y);
              canvas.setViewPoint(new PointD(11.25, 2.5));
              var world = label.getLayout().getBounds();
              var corner = canvas.worldToViewCoordinates(new PointD(world.getX(), world.getY()));
              var bounds =
                  new RectD(
                      corner.getX(),
                      corner.getY(),
                      world.getWidth() * canvas.getZoom(),
                      world.getHeight() * canvas.getZoom());
              for (var image : List.of(paintCanvas(canvas), render(combined, true))) {
                check(
                    highlightedPixels(image, bounds, .55, 1, 0, 1) > 200
                        && highlightedPixels(image, bounds, 0, .45, 0, 1) == 0,
                    "match follows moved label at fractional zoom, outside the address");
              }
            }
            views.setSearchOption(GraphViewCommands.SearchOption.CASE_SENSITIVE, true);
            check(
                label.getStyle() == original && rightLabel.getStyle() == originalRight,
                "changing options removes both highlights");
            check(
                !views.findText("(?=Longer)", false, false) && label.getStyle() == original,
                "zero-width regex leaves no decoration");
          }
        });
  }

  @Test
  public void colorTargetsAndSearchOverlay() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var a = data.getRawGraph(PRIMARY).getFunction(new CAddress(1));
          var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
          var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
          var pair = data.getCombinedRawGraph().getCombinedFunction(a.getAddress(), b.getAddress());
          var single = data.getCombinedRawGraph().getCombinedFunction(null, lone.getAddress());
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
          try (var views = SwingGraphViews.forCalls(data)) {
            views.bind(settings);
            views.mount(tabFor(data, views), text -> {});
            var original = a.getColor();
            var left = views.view(PRIMARY_GRAPH);
            left.canvas.getSelection().add(left.node(a));
            views.colorNodes(node -> node.isSelected(), Color.CYAN);
            check(
                Color.CYAN.equals(a.getColor())
                    && Color.CYAN.equals(b.getColor())
                    && Color.CYAN.equals(pair.getColor())
                    && !Color.CYAN.equals(single.getColor()),
                "flush queued selection before coloring synchronized panes");
            views.colorNodes(node -> !node.isSelected(), Color.ORANGE);
            check(
                Color.ORANGE.equals(lone.getColor())
                    && Color.ORANGE.equals(single.getColor())
                    && Color.CYAN.equals(a.getColor()),
                "only unselected nodes recolored");
            views.colorNodes(node -> true, null);
            check(
                Color.CYAN.equals(a.getColor()) && Color.ORANGE.equals(lone.getColor()),
                "cancel keeps colors");
            settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
            settings.setFocusSide(SECONDARY);
            lone.setVisible(false);
            views.colorNodes(node -> !node.isVisible(), Color.PINK);
            check(
                Color.PINK.equals(lone.getColor())
                    && Color.ORANGE.equals(single.getColor())
                    && Color.CYAN.equals(b.getColor()),
                "invisible nodes in active view only");
            settings.setFocusSide(PRIMARY);
            check(views.findText("A1", false, false), "highlight for recolor");
            views.colorNodes(node -> node.isSelected(), Color.MAGENTA);
            var style = (ShapeNodeStyle) left.node(a).getStyle();
            check(
                Color.MAGENTA.equals(style.getPaint())
                    && Colors.SEARCH_HIGHLIGHT_COLOR.equals(style.getPen().getPaint()),
                "visible fill and search marker remain independent");
            views.clearSearch();
            check(
                Color.MAGENTA.equals(((ShapeNodeStyle) left.node(a).getStyle()).getPaint())
                    && Color.CYAN.equals(b.getColor()),
                "clearing highlight keeps pane colors");
            settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
            views.colorNodes(node -> node.isSelected(), Color.BLUE);
            check(
                Color.BLUE.equals(pair.getColor())
                    && Color.MAGENTA.equals(a.getColor())
                    && Color.CYAN.equals(b.getColor()),
                "combined-only recolor");
            views.resetNodeColors(null);
            check(
                original.equals(a.getColor())
                    && original.equals(pair.getColor())
                    && original.equals(b.getColor())
                    && Colors.SECONDARY_BASE.equals(lone.getColor())
                    && !lone.isVisible(),
                "global reset leaves visibility alone");
          }
        });
  }

  @Test
  public void criteriaFollowModeAndNeverPartlyApply() throws Exception {
    runOnEdt(
        () -> {
          var data = callsWithUnmatchedPeer();
          var a = data.getRawGraph(PRIMARY).getFunction(new CAddress(1));
          var b = data.getRawGraph(SECONDARY).getFunction(new CAddress(1));
          var lone = data.getRawGraph(SECONDARY).getFunction(new CAddress(9));
          var pair = data.getCombinedRawGraph().getCombinedFunction(a.getAddress(), b.getAddress());
          var single = data.getCombinedRawGraph().getCombinedFunction(null, lone.getAddress());
          var settings = SwingSettingsTest.settings();
          settings.setGraphSyncMode(EGraphSynchronization.SYNC);
          settings.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
          try (var views = SwingGraphViews.forCalls(data)) {
            views.bind(settings);
            views.mount(tabFor(data, views), text -> {});
            var text =
                (TextCriterion) views.selectionCriteria().getConditions().get(0).createCriterion();
            var main = (JPanel) text.getCriterionPanel().getComponent(0);
            var editor = (JTextField) ((JPanel) main.getComponent(0)).getComponent(0);
            editor.setText("Longer B1");
            views.selectByCriteria(text.predicate());
            check(
                a.isSelected() && b.isSelected() && pair.isSelected() && !single.isSelected(),
                "either side selects the synchronized pair");
            views.selectByCriteria(node -> node == lone);
            check(
                !a.isSelected()
                    && !b.isSelected()
                    && !pair.isSelected()
                    && lone.isSelected()
                    && single.isSelected(),
                "one-sided match replaces pair");
            views.undoSelection();
            check(
                a.isSelected() && b.isSelected() && !lone.isSelected(),
                "one undo restores selection");
            settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
            views.selectByCriteria(node -> node == single);
            check(
                !pair.isSelected() && single.isSelected(),
                "combined condition uses combined owner");
            views.selectByCriteria(text.predicate());
            check(
                pair.isSelected() && !single.isSelected(),
                "combined text includes secondary label");
            settings.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
            settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
            settings.setFocusSide(SECONDARY);
            views.selectByCriteria(node -> node == lone);
            check(
                a.isSelected() && !b.isSelected() && lone.isSelected(),
                "independent view changes focused side only");
            var evaluated = new AtomicInteger();
            assertThrows(
                IllegalStateException.class,
                () ->
                    views.selectByCriteria(
                        node -> {
                          if (evaluated.incrementAndGet() == 2) {
                            throw new IllegalStateException("failed second predicate");
                          }
                          return !node.isSelected();
                        }));
            check(
                a.isSelected() && !b.isSelected() && lone.isSelected(),
                "evaluation failure does not partly apply");
            settings.getProximitySettings().setProximityBrowsing(true);
            settings.getProximitySettings().setProximityBrowsingFrozen(true);
            lone.setVisible(false);
            views.selectByCriteria(node -> false);
            check(lone.isSelected() && !lone.isVisible(), "do not change frozen hidden items");
            settings.getProximitySettings().setProximityBrowsingFrozen(false);
            views.selectByCriteria(node -> false);
            check(!lone.isSelected() && a.isSelected(), "clear only the active unfrozen side");
          }
        });
  }

  private static void checkCalls() throws Exception {
    var a = function(1, PRIMARY);
    var b = function(2, PRIMARY);
    var c = function(1, SECONDARY);
    var d = function(2, SECONDARY);
    var singleA = function(3, PRIMARY);
    var singleB = function(3, SECONDARY);
    var first = match(1);
    var second = match(2);
    a.setMatch(c, first);
    c.setMatch(a, first);
    b.setMatch(d, second);
    d.setMatch(b, second);
    var ab = new RawCall(a, b, new CAddress(8), PRIMARY);
    var cd = new RawCall(c, d, new CAddress(8), SECONDARY);
    ab.setMatchState(true, cd);
    cd.setMatchState(true, ab);
    var parallel = new RawCall(a, b, new CAddress(9), PRIMARY);
    var extra = new RawCall(d, singleB, new CAddress(10), SECONDARY);
    var primary = new RawCallGraph(List.of(a, b, singleA), List.of(ab, parallel), PRIMARY);
    var secondary = new RawCallGraph(List.of(c, d, singleB), List.of(cd, extra), SECONDARY);
    var model =
        RawCombinedCallGraphBuilder.buildCombinedCallgraph(
            new MatchData(List.of(first, second), metadata()), primary, secondary);
    check(model.nodeCount() == 4 && model.edgeCount() == 3, "combined call model");
    var pair = model.getCombinedFunction(a.getAddress(), c.getAddress());
    var unmatched = model.getCombinedFunction(null, singleB.getAddress());
    var data = new CallGraphViewData(diff(primary, secondary), model);
    var views = SwingGraphViews.forCalls(data);
    var tab = tabFor(data, views);
    var left = views.view(PRIMARY_GRAPH);
    var right = views.view(SECONDARY_GRAPH);
    var combined = views.view(COMBINED_GRAPH);
    var shared = views.view(SUPER_GRAPH);
    var expectedRoute = new ArrayList<PointD>();
    var expectedPosition = new AtomicReference<PointD>();
    try {
      var graphs = new HashSet<>();
      for (EGraph role : EGraph.values()) {
        var v = views.view(role);
        graphs.add(v.canvas.getGraph());
        v.canvas.setSize(role == PRIMARY_GRAPH ? 620 : 390, 300);
        v.canvas.doLayout();
        check(v.overview.getGraphComponent() == v.canvas, "overview ownership " + role);
      }
      check(graphs.size() == 4, "four independent graph owners");
      var preferences = SwingSettingsTest.settings();
      preferences.setGraphSyncMode(EGraphSynchronization.ASYNC);
      preferences.getLayoutSettings().setAutomaticLayouting(false);
      views.bind(preferences);
      var initialBox = combined.node(pair).getLayout().toRectD();
      var messages = new ArrayList<String>();
      check(
          data.getRawGraph(PRIMARY) == primary && data.getRawGraph(SECONDARY) == secondary,
          "call view must share raw graph owners");
      var manager = data.getDiff().getViewManager();

      check(
          tab.getIcon().getIconWidth() > 0
              && "A vs B".equals(tab.getTitle())
              && tab.getTitle().equals(GraphTitlePainter.buildTitle(data, COMBINED_GRAPH)),
          "call tab icon, title and combined header");
      views.mount(tab, role -> new JTree(), role -> new JList<>());
      var tabs = new JTabbedPane();
      tabs.addTab("Workspace", new JPanel());
      ViewTabPanelInitializer.open(
          tab,
          messages::add,
          view -> {
            messages.add("add");
            tabs.addTab(view.getTitle(), view);
          },
          tabs::remove,
          () -> {
            messages.add("select");
            tabs.setSelectedComponent(tab);
          });
      check(
          manager.containsView(null, null)
              && !manager.containsView(a.getAddress(), null)
              && manager.getCallGraphViewData(data.getDiff()) == data
              && manager.getCallGraphViewData(flowOwner()) == null,
          "call view lookup respects owner");
      check(
          messages.equals(
                  List.of(
                      "add",
                      "Creating view...",
                      "Configuring view...",
                      "Laying out graphs...",
                      "select"))
              && tabs.getSelectedComponent() == tab
              && initialBox.equals(combined.node(pair).getLayout().toRectD()),
          "call loader kept saved positions with automatic layout off");
      check(
          left.node(a)
              .getLabels()
              .getItem(0)
              .getText()
              .equals(a.getAddress().toHexString() + " " + a.getName()),
          "call graph label");
      check(
          singleA.getColor().equals(Colors.PRIMARY_BASE)
              && singleB.getColor().equals(Colors.SECONDARY_BASE)
              && ab.getColor().equals(Colors.CALL_MATCHED),
          "call graph colors");
      checkEdgePen(left.edge(ab), DashStyle.getSolid(), ab.getColor());
      checkEdgePen(left.edge(parallel), DashStyle.getSolid(), parallel.getColor());
      checkEdgePen(right.edge(extra), DashStyle.getSolid(), extra.getColor());
      check(shared.canvas.getInputMode() == null, "shared layout has no user input mode");
      preferences.setFocusSide(SECONDARY);
      var peerCamera = right.canvas.getViewport();
      singleA.setX(-431.5);
      singleA.setY(156.75);
      singleA.setVisible(false);
      views.focusCallGraph(singleA.getAddress());
      check(
          singleA.isVisible()
              && sameCenter(left.canvas.getCenter(), left.node(singleA).getLayout().getCenter()),
          "primary address wins even with secondary focus");
      check(right.canvas.getViewport().equals(peerCamera), "independent call camera");
      var primaryCamera = left.canvas.getViewport();
      views.focusCallGraph(new CAddress(999));
      check(left.canvas.getViewport().equals(primaryCamera), "unknown address leaves camera alone");
      preferences.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
      var primaryOnly = model.getCombinedFunction(singleA.getAddress(), null);
      primaryOnly.setX(842);
      unmatched.setX(-842);
      views.focusCallGraph(singleA.getAddress());
      check(
          sameCenter(
              combined.canvas.getCenter(), combined.node(primaryOnly).getLayout().getCenter()),
          "combined camera distinguishes same-address unmatched functions");
      check(
          left.canvas.getViewport().equals(primaryCamera),
          "combined focus leaves other panes alone");
      check(
          views.jumpToAddress(SECONDARY, singleB.getAddress())
              && sameCenter(
                  combined.canvas.getCenter(), combined.node(unmatched).getLayout().getCenter()),
          "same-address secondary combined jump");
      check(
          views.findText("longer b3", false, false)
              && sameCenter(
                  combined.canvas.getCenter(), combined.node(unmatched).getLayout().getCenter()),
          "secondary label in combined search");
      preferences.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
      preferences.setGraphSyncMode(EGraphSynchronization.SYNC);
      views.focusCallGraph(a.getAddress());
      check(
          sameCenter(left.canvas.getCenter(), right.canvas.getCenter())
              && left.canvas.getZoom() == right.canvas.getZoom(),
          "sync focus even at unchanged zoom");
      preferences.setGraphSyncMode(EGraphSynchronization.ASYNC);
      preferences.setFocusSide(PRIMARY);
      check(left.node(a) != right.node(c) && right.node(a) == null, "same-address peer isolation");
      var searchPeer = right.canvas.getViewport();
      var searchZoom = left.canvas.getZoom();
      check(!views.findText("longer b3", false, false), "independent pane excludes peer text");
      check(
          views.findText("A3", false, false)
              && sameCenter(left.canvas.getCenter(), left.node(singleA).getLayout().getCenter())
              && left.canvas.getZoom() == searchZoom
              && searchPeer.equals(right.canvas.getViewport()),
          "text search pans without changing zoom or moving peer");
      b.setX(700);
      check(
          views.findText("A", false, false)
              && sameCenter(left.canvas.getCenter(), left.node(a).getLayout().getCenter()),
          "first hit by address");
      check(
          views.findText("A", false, false)
              && sameCenter(left.canvas.getCenter(), left.node(b).getLayout().getCenter()),
          "next hit by address");
      check(
          views.findText("A", true, true)
              && sameCenter(left.canvas.getCenter(), left.node(a).getLayout().getCenter()),
          "previous hit");
      check(
          views.findText("A", true, false)
              && sameCenter(left.canvas.getCenter(), left.node(singleA).getLayout().getCenter()),
          "previous wraps");
      check(views.findText("", false, false), "clear node search");
      check(
          !a.isSelected() && !b.isSelected() && !singleA.isSelected(),
          "search preserves selection");
      views.setSearchOption(GraphViewCommands.SearchOption.SELECTED_ONLY, true);
      a.setSelected(true);
      check(views.findText("A", false, false), "search selected node");
      var savedBorder = a.getBorderColor();
      a.setBorderColor(Color.MAGENTA);
      var style = (ShapeNodeStyle) left.node(a).getStyle();
      check(
          Colors.SEARCH_HIGHLIGHT_COLOR.equals(style.getPen().getPaint())
              && Color.MAGENTA.equals(a.getBorderColor()),
          "search overlay leaves model border editable");
      views.clearSearch();
      check(
          Color.MAGENTA.equals(((ShapeNodeStyle) left.node(a).getStyle()).getPen().getPaint()),
          "clear restores current border, not the one from search start");
      a.setBorderColor(savedBorder);
      views.setSearchOption(GraphViewCommands.SearchOption.VISIBLE_ONLY, true);
      check(views.findText("A", false, false), "both filters allow selected visible item");
      a.setVisible(false);
      check(
          !views.findText("A", false, false) && !a.isVisible(),
          "visibility change invalidates identical filtered query");
      a.setVisible(true);
      a.setSelected(true);
      check(views.findText("A", false, false), "visible result returns");
      a.setSelected(false);
      check(!views.findText("A", false, false), "selection change invalidates identical query");
      views.setSearchOption(GraphViewCommands.SearchOption.SELECTED_ONLY, false);
      views.setSearchOption(GraphViewCommands.SearchOption.VISIBLE_ONLY, false);
      views.clearSearch();
      check(
          views.jumpToAddress(SECONDARY, singleB.getAddress())
              && sameCenter(right.canvas.getCenter(), right.node(singleB).getLayout().getCenter()),
          "address command targets secondary despite primary focus");
      check(
          left.node(a).getLayout().getWidth() == right.node(c).getLayout().getWidth(),
          "matched widths");
      check(
          combined.node(pair).getLayout().getWidth()
              == left.node(a).getLayout().getWidth() * 2 + 20,
          "paired width");
      check(
          combined.node(unmatched).getLayout().getWidth()
              == right.node(singleB).getLayout().getWidth(),
          "single width");
      left.canvas.getSelection().add(left.node(a));
      views.selectionChanged(PRIMARY_GRAPH);
      check(a.isSelected() && !c.isSelected() && !pair.isSelected(), "independent selection");
      check(ab.isSelected() && parallel.isSelected() && !cd.isSelected(), "all incident edges");
      var peerViewport = right.canvas.getViewport();
      views.zoomToSelectedNodes();
      check(
          sameCenter(left.canvas.getCenter(), left.node(a).getLayout().getCenter())
              && right.canvas.getViewport().equals(peerViewport),
          "independent selection zoom ignores incident edges and leaves peer alone");
      singleB.setSelected(true);
      views.setSynchronized(true);
      views.selectionChanged(PRIMARY_GRAPH);
      check(c.isSelected() && pair.isSelected() && cd.isSelected(), "mapped selection");
      check(
          singleB.isSelected() && unmatched.isSelected() && !singleA.isSelected(),
          "unmatched kept");
      singleB.setX(1300);
      views.zoomToSelectedNodes();
      check(
          sameCenter(left.canvas.getCenter(), right.canvas.getCenter())
              && left.canvas.getZoom() == right.canvas.getZoom()
              && left.canvas.getViewport().contains(left.node(a).getLayout().toRectD(), 0.001)
              && right
                  .canvas
                  .getViewport()
                  .contains(right.node(singleB).getLayout().toRectD(), 0.001),
          "shared fit includes peer-only selection across unequal panes");
      preferences.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
      var previous = left.canvas.getViewport();
      combined.canvas.setViewPoint(new PointD(6000, 8000));
      views.zoomToSelectedNodes();
      check(
          combined.canvas.getViewport().contains(combined.node(pair).getLayout().toRectD(), 0.001)
              && combined
                  .canvas
                  .getViewport()
                  .contains(combined.node(unmatched).getLayout().toRectD(), 0.001)
              && left.canvas.getViewport().equals(previous),
          "combined fit leaves the split camera unchanged");
      preferences.setDiffViewMode(EDiffViewMode.NORMAL_VIEW);
      for (var node : shared.canvas.getGraph().getNodes()) {
        var raw = (SuperViewNode) node.getTag();
        check(raw.isSelected() == raw.getCombinedNode().isSelected(), "shared selection");
      }
      combined.canvas.getSelection().clear();
      views.selectionChanged(COMBINED_GRAPH);
      check(
          !singleB.isSelected() && !a.isSelected() && !c.isSelected() && !cd.isSelected(),
          "clear combined selection");
      right.canvas.getSelection().add(right.node(d));
      views.selectionChanged(SECONDARY_GRAPH);
      check(b.isSelected() && d.isSelected() && extra.isSelected(), "reverse selection");
      views.layout(PRIMARY_GRAPH, new HierarchicalLayout());
      check(
          left.node(a).getLayout().toRectD().equals(right.node(c).getLayout().toRectD()),
          "synchronized coordinates");
      check(route(left.edge(ab)).equals(route(right.edge(cd))), "ports and bends copied");
      check(!route(left.edge(ab)).equals(route(left.edge(parallel))), "parallel routes distinct");
      views.setSynchronized(false);
      var unchanged = right.node(c).getLayout().toRectD();
      views.layout(PRIMARY_GRAPH, new CircularLayout());
      check(unchanged.equals(right.node(c).getLayout().toRectD()), "independent layout");
      left.canvas.setViewPoint(new PointD(10, 12));
      right.canvas.setViewPoint(new PointD(-10, -12));
      views.setSynchronized(true);
      left.canvas.setViewPoint(new PointD(15.25, 10.5));
      check(right.canvas.getViewPoint().equals(new PointD(-4.75, -13.5)), "relative pan");
      right.canvas.setZoom(1.5);
      check(!sameCenter(new PointD(15, 0), new PointD(15.25, 0)), "pan error control");
      check(
          left.canvas.getZoom() == 1.5
              && sameCenter(left.canvas.getCenter(), right.canvas.getCenter()),
          "zoom with unequal widths: "
              + left.canvas.getCenter()
              + " and "
              + right.canvas.getCenter());
      a.setColor(Color.CYAN);
      a.setX(5.75);
      a.setY(-25.25);
      a.setWidth(140);
      a.setHeight(30);
      var layout = left.node(a).getLayout();
      check(
          layout.getX() == 5.75
              && layout.getY() == -25.25
              && layout.getWidth() == 140
              && layout.getHeight() == 30,
          "live node geometry");
      check(Color.CYAN.equals(((ShapeNodeStyle) left.node(a).getStyle()).getPaint()), "live paint");
      ab.clearBends();
      ab.addBend(5, 9);
      ab.insertBend(0, 5, 9);
      var removed = ab.getBends().get(0);
      ab.getBends().get(1).setX(17);
      check(
          route(left.edge(ab)).subList(1, 3).equals(List.of(new PointD(5, 9), new PointD(17, 9))),
          "equal bend ownership");
      ab.removeBend(0);
      removed.setX(22);
      check(left.edge(ab).getBends().size() == 1, "removed bend detached");
      ab.clearBends();
      check(left.edge(ab).getBends().size() == 0, "cleared bends");
      views.layout(PRIMARY_GRAPH, new HierarchicalLayout());
      expectedRoute.addAll(route(left.edge(parallel)));
      expectedPosition.set(left.node(b).getLayout().getCenter());
    } finally {
      tab.dispose();
    }
    check(!data.getDiff().getViewManager().containsView(null, null), "unregistered on close");
    views.close();
    check(
        left.overview.getGraphComponent() == null && right.overview.getGraphComponent() == null,
        "overview cleanup");
    check(
        left.canvas.getGraph().getNodes().size() == 0
            && left.node(a) == null
            && left.edge(ab) == null,
        "closed view released graph items");
    singleA.setX(84);
    ab.addBend(6, 2);
    check(left.canvas.getGraph().getEdges().size() == 0, "closed view ignored later changes");
    try (var reopened = new SwingGraphViews(model, n -> ((RawFunction) n).getName())) {
      check(reopened.view(COMBINED_GRAPH).canvas.getGraph().getNodes().size() == 4, "reopen");
      var again = reopened.view(PRIMARY_GRAPH);
      check(
          sameCenter(expectedPosition.get(), again.node(b).getLayout().getCenter()),
          "layout position lost on reopen");
      check(expectedRoute.equals(route(again.edge(parallel))), "layout route lost on reopen");
    }
  }

  private static void checkFlowStartupFailure() throws Exception {
    for (var stage : List.of("configure", "add", "select")) {
      var match = match(1);
      match.loadBasicBlockMatches(List.of());
      var flow =
          RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, null, flow(SECONDARY));
      var data = new FlowGraphViewData(flowOwner(), flow);
      var manager = data.getDiff().getViewManager();
      var sibling = new FlowGraphViewData(data.getDiff(), flow);
      manager.addView(sibling);
      var pane =
          ViewTabPanelInitializer.onEdt(
              () -> {
                var tabs = new JTabbedPane();
                tabs.addTab("Workspace", new JPanel());
                return tabs;
              });
      var views = ViewTabPanelInitializer.onEdt(() -> SwingGraphViews.forFlows(data, match));
      var tab =
          ViewTabPanelInitializer.onEdt(
              () -> {
                views.bind(SwingSettingsTest.settings());
                var deck = tabFor(data, views);
                views.mount(deck, role -> new JTree(), role -> new JList<>());
                return deck;
              });
      var right = ViewTabPanelInitializer.onEdt(() -> views.view(SECONDARY_GRAPH));
      var failure = new IllegalStateException(stage);
      var cleanup = new IllegalArgumentException("remove");
      try {
        ViewTabPanelInitializer.open(
            tab,
            message -> {
              if (stage.equals("configure")) {
                throw failure;
              }
            },
            view -> {
              pane.addTab(view.getTitle(), view);
              if (stage.equals("add")) {
                throw failure;
              }
            },
            view -> {
              check(SwingUtilities.isEventDispatchThread(), "cleanup on EDT");
              check(
                  manager.getFlowGraphViewsData().equals(List.of(sibling)),
                  "unregister before tab notifications");
              pane.remove(view);
              if (stage.equals("select")) {
                throw cleanup;
              }
            },
            () -> {
              check(manager.getFlowGraphViewsData().size() == 2, "registered before selection");
              pane.setSelectedComponent(tab);
              throw failure;
            });
        throw new AssertionError("ignored worker failure: " + stage);
      } catch (GraphCreationException expected) {
        check(expected.getCause() == failure, "worker received original error: " + stage);
        if (stage.equals("select")) {
          check(
              expected.getSuppressed().length == 1
                  && expected.getSuppressed()[0].getCause() == cleanup,
              "cleanup error preserved");
        } else {
          check(expected.getSuppressed().length == 0, "unexpected cleanup failure: " + stage);
        }
      }
      SwingUtilities.invokeAndWait(
          () -> {
            check(
                pane.getTabCount() == 1 && pane.getSelectedIndex() == 0,
                "workspace survived: " + stage);
            check(
                manager.getFlowGraphViewsData().equals(List.of(sibling)),
                "removed only failed view: " + stage);
            check(
                tab.getView() == null
                    && right.overview.getGraphComponent() == null
                    && right.canvas.getInputMode() == null,
                "released graph on failed startup: " + stage);
          });
    }
  }

  private static void checkDelayedFit(boolean closeEarly) throws Exception {
    var match = match(1);
    match.loadBasicBlockMatches(List.of());
    var flow = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, null, flow(SECONDARY));
    var data = new FlowGraphViewData(flowOwner(), flow);
    var tabs =
        ViewTabPanelInitializer.onEdt(
            () -> {
              var pane = new JTabbedPane();
              pane.addTab("Workspace", new JPanel());
              return pane;
            });
    var views = ViewTabPanelInitializer.onEdt(() -> SwingGraphViews.forFlows(data, match));
    var deck =
        ViewTabPanelInitializer.onEdt(
            () -> {
              var settings = SwingSettingsTest.settings();
              settings.setGraphSyncMode(EGraphSynchronization.ASYNC);
              views.bind(settings);
              var tab = tabFor(data, views);
              views.mount(tab, role -> new JTree(), role -> new JList<>());
              return tab;
            });
    var right = ViewTabPanelInitializer.onEdt(() -> views.view(SECONDARY_GRAPH));
    int listeners =
        ViewTabPanelInitializer.onEdt(() -> right.canvas.getComponentListeners().length);
    Thread.currentThread().interrupt();
    try {
      ViewTabPanelInitializer.open(
          deck,
          message -> check(SwingUtilities.isEventDispatchThread(), "loader progress on EDT"),
          tab -> {
            check(SwingUtilities.isEventDispatchThread(), "add tab on EDT");
            tabs.addTab(tab.getTitle(), tab);
          },
          tabs::remove,
          () -> {
            check(SwingUtilities.isEventDispatchThread(), "select tab on EDT");
            tabs.setSelectedComponent(deck);
          });
    } finally {
      check(Thread.interrupted(), "worker interrupt preserved");
    }
    SwingUtilities.invokeAndWait(
        () -> {
          check(tabs.getSelectedComponent() == deck && tabs.getTabCount() == 2, "selected once");
          check(
              right.canvas.getComponentListeners().length == listeners + 1,
              "waiting for first size");
          if (closeEarly) {
            deck.dispose();
            check(
                right.canvas.getComponentListeners().length <= listeners,
                "close cancels pending fit");
          }
          tabs.setSize(900, 580);
          arrange(tabs);
        });
    SwingUtilities.invokeAndWait(
        () -> {
          if (!closeEarly) {
            check(
                right.canvas.getViewport().contains(right.graphBounds(), 0.001),
                "fit after queued layout");
            check(
                right.canvas.getComponentListeners().length == listeners, "one-shot fit detached");
            right.canvas.setZoom(1.25);
            right.canvas.setSize(350, 220);
          }
        });
    SwingUtilities.invokeAndWait(
        () -> {
          if (!closeEarly) {
            check(right.canvas.getZoom() == 1.25, "resize preserved user zoom");
            deck.dispose();
          }
        });
  }

  private static void checkEventDispatch() throws Exception {
    var left = flow(PRIMARY);
    var right = flow(SECONDARY);
    var function = match(1);
    function.loadBasicBlockMatches(List.of(pair(1), pair(2)));
    var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(function, left, right);
    var fixture = new AtomicReference<SwingGraphViews>();
    SwingUtilities.invokeAndWait(
        () -> {
          var views = new SwingGraphViews(model, n -> "node");
          fixture.set(views);
          views.setSynchronized(true);
          var primary = views.view(PRIMARY_GRAPH);
          for (var node : primary.canvas.getGraph().getNodes()) {
            primary.canvas.getSelection().add(node);
          }
          check(!right.getNodes().get(0).isSelected(), "no partial peer selection during batch");
        });
    SwingUtilities.invokeAndWait(
        () -> {
          var views = fixture.get();
          check(
              right.getNodes().stream().allMatch(RawBasicBlock::isSelected),
              "automatic peer selection");
          check(
              views.view(SUPER_GRAPH).canvas.getSelection().size() == 3,
              "automatic shared selection");
          var secondary = views.view(SECONDARY_GRAPH);
          secondary.canvas.getSelection().clear();
        });
    SwingUtilities.invokeAndWait(
        () -> {
          var views = fixture.get();
          check(
              left.getNodes().stream().noneMatch(RawBasicBlock::isSelected),
              "automatic peer clear");
          var a = views.view(PRIMARY_GRAPH);
          var b = views.view(SECONDARY_GRAPH);
          a.canvas.getSelection().add(a.node(left.getNodes().get(0)));
          b.canvas.getSelection().add(b.node(right.getNodes().get(1)));
        });
    SwingUtilities.invokeAndWait(
        () -> {
          check(
              left.getNodes().get(1).isSelected() && right.getNodes().get(1).isSelected(),
              "second view lost its selection within one event");
          right.getNodes().get(1).setSelected(false);
          right.getNodes().get(0).setSelected(true);
        });
    SwingUtilities.invokeAndWait(
        () -> {
          check(
              left.getNodes().get(0).isSelected() && !left.getNodes().get(1).isSelected(),
              "model-originated selection");
          fixture.get().view(SECONDARY_GRAPH).canvas.getSelection().clear();
        });
    SwingUtilities.invokeAndWait(
        () -> {
          var views = fixture.get();
          var primary = views.view(PRIMARY_GRAPH);
          var secondary = views.view(SECONDARY_GRAPH);
          primary.canvas.getSelection().add(primary.node(left.getNodes().get(0)));
          views.close();
          double before = secondary.canvas.getZoom();
          primary.canvas.setZoom(2);
          check(secondary.canvas.getZoom() == before, "closed camera detached");
        });
    SwingUtilities.invokeAndWait(
        () -> check(!right.getNodes().get(0).isSelected(), "queued selection cancelled on close"));
  }

  private final AtomicReference<Throwable> swingFailure = new AtomicReference<>();
  private Thread.UncaughtExceptionHandler previousHandler;

  @Before
  public void captureSwingFailures() {
    previousHandler = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler(
        (thread, error) -> swingFailure.compareAndSet(null, error));
  }

  @After
  public void checkQueuedEvents() throws Exception {
    try {
      SwingUtilities.invokeAndWait(() -> {});
      check(Window.getWindows().length == 0, "unexpected window after queued events");
      if (swingFailure.get() != null) {
        throw new AssertionError("Unexpected Swing failure", swingFailure.get());
      }
    } finally {
      Thread.setDefaultUncaughtExceptionHandler(previousHandler);
    }
  }

  private static void runOnEdt(ThrowingRunnable check) throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          try {
            check.run();
          } catch (Throwable error) {
            throw new AssertionError(error);
          }
        });
  }

  @Rule public final TemporaryFolder temporary = new TemporaryFolder();

  private Workspace commentWorkspace() throws Exception {
    var workspace = new Workspace();
    workspace.newWorkspace(temporary.newFile("notes.BinDiffWorkspace"));
    return workspace;
  }

  private static RawInstruction addInstruction(
      RawBasicBlock block, List<RawInstructionComment> notes) {
    var instruction =
        new RawInstruction(new CAddress(10), "row", 12, new byte[0], new long[0], notes);
    block.getInstructions().put(instruction.getAddress(), instruction);
    return instruction;
  }

  @Test
  public void widerCommentRespectsAutomaticAndManualLayout() throws Exception {
    runOnEdt(
        () -> {
          var match = match(1);
          match.loadBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, left, right);
          var data = new FlowGraphViewData(flowOwner(), model);
          for (boolean automatic : List.of(false, true)) {
            var block = right.getNodes().get(0);
            block.setComment("");
            try (var views = SwingGraphViews.forFlows(data, match)) {
              var settings = SwingSettingsTest.settings();
              settings.setGraphSyncMode(EGraphSynchronization.SYNC);
              settings.getLayoutSettings().setAutomaticLayouting(automatic);
              views.bind(settings);
              var pane = views.view(PRIMARY_GRAPH);
              var first = left.getNodes().get(0);
              var second = left.getNodes().get(1);
              var a = pane.node(first);
              var b = pane.node(second);
              first.setX(50);
              first.setY(80);
              second.setX(a.getLayout().toRectD().getMaxX() + 12);
              second.setY(80);
              var before = b.getLayout().toRectD();
              block.setComment("A long note that must make room in the other pane too");
              var pair =
                  model.getNodes().stream()
                      .filter(n -> n.getRawNode(SECONDARY) == block)
                      .findFirst()
                      .orElseThrow();
              views.refreshComments(pair, match);
              var one = a.getLayout().toRectD();
              var two = b.getLayout().toRectD();
              check(one.getWidth() > before.getX() - 50, "wider paired label");
              if (automatic) {
                check(
                    one.getMaxX() <= two.getX()
                        || two.getMaxX() <= one.getX()
                        || one.getMaxY() <= two.getY()
                        || two.getMaxY() <= one.getY(),
                    "a comment on the right must not cover a neighboring block on the left");
                check(
                    one.equals(views.view(SECONDARY_GRAPH).node(block).getLayout().toRectD()),
                    "edited pair stays aligned");
              } else {
                check(
                    before.equals(two) && one.getX() == 50 && one.getY() == 80,
                    "respect manual positioning");
              }
            }
          }
        });
  }

  @Test
  public void commentsWithMixedLineEndingsPaintAndSearchByDisplayRow() throws Exception {
    runOnEdt(
        () -> {
          var match = match(1).withBasicBlockMatches(List.of(pair(1), pair(2)));
          var left = flow(PRIMARY);
          var right = flow(SECONDARY);
          var block = right.getBasicBlock(new CAddress(1));
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, left, right);
          var data = new FlowGraphViewData(flowOwner(), model);
          for (var note : List.of("alpha\rbeta", "alpha\r\r\nbeta", "alpha\r\nbeta")) {
            block.setComment(note);
            try (var views = SwingGraphViews.forFlows(data, match)) {
              var settings = SwingSettingsTest.settings();
              settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
              views.bind(settings);
              var pane = views.view(SECONDARY_GRAPH);
              var label = pane.node(block).getLabels().getItem(0);
              render(pane, false);
              check(!label.getText().contains("\r"), "display row delimiters");
              check(views.findText("beta", false, false), "literal on second line");
              var combined = views.view(COMBINED_GRAPH);
              render(combined, false);
              views.setSearchOption(GraphViewCommands.SearchOption.REGEX, true);
              check(views.findText(".*", false, false), "regex across display lines");
              combined.canvas.setSize(800, 500);
              arrange(combined.canvas);
              combined.canvas.setZoom(1.5);
              render(combined, true);
              check(note.equals(block.getComment()), "display does not rewrite stored comments");
            }
          }
        });
  }

  @Test
  public void orthogonalLayoutAcceptsLegacyZeroDistance() throws Exception {
    runOnEdt(
        () -> {
          var settings = SwingSettingsTest.settings().getLayoutSettings();
          settings.setDefaultGraphLayout(EGraphLayout.ORTHOGONAL);
          settings.setMinimumOrthogonalNodeDistance(0);
          SwingGraphLayout.create(settings, true);
        });
  }

  @Test
  public void selectionDarkensOnlyInstructionTintsAndRetainsSearchHits() throws Exception {
    runOnEdt(
        () -> {
          var raw = function(1, PRIMARY);
          var pair = new RawCombinedFunction(raw, null);
          var line = new ZyLineContent("mark   rest", Fonts.NORMAL_FONT, null);
          line.setBackgroundColor(0, line.getText().length(), Colors.PRIMARY_BASE);
          var code = new SearchLabelStyle.CodeLabel();
          code.add(line);
          try (var pane =
              SwingGraphView.side(PRIMARY, List.of(raw), List.of(), node -> code.text())) {
            var item = pane.node(raw);
            pane.setCodeLabel(item, 0, code);
            var before = render(pane, false);
            int width = before.getWidth();
            int height = before.getHeight();
            int[] original = before.getRGB(0, 0, width, height, null, 0, width);
            check(
                Arrays.stream(original).anyMatch(c -> c == Colors.PRIMARY_BASE.getRGB()),
                "original instruction");
            raw.setSelected(true);
            var hits = new ArrayList<SearchResult>();
            SearchResult.collect(
                hits,
                pair,
                PRIMARY,
                code.text(),
                java.util.regex.Pattern.compile("mark").matcher(""));
            pane.highlightText(raw, 0, new SearchLabelStyle(hits));
            var selected = render(pane, false);
            int[] marked = selected.getRGB(0, 0, width, height, null, 0, width);
            int darker = Colors.PRIMARY_BASE.darker().getRGB();
            check(
                Arrays.stream(marked).filter(c -> c == darker).count() > 30,
                "selected instruction tint");
            check(
                Arrays.stream(marked)
                        .filter(c -> c == Colors.SEARCH_HIGHLIGHT_COLOR.getRGB())
                        .count()
                    > 30,
                "search above tint");
            raw.setSelected(false);
            pane.clearSearch();
            var restored = render(pane, false);
            check(
                Arrays.equals(original, restored.getRGB(0, 0, width, height, null, 0, width)),
                "restored tint");
          }
        });
  }

  @Test
  public void flowLabelsRetainInstructionColorsAcrossSearchAndEdits() throws Exception {
    runOnEdt(
        () -> {
          var side = flow(SECONDARY);
          var block = side.getBasicBlock(new CAddress(1));
          var instruction = addInstruction(block, new ArrayList<>());
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, side);
          var data = new FlowGraphViewData(flowOwner(), model);
          try (var views = SwingGraphViews.forFlows(data, null)) {
            var settings = SwingSettingsTest.settings();
            settings.setDiffViewMode(EDiffViewMode.COMBINED_VIEW);
            views.bind(settings);
            var pair =
                model.getNodes().stream()
                    .filter(n -> n.getRawNode(SECONDARY) == block)
                    .findFirst()
                    .orElseThrow();
            var color = EInstructionHighlighting.TYPE_MNEMONIC.getColor();
            for (var role : List.of(SECONDARY_GRAPH, COMBINED_GRAPH)) {
              var pane = views.view(role);
              check(!colorBounds(render(pane, false), color).isEmpty(), "mnemonic in " + role);
            }
            check(views.findText("row", false, false), "search for instruction");
            var combined = views.view(COMBINED_GRAPH);
            var marked = temporary.getRoot().toPath().resolve("marked.svg");
            combined.export(marked.toString(), ImageFormat.SVG, false);
            var rectangles = readSvg(marked).getElementsByTagName("rect");
            var tint = Colors.SEARCH_HIGHLIGHT_COLOR;
            String fill =
                String.format("rgb(%d,%d,%d)", tint.getRed(), tint.getGreen(), tint.getBlue());
            boolean hasFill = false;
            for (int i = 0; i < rectangles.getLength(); i++) {
              var rect = (org.w3c.dom.Element) rectangles.item(i);
              hasFill |=
                  fill.equals(rect.getAttribute("fill"))
                      && "none".equals(rect.getAttribute("stroke"));
            }
            check(hasFill, "inline search fill distinct from node border");
            check(
                !colorBounds(render(combined, false), Colors.SEARCH_HIGHLIGHT_COLOR).isEmpty(),
                "search highlight over instruction");
            views.clearSearch();
            instruction.setComment("updated", ECommentPlacement.ABOVE_LINE);
            views.refreshComments(pair, null);
            check(!colorBounds(render(combined, false), color).isEmpty(), "mnemonic after edit");
            var out = temporary.getRoot().toPath().resolve("styled.svg");
            combined.export(out.toString(), ImageFormat.SVG, false);
            var text = readSvg(out).getTextContent();
            check(
                text.contains("row") && text.contains("updated"), "styled SVG contains real text");
          }
        });
  }

  @Test
  public void collapsedPaneRetainsWholeGraphForPrinting() throws Exception {
    runOnEdt(
        () -> {
          var side = flow(SECONDARY);
          var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, side);
          try (var views = new SwingGraphViews(model, node -> "Block")) {
            var pane = views.view(SECONDARY_GRAPH);
            pane.canvas.setSize(0, 400);
            arrange(pane.canvas);
            check(!pane.hasViewport(), "collapsed viewport unavailable");
            assertThrows(IOException.class, () -> pane.image(true));
            check(render(pane, false).getWidth() > 0, "whole graph still renders");
          }
        });
  }

  @Test
  public void saveAndDeleteInstructionComments() throws Exception {
    var workspace = commentWorkspace();
    var side = flow(SECONDARY);
    var block = side.getBasicBlock(new CAddress(1));
    var instruction = addInstruction(block, new ArrayList<>());
    var data =
        new FlowGraphViewData(
            flowOwner(), RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, side));
    instruction.setComment("before", ECommentPlacement.ABOVE_LINE);
    instruction.setComment("after", ECommentPlacement.BEHIND_LINE);
    CommentsWriter.writeComments(workspace, "A", "B", data);
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      var notes = db.readInstructionComments("B", side.getAddress());
      check(notes.size() == 2, "both newly added comment placements must reach the workspace");
    }
    instruction.setComment("", ECommentPlacement.ABOVE_LINE);
    CommentsWriter.writeComments(workspace, "A", "B", data);
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      var notes = db.readInstructionComments("B", side.getAddress());
      check(
          notes.size() == 1
              && "after"
                  .equals(
                      notes.get(
                          Pair.make(instruction.getAddress(), ECommentPlacement.BEHIND_LINE))),
          "delete only one placement");
    }
  }

  private static JTextArea noteAt(GraphCommentEditor editor, int index) {
    ((JComboBox<?>) editor.getComponent(0)).setSelectedIndex(index);
    return (JTextArea) ((JScrollPane) editor.getComponent(1)).getViewport().getView();
  }

  @Test
  public void commentsInOneSidedFlowTab() throws Exception {
    var workspace = commentWorkspace();
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    var diff = flowOwner();
    var side = flow(SECONDARY);
    var block = side.getBasicBlock(new CAddress(1));
    addInstruction(block, List.of());
    var data =
        new FlowGraphViewData(
            diff, RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, side));
    manager.openFlowGraph(data, null, message -> {});
    runOnEdt(
        () -> {
          var tab = (SwingGraphTab) manager.getTabPanel(null, side.getAddress(), diff);
          var views = tab.getController();
          var pane = views.view(SECONDARY_GRAPH);
          var item = pane.node(block);
          pane.canvas.getSelection().add(item);
          var defaultColor = block.getColor();
          block.setColor(Color.ORANGE);
          menuItem(menu(tab, "Selection"), "Reset Default Node Colors").doClick(0);
          check(
              defaultColor.equals(block.getColor()) && !tab.hasChanged(),
              "reset one-sided flow without a function match");
          var before = item.getLayout().toRectD();
          var split = (JSplitPane) tab.getNormalViewPanel().getComponent(0);
          var panel = (GraphPanelLayout) split.getRightComponent();
          var overview = (JSplitPane) panel.getMainSplitter().getRightComponent();
          var sidebar = (JSplitPane) overview.getBottomComponent();
          var tree = (JScrollPane) ((JPanel) sidebar.getTopComponent()).getComponent(0);
          var rows = (JList<?>) tree.getViewport().getView();
          filterNodes(tree, "00000002");
          check(
              rows.getModel().getSize() == 1 && rows.getModel().getElementAt(0).equals("00000002"),
              "sidebar keeps the block address when its label only contains the function address");
          filterNodes(tree, "new note");
          check(rows.getModel().getSize() == 0, "no comment match before editing");
          check(!views.findText("new note", false, false), "search cache initially empty");
          tab.editComments(
              PRIMARY,
              editor -> {
                noteAt(editor, 0).setText("discard");
                return false;
              });
          check(!tab.hasChanged() && block.getComment().isEmpty(), "cancel leaves raw block clean");
          tab.editComments(
              PRIMARY,
              editor -> {
                noteAt(editor, 0).setText("new note new note\nmore");
                noteAt(editor, 1).setText("before");
                noteAt(editor, 2).setText("after");
                check(
                    noteAt(editor, 0).getText().equals("new note new note\nmore"),
                    "location changes keep drafts");
                return true;
              });
          var label = item.getLabels().getItem(0);
          check(
              tab.hasChanged()
                  && label.getText().contains("new note")
                  && label.getText().contains("before")
                  && label.getText().contains("after"),
              "show every applied draft");
          check(
              item.getLayout().getHeight() > before.getHeight()
                  && item.getLayout().toRectD().contains(label.getLayout().getBounds(), 0.001),
              "multiline edit fits");
          check(
              rows.getModel().getSize() == 1 && "00000001".equals(rows.getSelectedValue()),
              "comment edit refreshes the sidebar without changing selection");
          var plain = label.getStyle();
          check(
              label.getText().contains("new note new note\n// more")
                  && !label.getText().contains("\r"),
              "one display row per comment token");
          check(views.findText("new note", false, false), "refresh cached search after editing");
          var hits = views.searchResultsTable();
          check(hits.getRowCount() == 2, "separate rows per occurrence");
          var first = (SearchResult) hits.getValueAt(0, 3);
          var next = (SearchResult) hits.getValueAt(1, 3);
          check(
              first.getLine() == next.getLine() && next.getPosition() == first.getPosition() + 9,
              "positions are relative to the edited line");
          var cell = (JTextField) hits.prepareRenderer(hits.getCellRenderer(1, 3), 1, 3);
          check(
              "new note".equals(cell.getSelectedText())
                  && cell.getSelectionStart() == next.getPosition(),
              "renderer highlights the second occurrence");
          check(label.getStyle() != plain, "active highlights in the edited graph");
          tab.editComments(
              SECONDARY,
              editor -> {
                noteAt(editor, 0).setText("first line\nnew note new note\nmore");
                return true;
              });
          check(
              label.getStyle() == plain && views.findText("new note", false, false),
              "editing a highlighted label invalidates and refreshes the search");
          var shifted = (SearchResult) views.searchResultsTable().getValueAt(0, 3);
          check(shifted.getLine() == first.getLine() + 1, "new comment row shifts the match");
          tab.editComments(
              SECONDARY,
              editor -> {
                noteAt(editor, 0).setText("new note new note\nmore");
                return true;
              });
          check(label.getStyle() == plain, "no decoration persisted after editing");
          var menu = tab.getMenuBar().getMenu(0);
          var save = menu.getItem(menu.getItemCount() - 3);
          check(
              save.getText().equals("Save Comments") && save.isEnabled(),
              "save enabled after editing");
          save.doClick(0);
          check(
              !save.isEnabled() && !tab.hasChanged() && tab.requestClose(), "saved tab can close");
        });
    var again = flow(SECONDARY);
    var loaded = again.getBasicBlock(block.getAddress());
    var row = addInstruction(loaded, List.of());
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      DiffLoader.loadComments(db, "source-B", again);
      check(
          db.readBasicblockComments("source-A", again.getAddress()).isEmpty(),
          "no record on absent side");
    }
    check(
        "new note new note\nmore".equals(loaded.getComment())
            && !loaded.hasChangedComments()
            && "before".equals(row.getComment(ECommentPlacement.ABOVE_LINE))
            && "after".equals(row.getComment(ECommentPlacement.BEHIND_LINE)),
        "saved notes reload in a fresh model without pending changes");
    var reopened =
        new FlowGraphViewData(
            diff, RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, again));
    manager.openFlowGraph(reopened, null, message -> {});
    runOnEdt(
        () -> {
          var tab = (SwingGraphTab) manager.getTabPanel(null, again.getAddress(), diff);
          var pane = tab.getController().view(SECONDARY_GRAPH);
          var item = pane.node(loaded);
          check(
              item.getLabels().getItem(0).getText().contains("new note"),
              "reopened tab renders persisted text");
          pane.canvas.getSelection().add(item);
          tab.editComments(
              SECONDARY,
              editor -> {
                noteAt(editor, 0).setText("");
                noteAt(editor, 1).setText("");
                return true;
              });
          check(tab.hasChanged() && tab.closeView(true), "save on close");
        });
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      check(
          db.readBasicblockComments("source-B", again.getAddress()).isEmpty()
              && db.readInstructionComments("source-B", again.getAddress()).size() == 1,
          "save on close persisted deletions");
    }
  }

  private Diff functionSource() throws Exception {
    var db = temporary.newFile("Input.BinDiff");
    try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
        var sql = connection.createStatement()) {
      sql.execute("CREATE TABLE metadata (version,description,created,similarity,confidence)");
      sql.execute("INSERT INTO metadata VALUES ('7','test','2026-01-01 00:00:00',1,1)");
      sql.execute(
          "CREATE TABLE function (address1,address2,similarity,id,confidence,flags,algorithm,"
              + "basicblocks,edges,instructions)");
      sql.execute("INSERT INTO function VALUES (1,1,1,1,1,0,1,2,1,2)");
      sql.execute(
          "CREATE TABLE file (id INTEGER PRIMARY KEY,filename,exefilename,hash,functions,"
              + "libfunctions,calls,basicblocks,libbasicblocks,edges,libedges,instructions,libinstructions)");
      sql.execute(
          "INSERT INTO file VALUES (1,'a','A','source-A',1,0,0,2,0,1,0,0,0),"
              + "(2,'b','B','source-B',1,0,0,2,0,1,0,0,0)");
    }
    var left = Files.writeString(temporary.newFile("a.BinExport").toPath(), "left");
    var right = Files.writeString(temporary.newFile("b.BinExport").toPath(), "right");
    var owner = flowOwner();
    Diff source;
    try (var database = new MatchesDatabase(db)) {
      source =
          new Diff(
              database.loadFunctionDiffMetadata(true), db, left.toFile(), right.toFile(), true);
    }
    for (ESide side : ESide.values()) {
      source.setCallGraph(owner.getCallGraph(side), side);
    }
    var match = source.getFunction(new CAddress(1), PRIMARY).getMatch();
    match.loadBasicBlockMatches(List.of(pair(1), pair(2)));
    source.setMatches(new MatchData(List.of(match), source.getMetadata()));
    source.setLoaded(true);
    return source;
  }

  private static FlowGraphViewData functionData(Diff source) throws Exception {
    var match = source.getMatches().getFunctionMatches()[0];
    var model =
        RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
            match, flow(PRIMARY), flow(SECONDARY));
    return new FlowGraphViewData(source, model, "Input", EViewType.SINGLE_FUNCTION_DIFF_VIEW);
  }

  private static void writeTestGraph(File export, long first, String label) throws IOException {
    var graph = BinExport2.newBuilder();
    graph.getCallGraphBuilder().addVertexBuilder().setAddress(first).setDemangledName(label);
    graph.addMnemonicBuilder().setName(label);
    for (int i = 0; i < 2; ++i) {
      graph.addInstructionBuilder().setAddress(first + i).setMnemonicIndex(0);
      graph.addBasicBlockBuilder().addInstructionIndexBuilder().setBeginIndex(i);
    }
    graph
        .addFlowGraphBuilder()
        .setEntryBasicBlockIndex(0)
        .addBasicBlockIndex(0)
        .addBasicBlockIndex(1)
        .addEdgeBuilder()
        .setSourceBasicBlockIndex(0)
        .setTargetBasicBlockIndex(1)
        .setType(BinExport2.FlowGraph.Edge.Type.UNCONDITIONAL);
    Files.write(export.toPath(), graph.build().toByteArray());
  }

  private void writePairedMatches(Diff source, int secondary) throws Exception {
    var db = source.getMatchesDatabase();
    try (var connection = DriverManager.getConnection("jdbc:sqlite:" + db);
        var sql = connection.createStatement()) {
      sql.execute("UPDATE function SET address2=" + secondary);
      sql.execute("UPDATE file SET instructions=2");
      sql.execute("CREATE TABLE basicblockalgorithm (id SMALLINT PRIMARY KEY,name TEXT)");
      sql.execute(
          "INSERT INTO basicblockalgorithm VALUES (1, 'existing'), (2, 'basicblock: manual'), (4,"
              + " 'other')");
      sql.execute(
          "CREATE TABLE basicblock (id INT PRIMARY KEY,functionid INT,address1 BIGINT,address2"
              + " BIGINT,algorithm SMALLINT,evaluate BOOLEAN)");
      sql.execute(
          "INSERT INTO basicblock VALUES (1,1,1,"
              + secondary
              + ",1,0),(2,1,2,"
              + (secondary + 1)
              + ",1,0)");
      sql.execute("CREATE TABLE instruction (basicblockid,address1,address2)");
      sql.execute("INSERT INTO instruction SELECT id,address1,address2 FROM basicblock");
    }
    if (secondary == 1) {
      try (var database = new MatchesDatabase(db)) {
        var stored = database.loadFunctionMatches(source).getFunctionMatches()[0];
        database.loadBasicBlockMatches(stored);
        source.getMatches().getFunctionMatches()[0].replaceBasicBlockMatches(stored);
      }
    }
  }

  private void writePairedGraphs(Diff source, int secondary) throws Exception {
    writePairedMatches(source, secondary);
    writeTestGraph(source.getExportFile(PRIMARY), 1, "alpha");
    writeTestGraph(source.getExportFile(SECONDARY), secondary, "beta");
  }

  private Diff savedFunction(Workspace workspace) throws Exception {
    var source = functionSource();
    writePairedGraphs(source, 11);
    try (var matches = new MatchesDatabase(source.getMatchesDatabase())) {
      matches.changeFileTable(source);
    }
    workspace.addDiff(source);
    var file = workspace.getWorkspaceFile();
    workspace.closeWorkspace();
    var loader = new WorkspaceLoader(file, workspace);
    loader.loadMetaData();
    check(loader.getErrorMessage().isEmpty(), loader.getErrorMessage());
    var saved = workspace.getDiffList(true).get(0);
    check(!saved.isLoaded() && saved.getCallGraph(PRIMARY) == null, "metadata only");
    return saved;
  }

  private static FunctionDiffViewLoader loadFunctionTab(
      Workspace workspace, TabPanelManager manager, Diff diff) throws Exception {
    return loadFunctionTab(workspace, manager, new DiffRequestMessage(diff));
  }

  private static FunctionDiffViewLoader loadFunctionTab(
      Workspace workspace, TabPanelManager manager, DiffRequestMessage request) throws Exception {
    var loader = new FunctionDiffViewLoader(request, manager, workspace.getWorkspaceFile());
    loader.start();
    loader.join(15000);
    check(!loader.isAlive(), "function tab load did not complete");
    return loader;
  }

  @Test
  public void newFunctionRequestKeepsExplicitAddresses() throws Exception {
    var workspace = commentWorkspace();
    var diff = savedFunction(workspace);
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    var request = new DiffRequestMessage();
    request.setMatchesDBPath(diff.getMatchesDatabase().getPath());
    request.setFunctionAddress(1, PRIMARY);
    request.setFunctionAddress(11, SECONDARY);
    for (var side : ESide.values()) {
      request.setBinExportPath(diff.getExportFile(side).getPath(), side);
    }
    var loader = loadFunctionTab(workspace, manager, request);
    if (loader.getException() != null) {
      throw new AssertionError("new function request", loader.getException());
    }
    runOnEdt(
        () -> {
          var tab = manager.getViewTabPanels().get(0);
          try {
            var data = (FlowGraphViewData) tab.getView();
            check(
                tab.getDiff() != diff
                    && !diff.isLoaded()
                    && data.getFunctionName(PRIMARY).equals("alpha")
                    && data.getFunctionName(SECONDARY).equals("beta"),
                "explicit request resolves its own functions instead of workspace names");
          } finally {
            tab.closeView(false);
          }
        });
  }

  @Test
  public void rejectMissingOrReplacedSavedFunction() throws Exception {
    var workspace = commentWorkspace();
    var diff = savedFunction(workspace);
    new DiffLoader(new LinkedHashSet<>(List.of(diff))).execute();
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    var file = diff.getMatchesDatabase();
    try (var connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        var sql = connection.createStatement()) {
      sql.execute("UPDATE function SET address2=42");
    }
    check(
        loadFunctionTab(workspace, manager, diff).getException() instanceof IOException,
        "reject changed address before attaching a tab");
    Files.delete(file.toPath());
    check(
        loadFunctionTab(workspace, manager, diff).getException() instanceof IOException
            && !file.exists(),
        "opening a missing database must not create it");
    runOnEdt(
        () ->
            check(
                manager.getViewTabPanels().isEmpty()
                    && diff.getViewManager().getFlowGraphViewsData().isEmpty(),
                "failed loads must not register tabs or views"));
  }

  private Diff editableFunction() throws Exception {
    var diff = functionSource();
    writePairedGraphs(diff, 11);
    try (var connection = DriverManager.getConnection("jdbc:sqlite:" + diff.getMatchesDatabase());
        var sql = connection.createStatement()) {
      sql.execute("INSERT INTO function VALUES (3,13,1,2,1,0,1,1,0,1)");
      sql.execute("INSERT INTO basicblock VALUES (2147483647,2,3,13,1,0)");
      sql.execute("INSERT INTO instruction VALUES (2147483647,3,13)");
    }
    return diff;
  }

  private static FunctionMatchData revisedPair() {
    var pair = new FunctionMatchData(1, 1, 11, 1, 1, 0, 1, 1, 0, 1);
    pair.loadBasicBlockMatches(
        List.of(
            new BasicBlockMatchData(
                2,
                11,
                MatchesDatabase.UNSAVED_BASIC_BLOCK_MATCH_ALGORITHM_ID,
                new Matches<>(List.of(new InstructionMatchData(2, 11))))));
    return pair;
  }

  private static void checkStoredMatches(Diff diff, boolean changed)
      throws SQLException, IOException {
    try (var database = new MatchesDatabase(diff.getMatchesDatabase())) {
      var matches = database.loadFunctionMatches(diff);
      var function = matches.getFunctionMatch(new CAddress(1), PRIMARY);
      var peer = matches.getFunctionMatch(new CAddress(13), SECONDARY);
      database.loadBasicBlockMatches(function);
      database.loadBasicBlockMatches(peer);
      var retained = peer.getBasicBlockMatch(new CAddress(3), PRIMARY);
      check(
          peer.getSizeOfMatchedBasicBlocks() == 1
              && retained.getAlgorithmId() == 1
              && retained.getSecondaryInstructionAddr(new CAddress(3)).toLong() == 13,
          "unrelated pair intact");
      int count = changed ? 1 : 2;
      check(
          function.getSizeOfMatchedBasicBlocks() == count
              && function.getSizeOfMatchedJumps() == count - 1
              && function.getSizeOfMatchedInstructions() == count
              && function.getBasicBlockMatches().size() == count,
          "stored counts match rows");
      var block = function.getBasicBlockMatch(new CAddress(11), SECONDARY);
      check(
          block.getAlgorithmId() == (changed ? 2 : 1)
              && block.getAddress(PRIMARY) == (changed ? 2 : 1)
              && block.getPrimaryInstructionAddr(new CAddress(11)).toLong()
                  == block.getAddress(PRIMARY),
          "reload stored block and instruction");
    }
  }

  @Test
  public void failedFunctionSaveRollsBackAndCanRetry() throws Exception {
    var source = editableFunction();
    var snapshot = revisedPair();
    try (var connection =
            DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = connection.createStatement();
        var database = new MatchesDatabase(source.getMatchesDatabase())) {
      sql.execute(
          "CREATE TRIGGER reject_counts BEFORE UPDATE ON function BEGIN "
              + "SELECT RAISE(ABORT,'test failure updating counts'); END");
      var error =
          assertThrows(SQLException.class, () -> database.updateFunctionMatch(1, 11, snapshot));
      check(
          error.getMessage().contains("test failure updating counts"),
          "preserve the actual persistence error");
      checkStoredMatches(source, false);
      sql.execute("DROP TRIGGER reject_counts");
      database.updateFunctionMatch(1, 11, snapshot);
      checkStoredMatches(source, true);
      clearPairs(database);
      try (var rows =
          sql.executeQuery(
              "SELECT basicblock.functionid, instruction.address2 FROM instruction "
                  + "LEFT JOIN basicblock ON instruction.basicblockid=basicblock.id")) {
        check(
            rows.next() && rows.getInt(1) == 2 && rows.getLong(2) == 13 && !rows.next(),
            "removing all matches of the target keeps only the other function's instruction");
      }
    }
  }

  @Test
  public void repeatedFunctionSavePreservesReviewState() throws Exception {
    var source = editableFunction();
    try (var connection =
            DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = connection.createStatement();
        var database = new MatchesDatabase(source.getMatchesDatabase())) {
      database.updateFunctionMatch(1, 11, revisedPair());
      var reloaded =
          database.loadFunctionMatches(source).getFunctionMatch(new CAddress(1), PRIMARY);
      database.loadBasicBlockMatches(reloaded);
      database.updateFunctionMatch(1, 11, reloaded);
      try (var result =
          sql.executeQuery("SELECT evaluate, algorithm, id FROM basicblock WHERE functionid=1")) {
        check(
            result.next()
                && result.getBoolean(1)
                && result.getInt(2) == 2
                && result.getLong(3) > Integer.MAX_VALUE
                && !result.next(),
            "second save preserves review flag and named manual algorithm");
      }
      sql.executeUpdate("UPDATE basicblock SET evaluate=0 WHERE functionid=1");
      database.updateFunctionMatch(1, 11, reloaded);
      try (var result = sql.executeQuery("SELECT evaluate FROM basicblock WHERE functionid=1")) {
        check(result.next() && !result.getBoolean(1), "keep cleared review flag");
      }
      sql.executeUpdate("UPDATE basicblockalgorithm SET name='other' WHERE id=2");
      assertThrows(SQLException.class, () -> database.updateFunctionMatch(1, 11, revisedPair()));
      checkStoredMatches(source, true);
    }
  }

  @Test
  public void rejectStaleOrUnloadedFunctionSave() throws Exception {
    var source = editableFunction();
    try (var database = new MatchesDatabase(source.getMatchesDatabase())) {
      assertThrows(SQLException.class, () -> database.updateFunctionMatch(3, 13, revisedPair()));
      var absent = match(9);
      absent.loadBasicBlockMatches(List.of());
      assertThrows(SQLException.class, () -> database.updateFunctionMatch(9, 9, absent));
      var unloaded = new FunctionMatchData(1, 1, 11, 1, 1, 0, 1, 2, 1, 2);
      assertThrows(SQLException.class, () -> database.updateFunctionMatch(1, 11, unloaded));
      var incomplete = revisedPair();
      incomplete.setSizeOfMatchedBasicblocks(2);
      assertThrows(SQLException.class, () -> database.updateFunctionMatch(1, 11, incomplete));
      incomplete.setSizeOfMatchedBasicblocks(1);
      incomplete.setSizeOfMatchedInstructions(2);
      assertThrows(SQLException.class, () -> database.updateFunctionMatch(1, 11, incomplete));
    }
    checkStoredMatches(source, false);
  }

  private static void clearPairs(MatchesDatabase database) throws SQLException {
    var empty = new FunctionMatchData(1, 1, 11, 1, 1, 0, 1, 0, 0, 0);
    empty.loadBasicBlockMatches(List.of());
    database.updateFunctionMatch(1, 11, empty);
  }

  @Test
  public void savedViewWithNoMatchedBlocks() throws Exception {
    var workspace = commentWorkspace();
    var diff = savedFunction(workspace);
    try (var database = new MatchesDatabase(diff.getMatchesDatabase())) {
      clearPairs(database);
    }
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, tab -> {}));
    var loader = loadFunctionTab(workspace, manager, diff);
    if (loader.getException() != null) {
      throw new AssertionError("reopen without matched blocks", loader.getException());
    }
    runOnEdt(
        () -> {
          var tab = (SwingGraphTab) manager.getTabPanel(new CAddress(1), new CAddress(11), diff);
          try {
            var graph = ((FlowGraphViewData) tab.getView()).getCombinedRawGraph();
            check(
                graph.getNodes().size() == 4
                    && graph.getEdges().size() == 2
                    && graph.getNodes().stream()
                        .noneMatch(node -> node.getMatchState() == EMatchState.MATCHED),
                "all four unmatched nodes and both side edges survive reopening");
            var pair = diff.getMatches().getFunctionMatch(new CAddress(1), PRIMARY);
            check(
                pair.isLoaded()
                    && pair.getBasicBlockMatches().isEmpty()
                    && pair.getBasicBlockMatch(new CAddress(0), PRIMARY) == null,
                "no synthetic zero-address pair on empty query");
          } finally {
            tab.closeView(false);
          }
        });
  }

  @Test
  public void retainZeroAddressAndInstructionGroups() throws Exception {
    var source = functionSource();
    writePairedGraphs(source, 1);
    try (var connection =
            DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = connection.createStatement()) {
      sql.executeUpdate("UPDATE basicblock SET address1=0, address2=0 WHERE id=1");
      sql.executeUpdate("DELETE FROM instruction WHERE basicblockid=2");
      sql.executeUpdate("INSERT INTO instruction VALUES (1,0,0)");
    }
    try (var db = new MatchesDatabase(source.getMatchesDatabase())) {
      var pair = match(1);
      db.loadBasicBlockMatches(pair);
      var zero = pair.getBasicBlockMatch(new CAddress(0), SECONDARY);
      var empty = pair.getBasicBlockMatch(new CAddress(2), PRIMARY);
      check(
          pair.getBasicBlockMatches().size() == 2
              && zero.getAlgorithmId() == 1
              && zero.getSizeOfMatchedInstructions() == 2
              && zero.getInstructionMatch(new CAddress(0), PRIMARY) != null
              && zero.getInstructionMatch(new CAddress(1), SECONDARY) != null
              && empty.getSizeOfMatchedInstructions() == 0,
          "keep zero and empty groups distinct");
      var other = match(9);
      other.loadBasicBlockMatches(List.of(pair(1)));
      db.loadBasicBlockMatches(other);
      check(
          other.isLoaded() && other.getBasicBlockMatches().isEmpty(),
          "empty reload discards old matches");
    }
  }

  private static SwingGraphTab loadEditingTab(Workspace workspace, Diff diff) throws Exception {
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    var job = loadFunctionTab(workspace, manager, diff);
    if (job.getException() != null) {
      throw new AssertionError("loading editable function", job.getException());
    }
    return ViewTabPanelInitializer.onEdt(() -> (SwingGraphTab) manager.getViewTabPanels().get(0));
  }

  private static void selectBlock(SwingGraphTab tab, ESide side, long address) {
    var raw =
        ((FlowGraphViewData) tab.getView()).getRawGraph(side).getBasicBlock(new CAddress(address));
    var pane = tab.getController().view(side == PRIMARY ? PRIMARY_GRAPH : SECONDARY_GRAPH);
    pane.canvas.getSelection().add(pane.node(raw));
  }

  private static void editPair(SwingGraphTab tab, boolean add) {
    var menu = tab.getMenuBar().getMenu(0);
    var item = menuItem(menu, add ? "Add Basic Block Match" : "Delete Basic Block Matches");
    check(item.isEnabled(), "action available for current selection");
    item.doClick(0);
  }

  private static void checkFlowShape(SwingGraphTab tab, int blocks, int jumps) {
    var flow = (FlowGraphViewData) tab.getView();
    check(
        flow.getCombinedRawGraph().getNodes().size() == blocks
            && flow.getCombinedRawGraph().getEdges().size() == jumps,
        "edited model counts");
    for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH, SUPER_GRAPH)) {
      boolean single = role == PRIMARY_GRAPH || role == SECONDARY_GRAPH;
      var pane = tab.getController().view(role);
      check(
          pane.canvas.getGraph().getNodes().size() == (single ? 2 : blocks)
              && pane.canvas.getGraph().getEdges().size() == (single ? 1 : jumps),
          "redraw " + role);
      if (role != SUPER_GRAPH) {
        check(SwingUtilities.isDescendingFrom(pane.canvas, tab), "active canvas " + role);
        var input = (SwingGraphInputMode) pane.canvas.getInputMode();
        check(
            input.getSortedModes().stream()
                    .filter(com.yworks.yfiles.view.input.MoveInputMode.class::isInstance)
                    .count()
                == 1,
            "one node drag handler after replacement: " + role);
      }
    }
  }

  @Test
  public void graphModesSurviveReplacingAnEditedGraph() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var tab = loadEditingTab(workspace, source);
    try {
      runOnEdt(
          () -> {
            var modes = menu(tab, "Mode");
            checkFlowShape(tab, 2, 1);
            menuItem(modes, "Proximity Browsing").doClick(0);
            menuItem(modes, "Proximity Freeze-Mode").doClick(0);
            var flow = (FlowGraphViewData) tab.getView();
            for (var pair : flow.getCombinedRawGraph().getNodes()) {
              if (pair.getAddress(PRIMARY).toLong() == 2) {
                pair.setVisible(false);
                pair.getRawNode(PRIMARY).setVisible(false);
                pair.getRawNode(SECONDARY).setVisible(false);
              }
            }
            selectBlock(tab, PRIMARY, 1);
          });
      runOnEdt(
          () -> {
            editPair(tab, false);
            var views = tab.getController();
            for (var role : EGraph.values()) {
              int count = role == COMBINED_GRAPH || role == SUPER_GRAPH ? 2 : 1;
              check(
                  views.view(role).canvas.getGraph().getNodes().size() == count,
                  "preserve filtered " + role);
            }
            var modes = menu(tab, "Mode");
            check(
                menuItem(modes, "Proximity Freeze-Mode").isSelected(), "frozen after replacement");
            menuItem(modes, "Proximity Browsing").doClick(0);
            checkFlowShape(tab, 3, 2);
            editPair(tab, true);
            checkFlowShape(tab, 2, 1);

            for (var role : List.of(PRIMARY_GRAPH, SECONDARY_GRAPH, COMBINED_GRAPH)) {
              var side = views.view(role);
              check(
                  side.canvas.getContentBounds().contains(side.graphBounds(), 0.001),
                  "overview covers replacement " + role);
            }
            var sync = menuItem(modes, "Synchronize Graphs");
            var flow = (FlowGraphViewData) tab.getView();
            var left = flow.getRawGraph(PRIMARY).getBasicBlock(new CAddress(1));
            var right = flow.getRawGraph(SECONDARY).getBasicBlock(new CAddress(11));
            var pane = views.view(PRIMARY_GRAPH);
            pane.canvas.setSize(800, 440);
            arrange(pane.canvas);
            for (boolean linked : List.of(false, true)) {
              if (sync.isSelected() != linked) {
                sync.doClick(0);
              }
              var center = pane.node(left).getLayout().getCenter();
              pane.canvas.zoomTo(1, center);
              var start = pane.canvas.worldToViewCoordinates(center);
              double x = left.getX();
              double peerX = right.getX();
              dragLeft(pane, (int) start.getX(), (int) start.getY(), 40, 0, 0);
              check(Math.abs(left.getX() - x - 40) < 0.01, "drag after match edit");
              check(
                  Math.abs(right.getX() - peerX - (linked ? 40 : 0)) < 0.01,
                  "drag uses current synchronization after match edit");
            }
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
  }

  @Test
  public void manualMatchAbortedLayoutKeepsTheLiveTab() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var disk = Files.readAllBytes(source.getMatchesDatabase().toPath());
    var tab = loadEditingTab(workspace, source);
    try {
      runOnEdt(
          () -> {
            var auto = menuItem(menu(tab, "Mode"), "Automatic Layout");
            if (!auto.isSelected()) {
              auto.doClick(0);
            }
            selectBlock(tab, PRIMARY, 1);
          });
      runOnEdt(
          () -> {
            var views = tab.getController();
            var pane = views.view(PRIMARY_GRAPH);
            var selected = views.selectedForMatching();
            var attempts = new AtomicInteger();
            tab.changeMatch(
                false,
                layout -> {
                  attempts.incrementAndGet();
                  layout.execute();
                  layout.cancel();
                  return true;
                });
            check(attempts.get() == 1, "cancelled after the replacement layout calculated");
            check(!tab.hasChanged() && tab.pendingMatches() == null, "no abandoned edit");
            check(views.view(PRIMARY_GRAPH) == pane, "same primary pane");
            check(views.selectedForMatching().equals(selected), "same selection");
            checkFlowShape(tab, 2, 1);

            editPair(tab, false);
            checkFlowShape(tab, 3, 2);
            var pending = tab.pendingMatches();
            var split = views.view(COMBINED_GRAPH);
            tab.changeMatch(
                true,
                layout -> {
                  attempts.incrementAndGet();
                  return false;
                });
            var failure = new IllegalStateException("layout failure");
            var thrown =
                assertThrows(
                    IllegalStateException.class,
                    () ->
                        tab.changeMatch(
                            true,
                            layout -> {
                              throw failure;
                            }));
            check(thrown == failure && attempts.get() == 2, "layout failure propagated");
            check(pending != null && tab.pendingMatches() == pending, "prior edit kept");
            check(views.view(COMBINED_GRAPH) == split, "same combined pane");
            checkFlowShape(tab, 3, 2);
            var auto = menuItem(menu(tab, "Mode"), "Automatic Layout");
            auto.doClick(0);
            tab.changeMatch(
                true,
                layout -> {
                  throw new AssertionError("disabled layout");
                });
            checkFlowShape(tab, 2, 1);
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    check(
        Arrays.equals(disk, Files.readAllBytes(source.getMatchesDatabase().toPath())),
        "aborted edits did not write the database");
  }

  @Test
  public void manualMatchRejectsResultAfterTabClosed() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var tab = loadEditingTab(workspace, source);
    try {
      runOnEdt(
          () -> {
            var auto = menuItem(menu(tab, "Mode"), "Automatic Layout");
            if (!auto.isSelected()) {
              auto.doClick(0);
            }
            selectBlock(tab, PRIMARY, 1);
          });
      runOnEdt(
          () -> {
            var flow = (FlowGraphViewData) tab.getView();
            var original = flow.getCombinedRawGraph();
            tab.changeMatch(
                false,
                layout -> {
                  layout.execute();
                  tab.closeView(false);
                  return true;
                });
            check(tab.getView() == null && tab.pendingMatches() == null, "closed before commit");
            check(flow.getCombinedRawGraph() == original, "late result ignored");
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    checkPairOnDisk(source, 2, 2, false);
  }

  @Test
  public void unlinkedMatchEditsRequireBothSidesAndIgnoreUnrelatedSelections() throws Exception {
    var workspace = commentWorkspace();
    var tab = loadEditingTab(workspace, savedFunction(workspace));
    try {
      runOnEdt(
          () -> {
            var modes = menu(tab, "Mode");
            menuItem(modes, "Normal View Mode").doClick(0);
            var sync = menuItem(modes, "Synchronize Graphs");
            if (sync.isSelected()) {
              sync.doClick(0);
            }
            selectBlock(tab, PRIMARY, 1);
          });
      runOnEdt(
          () -> {
            var remove = menuItem(menu(tab, "View"), "Delete Basic Block Matches");
            check(!remove.isEnabled(), "one selected side cannot delete a matched pair");
            tab.changeMatch(
                false,
                layout -> {
                  throw new AssertionError("unexpected layout");
                });
            check(!tab.hasChanged(), "rejected edit leaves the workspace clean");
            selectBlock(tab, SECONDARY, 11);
          });
      runOnEdt(
          () -> {
            editPair(tab, false);
            checkFlowShape(tab, 3, 2);
            selectBlock(tab, PRIMARY, 2);
            selectBlock(tab, SECONDARY, 12);
          });
      runOnEdt(
          () -> {
            check(
                menuItem(menu(tab, "View"), "Delete Basic Block Matches").isEnabled(),
                "the unrelated matched pair remains removable");
            editPair(tab, true);
            checkFlowShape(tab, 2, 1);
            check(
                tab.pendingMatches()
                        .getBasicBlockMatch(new CAddress(2), PRIMARY)
                        .getSizeOfMatchedInstructions()
                    == 1,
                "unrelated pair is unchanged");
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
  }

  @Test
  public void manualMatchMenuUpdatesViewsAndDiscardsWithoutSaving() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var original = Files.readAllBytes(source.getMatchesDatabase().toPath());
    var tab = loadEditingTab(workspace, source);
    try {
      runOnEdt(() -> selectBlock(tab, PRIMARY, 1));
      runOnEdt(
          () -> {
            var stored = source.getMatches().getFunctionMatch(new CAddress(1), PRIMARY);
            var controller = tab.getController();
            editPair(tab, false);
            checkFlowShape(tab, 3, 2);
            check(tab.hasChanged() && tab.getController() == controller, "same tab and controller");
            check(stored.getSizeOfMatchedBasicBlocks() == 2, "edit did not alter shared counts");
            check(stored.getBasicBlockMatches().size() == 2, "edit did not alter shared matches");
            selectBlock(tab, PRIMARY, 1);
            selectBlock(tab, SECONDARY, 11);
          });
      runOnEdt(
          () -> {
            editPair(tab, true);
            checkFlowShape(tab, 2, 1);
            check(tab.hasChanged(), "manual pair is pending");
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    check(
        Arrays.equals(original, Files.readAllBytes(source.getMatchesDatabase().toPath())),
        "discard left the original database intact");
    check(
        source
                .getMatches()
                .getFunctionMatch(new CAddress(1), PRIMARY)
                .getSizeOfMatchedInstructions()
            == 2,
        "discard kept the original instruction matches");
  }

  private static void checkPairOnDisk(Diff diff, int blocks, int instructions, boolean manual)
      throws SQLException {
    try (var connection = DriverManager.getConnection("jdbc:sqlite:" + diff.getMatchesDatabase());
        var sql = connection.createStatement();
        var row =
            sql.executeQuery(
                "SELECT basicblocks,edges,instructions,(SELECT count(*) FROM basicblock),"
                    + "(SELECT count(*) FROM instruction),"
                    + "(SELECT count(*) FROM basicblock WHERE algorithm=2 AND evaluate=1)"
                    + " FROM function WHERE address1=1 AND address2=11")) {
      check(
          row.next()
              && row.getInt(1) == blocks
              && row.getInt(2) == (blocks == 2 ? 1 : 0)
              && row.getInt(3) == instructions
              && row.getInt(4) == blocks
              && row.getInt(5) == instructions
              && row.getInt(6) == (manual ? 1 : 0)
              && !row.next(),
          "function totals agree with stored blocks, instructions and manual flag");
    }
  }

  @Test
  public void manualSaveRollsBackRetriesAndReopens() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var tab = loadEditingTab(workspace, source);
    try (var connection =
            DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = connection.createStatement()) {
      sql.execute(
          "CREATE TRIGGER reject_counts BEFORE UPDATE ON function BEGIN "
              + "SELECT RAISE(ABORT,'late count failure'); END");
      runOnEdt(() -> selectBlock(tab, PRIMARY, 1));
      runOnEdt(
          () -> {
            editPair(tab, false);
            var failure = assertThrows(SQLException.class, tab::saveEdits);
            check(
                failure.getMessage().contains("late count failure")
                    && tab.hasChanged()
                    && tab.getDiff() == source
                    && source.getMatches().getSizeOfMatchedBasicBlocks() == 2,
                "failed save keeps pending changes and shared counts");
            checkFlowShape(tab, 3, 2);
          });
      checkPairOnDisk(source, 2, 2, false);
      sql.execute("DROP TRIGGER reject_counts");
      runOnEdt(
          () -> {
            menuItem(tab.getMenuBar().getMenu(0), "Save Changes").doClick(0);
            check(
                !tab.hasChanged()
                    && source.getMatches().getSizeOfMatchedBasicBlocks() == 1
                    && source.getMatches().getSizeOfMatchedJumps() == 0
                    && source.getMatches().getSizeOfMatchedInstructions() == 1,
                "saved totals published once");
          });
      checkPairOnDisk(source, 1, 1, false);
      runOnEdt(
          () -> {
            editPair(tab, true);
            check(tab.closeView(true), "save the new pair on close");
          });
      checkPairOnDisk(source, 2, 1, true);
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    var reopened = loadEditingTab(workspace, source);
    runOnEdt(
        () -> {
          try {
            checkFlowShape(reopened, 2, 1);
            var stored = source.getMatches().getFunctionMatch(new CAddress(1), PRIMARY);
            var block = stored.getBasicBlockMatch(new CAddress(1), PRIMARY);
            check(
                block.getAlgorithmId() == 2
                    && block.getAddress(SECONDARY) == 11
                    && block.getSizeOfMatchedInstructions() == 0
                    && !reopened.hasChanged(),
                "manual match persisted without inventing instruction matches");
          } finally {
            reopened.closeView(false);
          }
        });
  }

  private static RawFlowGraph multigraph(ESide side) {
    var start = block(1, side);
    var end = block(2, side);
    var jumps = new ArrayList<RawJump>();
    jumps.add(new RawJump(start, start, EJumpType.UNCONDITIONAL));
    jumps.add(new RawJump(start, end, EJumpType.JUMP_TRUE));
    jumps.add(new RawJump(start, end, EJumpType.JUMP_FALSE));
    if (side == SECONDARY) {
      jumps.add(new RawJump(end, start, EJumpType.UNCONDITIONAL));
    }
    return new RawFlowGraph(
        new CAddress(1), "parallel", EFunctionType.NORMAL, List.of(start, end), jumps, side);
  }

  @Test
  public void manualBatchSplitAndRejoinKeepsParallelAndRecursiveJumps() throws Exception {
    var owner = match(1).withBasicBlockMatches(List.of(pair(1), pair(2)));
    owner.setSizeOfMatchedJumps(3);
    var original =
        RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(
            owner, multigraph(PRIMARY), multigraph(SECONDARY));
    var data = new FlowGraphViewData(flowOwner(), original);
    var split = BlockMatchEdit.create(data, owner, original.getNodes(), false);
    check(
        split.graph.nodeCount() == 4
            && split.graph.getEdges().size() == 7
            && split.match.getSizeOfMatchedJumps() == 0
            && split.match.getSizeOfMatchedInstructions() == 0,
        "split retained every single jump");
    var nodes = split.graph.getNodes();
    check(
        !BlockMatchEdit.accepts(List.of(nodes.get(0), nodes.get(1)), true),
        "cannot join two primary blocks");
    nodes.get(0).setVisible(false);
    check(
        !BlockMatchEdit.accepts(List.of(nodes.get(0), nodes.get(2)), true),
        "hidden node is not an edit target");
    nodes.get(0).setVisible(true);
    data.replaceFlowGraph(split.graph);
    var first = BlockMatchEdit.create(data, split.match, List.of(nodes.get(2), nodes.get(0)), true);
    check(
        first.match.getSizeOfMatchedJumps() == 1 && first.graph.getEdges().size() == 6,
        "one matched self-loop");
    data.replaceFlowGraph(first.graph);
    var joined =
        BlockMatchEdit.create(
            data,
            first.match,
            List.of(first.graph.getNodes().get(1), first.graph.getNodes().get(2)),
            true);
    check(
        joined.match.getSizeOfMatchedJumps() == 3
            && joined.graph.getEdges().size() == 4
            && joined.match.getSizeOfMatchedInstructions() == 0,
        "two parallel jumps and one loop matched; reverse jump stays unmatched");
    check(
        original.getNodes().get(0).getRawNode(PRIMARY).getOutgoingEdges().size() == 3
            && owner.getSizeOfMatchedInstructions() == 2,
        "original adjacency and instruction matches intact");
  }

  @Test
  public void manualMatchKeepsCommentsAndRejectsStalePopup() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var tab = loadEditingTab(workspace, source);
    var address = new CAddress(1);
    try {
      runOnEdt(() -> selectBlock(tab, PRIMARY, 1));
      runOnEdt(
          () -> {
            var data = (FlowGraphViewData) tab.getView();
            var before = data.getRawGraph(PRIMARY).getBasicBlock(address);
            check(
                Colors.JUMP_CONDITIONAL_TRUE.darker().equals(before.getBorderColor()),
                "a loaded flow marks the entry block");
            var pane = tab.getController().view(PRIMARY_GRAPH);
            var popup = new JPopupMenu();
            check(pane.populateNodeMenu(popup, before), "popup for selected block");
            var history = combinedHistory(tab);
            var first = history.getPathForRow(0);
            history.expandPath(first);
            var member = history.getPathForRow(1);
            check(
                menuNames(history.menuFor(member)).contains("Zoom to Basic Block"),
                "history member uses the current block");
            var remove = menuItem(popup, "Delete Basic Block Matches");
            tab.editComments(
                PRIMARY,
                editor -> {
                  noteAt(editor, 1).setText("before split");
                  return true;
                });
            var original = before.getInstruction(address);
            var oldSelection = tab.getController().selectedForMatching();
            var match = source.getMatches().getFunctionMatch(address, PRIMARY);
            assertThrows(
                IllegalArgumentException.class,
                () ->
                    BlockMatchEdit.create(
                        data, match, List.of(oldSelection.get(0), oldSelection.get(0)), false));
            pane.canvas.setZoom(1.25);
            pane.canvas.setViewPoint(new PointD(111.25, 3.5));
            var origin = pane.canvas.getViewPoint();
            remove.doClick(0);
            checkFlowShape(tab, 3, 2);
            check(
                history.getRowCount() == 2
                    && history.menuFor(first).getComponentCount() == 0
                    && history.menuFor(member).getComponentCount() == 0,
                "split keeps history but detaches old tree paths");
            tab.getController().undoSelection();
            check(tab.getController().selectedForMatching().isEmpty(), "undo across a split");
            tab.getController().redoSelection();
            check(
                tab.getController().selectedForMatching().size() == 2, "redo selects both halves");
            var fresh = tab.getController().view(PRIMARY_GRAPH);
            check(
                fresh.canvas.getZoom() == 1.25 && sameCenter(origin, fresh.canvas.getViewPoint()),
                "match edit kept the camera");
            check(
                pane.canvas.getInputMode() == null && pane.canvas.getGraph().getNodes().size() == 0,
                "old pane released");
            var replacement =
                data.getRawGraph(PRIMARY).getBasicBlock(address).getInstruction(address);
            check(
                original != replacement && replacement.getComments().get(0).isModified(),
                "copied instruction kept pending comment");
            assertThrows(
                IllegalArgumentException.class,
                () -> BlockMatchEdit.create(data, tab.pendingMatches(), oldSelection, false));
            editPair(tab, true);
            tab.getController().undoSelection();
            check(tab.getController().selectedForMatching().isEmpty(), "undo across a join");
            tab.getController().redoSelection();
            check(
                tab.getController().selectedForMatching().size() == 1, "redo selects joined block");
            remove.doClick(0);
            checkFlowShape(tab, 2, 1);
            tab.editComments(
                PRIMARY,
                editor -> {
                  noteAt(editor, 1).setText("after rejoin");
                  return true;
                });
            check(
                original.getComment(ECommentPlacement.ABOVE_LINE).equals("before split"),
                "a stale instruction must not share comment edits");
            check(tab.closeView(true), "save comment and match together");
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    var reopened = loadEditingTab(workspace, source);
    runOnEdt(
        () -> {
          try {
            var flow = (FlowGraphViewData) reopened.getView();
            var left = flow.getRawGraph(PRIMARY).getBasicBlock(address);
            var right = flow.getRawGraph(SECONDARY).getBasicBlock(new CAddress(11));
            check(
                left.getInstruction(address)
                        .getComment(ECommentPlacement.ABOVE_LINE)
                        .equals("after rejoin")
                    && !right.getInstruction(new CAddress(11)).hasComments()
                    && !reopened.hasChanged(),
                "edited instruction reopens on its own side");
          } finally {
            reopened.closeView(false);
          }
        });
  }

  @Test
  public void manualMatchUnsavedInputRequiresNewDestination() throws Exception {
    var workspace = commentWorkspace();
    var source = functionSource();
    writePairedGraphs(source, 1);
    var initial = Files.readAllBytes(source.getMatchesDatabase().toPath());
    var data = functionData(source);
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    manager.openFlowGraph(data, source.getMatches().getFunctionMatches()[0], message -> {});
    var tab =
        ViewTabPanelInitializer.onEdt(() -> (SwingGraphTab) manager.getViewTabPanels().get(0));
    try {
      runOnEdt(() -> selectBlock(tab, PRIMARY, 1));
      runOnEdt(
          () -> {
            editPair(tab, false);
            assertThrows(SQLException.class, tab::saveEdits);
            check(tab.hasChanged(), "unsaved source cannot be overwritten");
          });
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    check(
        Arrays.equals(initial, Files.readAllBytes(source.getMatchesDatabase().toPath())),
        "no in-place replacement of unregistered inputs");
  }

  @Test
  public void manualSaveRefusesReplacedOrModifiedData() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var tab = loadEditingTab(workspace, source);
    try (var connection =
            DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = connection.createStatement()) {
      runOnEdt(() -> selectBlock(tab, PRIMARY, 1));
      runOnEdt(() -> editPair(tab, false));
      // Same pair and totals, but another writer changed the instruction mapping.
      sql.executeUpdate("UPDATE instruction SET address2=99 WHERE basicblockid=1");
      runOnEdt(
          () -> {
            assertThrows(SQLException.class, tab::saveEdits);
            check(tab.hasChanged(), "a conflicting save stays pending");
          });
      try (var rows = sql.executeQuery("SELECT address2 FROM instruction WHERE basicblockid=1")) {
        check(rows.next() && rows.getLong(1) == 99, "later edit survived");
      }
      sql.executeUpdate("UPDATE instruction SET address2=11 WHERE basicblockid=1");
      sql.executeUpdate("UPDATE file SET hash='other' WHERE id=2");
      runOnEdt(() -> assertThrows(SQLException.class, tab::saveEdits));
      checkPairOnDisk(source, 2, 2, false);
      sql.executeUpdate("UPDATE file SET hash='source-B' WHERE id=2");
      sql.execute(
          "CREATE TRIGGER skip_instruction BEFORE INSERT ON instruction BEGIN "
              + "SELECT RAISE(IGNORE); END");
      runOnEdt(() -> assertThrows(SQLException.class, tab::saveEdits));
      checkPairOnDisk(source, 2, 2, false);
      sql.execute("DROP TRIGGER skip_instruction");
      runOnEdt(tab::saveEdits);
      checkPairOnDisk(source, 1, 1, false);
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
  }

  @Test
  public void manualSaveAsPreservesOriginalAndRejectsStaleCopy() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var tab = loadEditingTab(workspace, source);
    var folder = temporary.newFolder("Function Diff Views", "edited");
    var destination = new File(folder, "Edited.BinDiff");
    var left = new File(folder, "Left.BinExport");
    var right = new File(folder, "Right.BinExport");
    var initial = Files.readAllBytes(source.getMatchesDatabase().toPath());
    Diff saved;
    try {
      try (var stale = new FunctionDiffSaveAs(source, destination, left, right)) {
        stale.prepare();
        runOnEdt(() -> selectBlock(tab, PRIMARY, 1));
        runOnEdt(
            () -> {
              editPair(tab, false);
              assertThrows(IOException.class, () -> tab.finishSaveAs(stale));
              check(
                  tab.hasChanged() && tab.getDiff() == source && !destination.exists(),
                  "a stale snapshot cannot consume a pending edit");
            });
      }
      try (var copy = new FunctionDiffSaveAs(source, destination, left, right)) {
        copy.prepare(ViewTabPanelInitializer.onEdt(tab::pendingMatches));
        runOnEdt(() -> tab.finishSaveAs(copy));
      }
      saved = ViewTabPanelInitializer.onEdt(tab::getDiff);
      check(saved != source && saved.getMatchesDatabase().equals(destination), "new owner");
      checkPairOnDisk(saved, 1, 1, false);
      runOnEdt(
          () -> {
            check(
                !tab.hasChanged() && saved.getMatches().getSizeOfMatchedBasicBlocks() == 1,
                "copy received edited counts");
            check(
                saved.getFunction(new CAddress(1), PRIMARY)
                    != source.getFunction(new CAddress(1), PRIMARY),
                "copy does not alias the original function");
            editPair(tab, true);
            menuItem(tab.getMenuBar().getMenu(0), "Save Changes").doClick(0);
            check(!tab.hasChanged(), "subsequent edits go to the copy");
          });
      checkPairOnDisk(saved, 2, 1, true);
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
    check(
        Arrays.equals(initial, Files.readAllBytes(source.getMatchesDatabase().toPath()))
            && source
                    .getMatches()
                    .getFunctionMatch(new CAddress(1), PRIMARY)
                    .getSizeOfMatchedInstructions()
                == 2,
        "source file and in-memory owner unchanged");
    var reopened = loadEditingTab(workspace, saved);
    runOnEdt(
        () -> {
          try {
            checkFlowShape(reopened, 2, 1);
            check(
                reopened.getTitle().equals("Edited") && !reopened.hasChanged(),
                "clean copy reopens");
          } finally {
            reopened.closeView(false);
          }
        });
  }

  @Test
  public void saveAsDetachedFunctionEnablesEditingAndLoadsWorkspaceNotes() throws Exception {
    var workspace = commentWorkspace();
    var source = savedFunction(workspace);
    var workspaceFile = workspace.getWorkspaceFile();
    try (var db = new CommentsDatabase(workspaceFile, false)) {
      db.writeBasicblockComment("source-A", new CAddress(1), new CAddress(1), "existing block");
      db.writeInstructionComment(
          "source-B",
          new CAddress(11),
          new CAddress(11),
          ECommentPlacement.ABOVE_LINE,
          "existing row");
    }
    workspace.closeWorkspace();
    var tab = loadEditingTab(workspace, source);
    var loader = new WorkspaceLoader(workspaceFile, workspace);
    loader.loadMetaData();
    check(loader.getErrorMessage().isEmpty(), loader.getErrorMessage());
    var folder = temporary.newFolder("Function Diff Views", "attached");
    try {
      try (var copy =
          new FunctionDiffSaveAs(
              source,
              new File(folder, "Attached.BinDiff"),
              new File(folder, "Left.BinExport"),
              new File(folder, "Right.BinExport"))) {
        copy.prepare();
        runOnEdt(() -> tab.finishSaveAs(copy));
      }
      runOnEdt(
          () -> {
            var flow = (FlowGraphViewData) tab.getView();
            var left = flow.getRawGraph(PRIMARY).getBasicBlock(new CAddress(1));
            var right = flow.getRawGraph(SECONDARY).getBasicBlock(new CAddress(11));
            check(
                left.getComment().equals("existing block")
                    && right
                        .getInstruction(new CAddress(11))
                        .getComment(ECommentPlacement.ABOVE_LINE)
                        .equals("existing row")
                    && !tab.hasChanged(),
                "workspace notes are restored without becoming edits");
            var menu = tab.getMenuBar().getMenu(0);
            check(
                menuItem(menu, "Edit Comments...").isVisible()
                    && menuItem(menu, "Add Basic Block Match").isVisible(),
                "editing is available without reopening");
            selectBlock(tab, PRIMARY, 1);
            tab.editComments(
                PRIMARY,
                editor -> {
                  noteAt(editor, 0).setText("updated block");
                  return true;
                });
            check(tab.hasChanged(), "comment edit is pending");
            tab.saveEdits();
            editPair(tab, false);
            check(tab.pendingMatches() != null, "match edit is available after attachment");
          });
      try (var db = new CommentsDatabase(workspaceFile, false)) {
        check(
            "updated block"
                    .equals(
                        db.readBasicblockComments("source-A", new CAddress(1)).get(new CAddress(1)))
                && "existing row"
                    .equals(
                        db.readInstructionComments("source-B", new CAddress(11))
                            .get(Pair.make(new CAddress(11), ECommentPlacement.ABOVE_LINE))),
            "saving preserves the other side's existing note");
      }
    } finally {
      runOnEdt(() -> tab.closeView(false));
    }
  }

  @Test
  public void openSavedFunctionWithoutPreload() throws Exception {
    checkFunctionReopen(false);
  }

  @Test
  public void openSavedFunctionAfterPreload() throws Exception {
    checkFunctionReopen(true);
  }

  private void checkFunctionReopen(boolean preload) throws Exception {
    var workspace = commentWorkspace();
    var diff = savedFunction(workspace);
    if (preload) {
      new DiffLoader(new LinkedHashSet<>(List.of(diff))).execute();
    }
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    var left = new CAddress(1);
    var right = new CAddress(11);
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      db.writeBasicblockComment("source-B", right, right, "right note");
    }
    var loader = loadFunctionTab(workspace, manager, diff);
    if (loader.getException() != null) {
      throw new AssertionError("reopening saved function", loader.getException());
    }
    runOnEdt(
        () -> {
          var tab = (SwingGraphTab) manager.getTabPanel(left, right, diff);
          check(
              tab != null && tab.isFunctionDiffTab() && tab.getTitle().equals("Input"),
              "loaded function tab");
          try {
            var view = (FlowGraphViewData) tab.getView();
            check(
                view.getFunctionName(PRIMARY).equals("A1")
                    && view.getFunctionName(SECONDARY).equals("Longer B1"),
                "stored names, not request names");
            var combined = view.getCombinedRawGraph();
            check(
                combined.getNodes().size() == 2 && combined.getEdges().size() == 1,
                "reloaded paired graph");
            var primary = view.getRawGraph(PRIMARY).getBasicBlock(left);
            var secondary = view.getRawGraph(SECONDARY).getBasicBlock(right);
            check(
                primary.getInstruction(left).getMnemonic().equals("alpha")
                    && secondary.getInstruction(right).getMnemonic().equals("beta"),
                "correct side contents");
            var pane = tab.getController().view(SECONDARY_GRAPH);
            check(
                pane.node(secondary).getLabels().getItem(0).getText().contains("right note")
                    && primary.getComment().isEmpty()
                    && !tab.hasChanged(),
                "reopened note on its own side");
          } finally {
            tab.closeView(false);
          }
          check(
              manager.getViewTabPanels().isEmpty()
                  && !diff.getViewManager().containsView(left, right),
              "release loaded view");
        });
  }

  @Test
  public void functionDiffSaveAsCommand() throws Exception {
    var workspace = commentWorkspace();
    var source = functionSource();
    writePairedGraphs(source, 1);
    var original = Files.readAllBytes(source.getMatchesDatabase().toPath());
    var data = functionData(source);
    var address = data.getAddress(PRIMARY);
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    manager.openFlowGraph(data, source.getMatches().getFunctionMatches()[0], message -> {});
    var tab =
        ViewTabPanelInitializer.onEdt(() -> (SwingGraphTab) manager.getViewTabPanels().get(0));
    var initialIcon = ViewTabPanelInitializer.onEdt(tab::getIcon);
    var other =
        new FlowGraphViewData(
            flowOwner(),
            RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, flow(PRIMARY), null));
    manager.openFlowGraph(other, null, message -> {});
    var folder = temporary.newFolder("Function Diff Views", "pair");
    var destination = new File(folder, "My View.BinDiff");
    var left = new File(folder, "Left.BinExport");
    var right = new File(folder, "Right.BinExport");
    var captured = new AtomicReference<Diff>();
    var listener =
        new WorkspaceListener() {
          @Override
          public void addedDiff(Diff saved) {
            check(SwingUtilities.isEventDispatchThread(), "notify workspace on EDT");
            check(
                destination.isFile() && left.isFile() && right.isFile(),
                "publish only completed files");
            captured.set(saved);
          }
        };
    workspace.addListener(listener);
    try (var copy = new FunctionDiffSaveAs(source, destination, left, right)) {
      runOnEdt(
          () -> {
            manager.selectTab(tab);
            var menu = tab.getMenuBar().getMenu(0);
            var saveAs = menuItem(menu, "Save View As...");
            check(saveAs.isEnabled(), "save a clean function diff");
            var zoom = menuItem(menu(tab, "Graphs"), "Zoom to Selected");
            check(!zoom.getAccelerator().equals(saveAs.getAccelerator()), "distinct zoom shortcut");
            check(!menuItem(menu, "Save Comments").isEnabled(), "no pending edits");
            var pane = tab.getController().view(PRIMARY_GRAPH);
            pane.canvas
                .getSelection()
                .add(pane.node(data.getRawGraph(PRIMARY).getBasicBlock(address)));
            tab.editComments(
                PRIMARY,
                editor -> {
                  noteAt(editor, 0).setText("preserved edit");
                  return true;
                });
          });
      copy.prepare();
      check(!destination.exists() && workspace.getDiffList().isEmpty(), "no partial publication");
      runOnEdt(
          () -> {
            var tabs = manager.getTabbedPane();
            String otherTitle = tabs.getTitleAt(1);
            tabs.setSelectedIndex(1);
            tab.finishSaveAs(copy);
            check(
                tabs.getSelectedIndex() == 1 && otherTitle.equals(tabs.getTitleAt(1)),
                "save must not steal or rename the selected tab");
            var saved = data.getDiff();
            check(
                saved != source
                    && saved == captured.get()
                    && saved.getMatchesDatabase().equals(destination),
                "workspace owns the new diff");
            check(
                manager.getTabPanel(address, address, saved) == tab
                    && manager.getTabPanel(address, address, source) == null
                    && !source.getViewManager().containsView(address, address),
                "the original tab moved");
            check(
                tab.getTitle().equals("My View")
                    && manager.getTabbedPane().getTitleAt(0).equals("My View")
                    && initialIcon != tab.getIcon(),
                "rename and saved icon");
            source.closeDiff();
            check(
                saved.getMatches().isFunctionMatch(address, address),
                "old close cannot clear the new match index");
            check(tab.hasChanged() && tab.closeView(true), "pending comments still save on close");
          });
    } finally {
      workspace.removeListener(listener);
      runOnEdt(() -> manager.getViewTabPanels().forEach(panel -> panel.closeView(false)));
    }
    check(
        Arrays.equals(original, Files.readAllBytes(source.getMatchesDatabase().toPath())),
        "source unchanged");
    check(
        Arrays.equals(
                Files.readAllBytes(source.getExportFile(PRIMARY).toPath()),
                Files.readAllBytes(left.toPath()))
            && Arrays.equals(
                Files.readAllBytes(source.getExportFile(SECONDARY).toPath()),
                Files.readAllBytes(right.toPath())),
        "both exports");
    var reopened = new Workspace();
    var loader = new WorkspaceLoader(workspace.getWorkspaceFile(), reopened);
    loader.loadMetaData();
    check(
        loader.getErrorMessage().isEmpty() && reopened.getDiffList(true).size() == 1,
        "reload function view");
    var restored = reopened.getDiffList(true).get(0);
    var metadata = (FunctionDiffMetadata) restored.getMetadata();
    check(
        restored.getExportFile(PRIMARY).equals(left)
            && restored.getExportFile(SECONDARY).equals(right)
            && metadata.getFunctionAddress(PRIMARY).equals(address)
            && metadata.getFunctionName(PRIMARY).equals("A1")
            && metadata.getFunctionName(SECONDARY).equals("Longer B1"),
        "saved names and addresses");
    try (var db = new CommentsDatabase(reopened.getWorkspaceFile(), false)) {
      check(
          "preserved edit".equals(db.readBasicblockComments("source-A", address).get(address)),
          "workspace note");
    }
    var nextManager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(reopened, t -> {}));
    var task = loadFunctionTab(reopened, nextManager, restored);
    if (task.getException() != null) {
      throw new AssertionError("reopen after Save As", task.getException());
    }
    runOnEdt(
        () -> {
          var next = (SwingGraphTab) nextManager.getTabPanel(address, address, restored);
          try {
            var flow = (FlowGraphViewData) next.getView();
            check(
                next.getTitle().equals("My View")
                    && flow.getCombinedRawGraph().getEdges().size() == 1,
                "saved graph reopens in a new manager");
            var block = flow.getRawGraph(PRIMARY).getBasicBlock(address);
            check(
                next.getController()
                        .view(PRIMARY_GRAPH)
                        .node(block)
                        .getLabels()
                        .getItem(0)
                        .getText()
                        .contains("preserved edit")
                    && flow.getRawGraph(SECONDARY).getBasicBlock(address).getComment().isEmpty(),
                "saved note appears only on the primary canvas");
          } finally {
            next.closeView(false);
          }
        });
  }

  @Test
  public void rejectStaleFunctionSave() throws Exception {
    var workspace = commentWorkspace();
    var source = functionSource();
    writePairedMatches(source, 1);
    var data = functionData(source);
    var folder = temporary.newFolder("stale");
    var target = new File(folder, "Copy.BinDiff");
    var left = new File(folder, "left.BinExport");
    var right = new File(folder, "right.BinExport");
    Files.writeString(right.toPath(), "right");
    try (var copy = new FunctionDiffSaveAs(source, target, left, right)) {
      copy.prepare();
      Files.writeString(right.toPath(), "someone else");
      runOnEdt(() -> assertThrows(IOException.class, () -> copy.commit(workspace, data)));
    }
    check(
        !left.exists() && !target.exists() && workspace.getDiffList().isEmpty(),
        "stale export aborts publication");
    check(Files.readString(right.toPath()).equals("someone else"), "leave the changed file alone");
  }

  @Test
  public void saveAsRejectsChangedPairingsEvenWhenCountsMatch() throws Exception {
    var source = functionSource();
    writePairedMatches(source, 1);
    try (var connection =
            DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = connection.createStatement()) {
      sql.executeUpdate("UPDATE basicblock SET address2=3-address2");
      sql.executeUpdate("UPDATE instruction SET address2=3-address2");
    }
    var folder = temporary.newFolder("stale-matches");
    try (var copy =
        new FunctionDiffSaveAs(
            source,
            new File(folder, "copy.BinDiff"),
            new File(folder, "left.BinExport"),
            new File(folder, "right.BinExport"))) {
      assertThrows(IOException.class, copy::prepare);
    }
    check(folder.list().length == 0, "stale matches leave no copies");
  }

  @Test
  public void rejectReplacedMatchesDatabase() throws Exception {
    var source = functionSource();
    try (var conn = DriverManager.getConnection("jdbc:sqlite:" + source.getMatchesDatabase());
        var sql = conn.createStatement()) {
      sql.execute("UPDATE function SET address2=77");
    }
    var folder = temporary.newFolder("wrong-owner");
    try (var copy =
        new FunctionDiffSaveAs(
            source,
            new File(folder, "Copy.BinDiff"),
            new File(folder, "left.BinExport"),
            new File(folder, "right.BinExport"))) {
      assertThrows(IOException.class, copy::prepare);
    }
    check(folder.list().length == 0, "mismatched copy cleanup");
  }

  @Test
  public void uncheckedFailureDuringWorkspaceSavePreservesSavedIndex() throws Exception {
    var workspace = commentWorkspace();
    var source = functionSource();
    workspace.addDiff(source);
    try (var db = new WorkspaceDatabase(workspace.getWorkspaceFile())) {
      workspace.getDiffList().add(null);
      assertThrows(NullPointerException.class, () -> db.saveWorkspace(workspace));
      workspace.getDiffList().remove(null);
      check(
          db.loadDiffPaths(true).equals(List.of("Input.BinDiff")), "rollback after clearing index");
      db.saveWorkspace(workspace);
    }
  }

  @Test
  public void functionSaveConflictsAndRollback() throws Exception {
    var workspace = commentWorkspace();
    var source = functionSource();
    writePairedMatches(source, 1);
    var data = functionData(source);
    workspace.addDiff(source);
    var folder = temporary.newFolder("destination");
    var target = new File(folder, "Copy.BinDiff");
    var left = new File(folder, "left.BinExport");
    var right = new File(folder, "right.BinExport");
    try (var collision = new FunctionDiffSaveAs(source, target, left, left)) {
      assertThrows(IOException.class, collision::prepare);
    }
    try (var copy = new FunctionDiffSaveAs(source, target, left, right)) {
      copy.prepare();
      Files.writeString(right.toPath(), "unrelated");
      runOnEdt(() -> assertThrows(IOException.class, () -> copy.commit(workspace, data)));
    }
    check(
        !left.exists() && !target.exists() && "unrelated".equals(Files.readString(right.toPath())),
        "do not overwrite a late arrival or leave the first export");
    try (var copy = new FunctionDiffSaveAs(source, target, left, right)) {
      assertThrows(IOException.class, copy::prepare);
    }
    Files.writeString(right.toPath(), "right");
    try (var conn = DriverManager.getConnection("jdbc:sqlite:" + workspace.getWorkspaceFile());
        var sql = conn.createStatement()) {
      sql.execute(
          "CREATE TRIGGER reject_copy BEFORE INSERT ON diffs WHEN NEW.matchesDbPath LIKE"
              + " '%Copy.BinDiff' BEGIN SELECT RAISE(ABORT,'test'); END");
      try (var copy = new FunctionDiffSaveAs(source, target, left, right)) {
        copy.prepare();
        runOnEdt(() -> assertThrows(SQLException.class, () -> copy.commit(workspace, data)));
      }
      sql.execute("DROP TRIGGER reject_copy");
    }
    try (var db = new WorkspaceDatabase(workspace.getWorkspaceFile())) {
      check(
          db.loadDiffPaths(true).equals(List.of("Input.BinDiff")), "failed insert keeps old index");
    }
    check(
        data.getDiff() == source
            && "Input".equals(data.getViewName())
            && workspace.getDiffList().equals(List.of(source)),
        "failed save keeps the owner and index");
    check(
        Arrays.equals(folder.list(), new String[] {"right.BinExport"}),
        "only the shared export remains");
    try (var retry = new FunctionDiffSaveAs(source, target, left, right)) {
      retry.prepare();
      runOnEdt(() -> retry.commit(workspace, data));
    }
    check(
        workspace.getDiffList(true).size() == 2 && data.getDiff() != source && target.isFile(),
        "retry with shared export");
  }

  @Test
  public void pairedCommentOwnership() throws Exception {
    var workspace = commentWorkspace();
    var match = match(1);
    match.loadBasicBlockMatches(List.of(pair(1), pair(2)));
    var primary = flow(PRIMARY);
    var secondary = flow(SECONDARY);
    var address = primary.getAddress();
    var left = primary.getBasicBlock(address);
    var right = secondary.getBasicBlock(address);
    var model = RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(match, primary, secondary);
    var data = new FlowGraphViewData(flowOwner(), model);
    var manager = ViewTabPanelInitializer.onEdt(() -> new TabPanelManager(workspace, t -> {}));
    manager.openFlowGraph(data, match, message -> {});
    runOnEdt(
        () -> {
          var tab = (SwingGraphTab) manager.getTabPanel(address, address, data.getDiff());
          var views = tab.getController();
          var pane = views.view(PRIMARY_GRAPH);
          var selection = pane.canvas.getSelection();
          check(views.selectedBlock() == null, "no edit without a selection");
          selection.add(pane.node(left));
          var pair = views.selectedBlock();
          check(
              pair != null
                  && pair.getRawNode(PRIMARY) == left
                  && pair.getRawNode(SECONDARY) == right,
              "selected owners");
          selection.add(pane.node(primary.getBasicBlock(new CAddress(2))));
          check(views.selectedBlock() == null, "ambiguous selection does not pick the first node");
          selection.clear();
          selection.add(pane.node(left));
          tab.editComments(
              SECONDARY,
              editor -> {
                check(
                    ((JComboBox<?>) editor.getComponent(0)).getSelectedIndex() == 1,
                    "preferred side");
                noteAt(editor, 1).setText("right");
                return true;
              });
          check(
              tab.hasChanged() && left.getComment().isEmpty() && right.getComment().equals("right"),
              "side-specific edit");
          tab.editComments(
              SECONDARY,
              editor -> {
                noteAt(editor, 1).setText("");
                return true;
              });
          check(!tab.hasChanged(), "reverting an edit cancels the pending save");
          tab.editComments(
              PRIMARY,
              editor -> {
                noteAt(editor, 0).setText("left\nline two");
                noteAt(editor, 1).setText("right");
                return true;
              });
          var item = views.view(COMBINED_GRAPH).node(pair);
          var a = item.getLabels().getItem(0);
          var b = item.getLabels().getItem(1);
          check(
              a.getText().contains("line two")
                  && !b.getText().contains("line two")
                  && b.getText().contains("right")
                  && !a.getText().contains("right"),
              "independent comment columns");
          check(
              a.getLayout().getBounds().getMaxX() < b.getLayout().getBounds().getX()
                  && item.getLayout().toRectD().contains(a.getLayout().getBounds(), 0.001)
                  && item.getLayout().toRectD().contains(b.getLayout().getBounds(), 0.001),
              "edited columns still fit");
          check(tab.closeView(true), "save both sides on close");
        });
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      check(
          "left\nline two".equals(db.readBasicblockComments("source-A", address).get(address))
              && "right".equals(db.readBasicblockComments("source-B", address).get(address)),
          "same addresses saved under the right image");
    }
  }

  @Test
  public void clearedSourceCommentStaysCleared() throws Exception {
    var workspace = commentWorkspace();
    var side = flow(PRIMARY);
    var placement = ECommentPlacement.BEHIND_LINE;
    var block = side.getBasicBlock(side.getAddress());
    var source = new RawInstructionComment("source", placement);
    var row = addInstruction(block, List.of(source));
    var data =
        new FlowGraphViewData(
            flowOwner(), RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, side, null));
    row.setComment("", placement);
    CommentsWriter.writeComments(workspace, "A", "B", data);
    var reloaded = flow(PRIMARY);
    var next =
        addInstruction(
            reloaded.getBasicBlock(side.getAddress()),
            List.of(new RawInstructionComment("source", placement)));
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      DiffLoader.loadComments(db, "A", reloaded);
    }
    check(
        next.getComment(placement).isEmpty() && !next.hasComments(),
        "cleared source note reappeared on reload");
    check(source.getText().equals("source"), "editing does not mutate the shared input");
    row.setComment("source", placement);
    CommentsWriter.writeComments(workspace, "A", "B", data);
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      check(
          db.readInstructionComments("A", side.getAddress()).isEmpty(),
          "restoring source text removes override");
    }
  }

  @Test
  public void failedCommentSaveIsAtomic() throws Exception {
    var workspace = commentWorkspace();
    var side = flow(SECONDARY);
    var block = side.getBasicBlock(new CAddress(1));
    var second = side.getBasicBlock(new CAddress(2));
    var data =
        new FlowGraphViewData(
            flowOwner(), RawCombinedFlowGraphBuilder.buildRawCombinedFlowGraph(null, null, side));
    block.setComment("first");
    second.setComment("second");
    try (var conn = DriverManager.getConnection("jdbc:sqlite:" + workspace.getWorkspaceFile());
        var sql = conn.createStatement()) {
      sql.execute(
          "CREATE TRIGGER reject_second BEFORE INSERT ON bd_basicblockComments WHEN"
              + " NEW.basicblockAddr=2 BEGIN SELECT RAISE(ABORT,'test'); END");
      assertThrows(
          SQLException.class, () -> CommentsWriter.writeComments(workspace, "A", "B", data));
      check(block.isChangedComment() && second.isChangedComment(), "failed save preserves changes");
      try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
        check(
            db.readBasicblockComments("B", side.getAddress()).isEmpty(),
            "partial comment save escaped rollback");
      }
      sql.execute("DROP TRIGGER reject_second");
    }
    CommentsWriter.writeComments(workspace, "A", "B", data);
    check(
        !block.isChangedComment() && !second.isChangedComment(),
        "successful retry acknowledges both edits");
    try (var db = new CommentsDatabase(workspace.getWorkspaceFile(), false)) {
      check(
          db.readBasicblockComments("B", side.getAddress()).size() == 2,
          "retry writes both comments");
    }
  }

  @Test
  public void exportDestinations() throws Exception {
    ExportViewDialogTest.run();
  }

  @Test
  public void resourcesTitlesAndPrinting() throws Exception {
    GraphPrintTest.runOffEdt();
    runOnEdt(
        () -> {
          resources();
          GraphTitlePainterTest.run();
          GraphPrintTest.run();
        });
  }

  @Test
  public void graphPanesAndPreferences() throws Exception {
    runOnEdt(
        () -> {
          SwingSettingsTest.run();
          checkPreferences();
          checkCanvasFocus();
          checkTab();
        });
  }

  @Test
  public void modelOwnershipAndSelection() throws Exception {
    runOnEdt(
        () -> {
          checkCounts();
          checkOwnership();
          checkPathSelection();
          checkSelectionActions();
        });
    checkEventDispatch();
  }

  @Test
  public void wholeGraphExportEnclosesFractionalEdges() throws Exception {
    runOnEdt(
        () -> {
          var a = function(1, PRIMARY);
          var b = function(2, PRIMARY);
          for (var node : List.of(a, b)) {
            node.setWidth(60);
            node.setHeight(30);
          }
          a.setX(-100.25);
          a.setY(-36.5);
          b.setX(74.5);
          b.setY(16.25);
          var edge = new RawCall(a, b, new CAddress(3), PRIMARY);
          var graph = new RawCallGraph(List.of(a, b), List.of(edge), PRIMARY);
          try (var view = new SwingGraphView(PRIMARY, graph, node -> node.getName())) {
            view.canvas.setSize(340, 185);
            view.canvas.doLayout();
            view.canvas.setZoom(1.125);
            view.canvas.setViewPoint(new PointD(-106.25, -56.5));
            var camera = view.canvas.getViewport();
            // The enclosing rectangle spans [-101, 135] x [-37, 47], before padding.
            var whole = view.image(false);
            check(
                whole.getWidth() == 266 && whole.getHeight() == 114,
                "fractional whole graph: " + whole.getWidth() + " x " + whole.getHeight());
            var part = view.image(true);
            check(part.getWidth() == 340 && part.getHeight() == 185, "exact viewport size");
            check(camera.equals(view.canvas.getViewport()), "export moved the live camera");
            a.setX(-100);
            a.setY(-36);
            b.setX(74);
            b.setY(16);
            whole = view.image(false);
            check(whole.getWidth() == 264 && whole.getHeight() == 112, "integral bounds");
          }
        });
  }

  @Test
  public void flowGraphsAndExports() throws Exception {
    runOnEdt(SwingGraphViewsTest::checkFlows);
  }

  @Test
  public void callGraphLoaderAndTabManager() throws Exception {
    checkCallLoader();
  }

  @Test
  public void flowStartupAndResize() throws Exception {
    checkFlowStartupFailure();
    checkDelayedFit(false);
    checkDelayedFit(true);
  }

  @Test
  public void callGraphLifecycleAndNavigation() throws Exception {
    runOnEdt(
        () -> {
          checkCallStartupFailure();
          checkCalls();
          checkFunctionNavigation(true);
          checkFunctionNavigation(false);
        });
  }
}
