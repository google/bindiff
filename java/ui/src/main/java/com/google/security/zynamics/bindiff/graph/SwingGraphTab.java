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

import com.google.security.zynamics.bindiff.config.BinDiffConfig;
import com.google.security.zynamics.bindiff.database.CommentsDatabase;
import com.google.security.zynamics.bindiff.database.MatchesDatabase;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SingleViewNode;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.gui.dialogs.ExportViewDialog;
import com.google.security.zynamics.bindiff.gui.dialogs.SaveFunctionDiffViewDialog;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.CriteriaDialog;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.GraphSettingsDialog;
import com.google.security.zynamics.bindiff.gui.dialogs.printing.PrintGraphPreviewDialog;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanelFunctions;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanelManager;
import com.google.security.zynamics.bindiff.gui.tabpanels.menubar.DebugMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.menubar.HelpMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.FunctionDiffIcon;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewTab;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.actions.CloseViewAction;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.menubar.GraphSelectionMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.menubar.GraphsMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.menubar.ModesMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.menubar.SearchMenu;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphViewToolbar;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.SuperGraphPanel;
import com.google.security.zynamics.bindiff.io.CommentsWriter;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.diff.DiffLoader.FlowComments;
import com.google.security.zynamics.bindiff.project.diff.FunctionDiffSaveAs;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedFunction;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.userview.CallGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.utils.GuiUtils;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.ClipboardHelpers;
import com.google.security.zynamics.zylib.gui.CColorChooser;
import com.google.security.zynamics.zylib.gui.CMessageBox;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.GraphImage;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;

/** Application graph tab backed by yFiles for Java Swing. */
public final class SwingGraphTab extends GraphViewTab {
  private static final long serialVersionUID = 1L;
  private final SwingGraphViews views;
  private static final Set<Color> recentColors = new LinkedHashSet<>();
  private CriteriaDialog criteria;
  private JDialog debugWindow;
  private SuperGraphPanel debugGraph;
  private final JMenuBar menus = new JMenuBar();
  private final ModesMenu modes;
  private final Workspace workspace;
  private File workspaceFile;
  private final List<Component> editActions = new ArrayList<>();
  private final Set<RawBasicBlock> editedBlocks =
      Collections.newSetFromMap(new IdentityHashMap<>());
  private final JMenuItem saveComments =
      GuiUtils.buildMenuItem(
          "Save Comments",
          'S',
          KeyEvent.VK_S,
          Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx(),
          event -> saveChanges());
  private FunctionMatchData owner;
  private FunctionMatchData pending;
  private final Consumer<SwingGraphViews> bindInput;
  private static final String ADD_MATCH = "Add Basic Block Match";
  private static final String DELETE_MATCH = "Delete Basic Block Matches";

  public SwingGraphTab(
      Workspace workspace,
      ViewData data,
      FunctionMatchData match,
      BiConsumer<IAddress, IAddress> openFlowGraph) {
    this(workspace, data, match, openFlowGraph, ClipboardHelpers::copyToClipboard);
  }

  SwingGraphTab(
      Workspace workspace,
      ViewData data,
      FunctionMatchData match,
      BiConsumer<IAddress, IAddress> openFlowGraph,
      Consumer<String> copy) {
    super(data);
    SwingGraphView.requireEdt();
    this.workspace = workspace;
    workspaceFile = workspace.getWorkspaceFile();
    owner = match;
    var config = BinDiffConfig.getInstance();
    var settings =
        new GraphSettings(
            data.isCallGraphView()
                ? config.getInitialCallGraphSettings()
                : config.getInitialFlowGraphSettings());
    views =
        data.isCallGraphView()
            ? SwingGraphViews.forCalls((CallGraphViewData) data)
            : SwingGraphViews.forFlows((FlowGraphViewData) data, match);
    Consumer<String> copyNodeText = text -> copyText(copy, text);
    bindInput =
        panes -> {
          for (var role :
              List.of(EGraph.PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH, EGraph.COMBINED_GRAPH)) {
            var pane = panes.view(role);
            if (data.isCallGraphView()) {
              pane.onNodeDoubleClick(node -> openFunction(node, openFlowGraph));
            }
            var mode = (SwingGraphInputMode) pane.canvas.getInputMode();
            mode.bindKeyboard(views, role, copyNodeText);
            pane.onNodePopup(
                (menu, node) -> populateMenu(menu, role, node, openFlowGraph, copyNodeText));
          }
        };
    try {
      views.bind(settings);
      bindInput.accept(views);
      var toolbar = new JToolBar();
      toolbar.setFloatable(false);
      toolbar.add(GraphViewToolbar.viewModes(settings));
      toolbar.add(GraphViewToolbar.layouts(views));
      toolbar.add(GraphViewToolbar.fit(views));
      add(toolbar, BorderLayout.NORTH);
      var menu = new JMenu("View");
      menu.setMnemonic('V');
      var primaryPrint = addPrint(menu, EGraph.PRIMARY_GRAPH, "Print Primary Graph...", 'P');
      var secondaryPrint = addPrint(menu, EGraph.SECONDARY_GRAPH, "Print Secondary Graph...", 'S');
      var combinedPrint = addPrint(menu, EGraph.COMBINED_GRAPH, "Print Combined Graph...", 'C');
      menu.addSeparator();
      var export =
          menu.add(GuiUtils.buildMenuItem("Export View as Image...", 'E', event -> exportImages()));
      views.onVisibilityChanged(
          () -> {
            primaryPrint.setEnabled(hasGraph(EGraph.PRIMARY_GRAPH));
            secondaryPrint.setEnabled(hasGraph(EGraph.SECONDARY_GRAPH));
            combinedPrint.setEnabled(hasGraph(EGraph.COMBINED_GRAPH));
            export.setEnabled(combinedPrint.isEnabled());
          });
      menu.addSeparator();
      if (data.isFlowGraphView()) {
        int firstEditItem = menu.getMenuComponentCount();
        if (ownsMatch()) {
          var add = menu.add(GuiUtils.buildMenuItem(ADD_MATCH, 'B', e -> changeMatch(true)));
          var remove = menu.add(GuiUtils.buildMenuItem(DELETE_MATCH, 'D', e -> changeMatch(false)));
          views.onMatchSelectionChanged(
              () -> {
                var selected = views.selectedForMatching();
                add.setEnabled(
                    BlockMatchEdit.accepts(BlockMatchEdit.targets(selected, true), true));
                remove.setEnabled(
                    BlockMatchEdit.accepts(BlockMatchEdit.targets(selected, false), false));
              });
          menu.addSeparator();
        }
        menu.add(
            GuiUtils.buildMenuItem(
                "Edit Comments...",
                'M',
                event ->
                    editComments(
                        settings.getFocus(),
                        editor ->
                            JOptionPane.showConfirmDialog(
                                    this,
                                    editor,
                                    "Edit Comments",
                                    JOptionPane.OK_CANCEL_OPTION,
                                    JOptionPane.PLAIN_MESSAGE)
                                == JOptionPane.OK_OPTION)));
        saveComments.setEnabled(false);
        menu.add(saveComments);
        menu.addSeparator();
        for (int i = firstEditItem; i < menu.getMenuComponentCount(); i++) {
          var item = menu.getMenuComponent(i);
          editActions.add(item);
          item.setVisible(workspaceFile != null);
        }
      }
      if (data.isFlowGraphView() && getDiff().isFunctionDiff()) {
        menu.add(GuiUtils.buildMenuItem("Save View As...", 'A', event -> saveViewAs()));
        menu.addSeparator();
      }
      menu.add(GuiUtils.buildMenuItem("Close View", 'C', new CloseViewAction(this)));
      menus.add(menu);
      modes = new ModesMenu(settings);
      menus.add(modes);
      menus.add(
          new GraphsMenu(
              views,
              event -> new GraphSettingsDialog(workspace.getWindow(), settings).setVisible(true)));
      var selection = new JMenu("Selection");
      selection.setMnemonic('S');
      GraphSelectionMenu.addActions(selection, views);
      selection.addSeparator();
      selection.add(
          GuiUtils.buildMenuItem(
              "Select by Criteria...", 'I', KeyEvent.VK_F3, 0, event -> selectByCriteria()));
      selection.addSeparator();
      selection.add(
          GuiUtils.buildMenuItem(
              "Color Selected Nodes...", 'S', event -> chooseNodeColor(IViewNode::isSelected)));
      selection.add(
          GuiUtils.buildMenuItem(
              "Color Unselected Nodes...",
              'U',
              event -> chooseNodeColor(node -> !node.isSelected())));
      selection.add(
          GuiUtils.buildMenuItem(
              "Color Invisible Nodes...",
              'N',
              event -> chooseNodeColor(node -> !node.isVisible())));
      selection.add(
          GuiUtils.buildMenuItem(
              "Reset Default Node Colors", 'R', event -> views.resetNodeColors(currentMatch())));
      menus.add(selection);
      var searchMenu = new SearchMenu(views);
      toolbar.add(
          GraphViewToolbar.selection(
              views, this::selectByCriteria, () -> getWindowMenu().resetLayout()));
      toolbar.add(modes.createToolbar());
      var searchBar = views.createSearchBar();
      searchBar.add(searchMenu.createToolbar(), BorderLayout.EAST);
      toolbar.add(searchBar);
      views.onSearchResultsChanged(searchMenu::setResultsAvailable);
      menus.add(searchMenu);
      views.mount(this, copyNodeText);
      menus.add(getWindowMenu());
      // Let the Window menu's secondary-pane accelerator handle F10, not menu-bar focus.
      menus
          .getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
          .put(KeyStroke.getKeyStroke("F10"), "none");
      var window = workspace.getWindow();
      if (window != null) {
        var functions = new TabPanelFunctions(window, workspace);
        if (config.getDebugSettings().getShowMenu()) {
          var debug = menus.add(new DebugMenu(functions));
          debug.getItem(0).addActionListener(e -> updateDebugGraph(isShowing()));
        }
        menus.add(new HelpMenu(functions));
      }
    } catch (RuntimeException | Error failure) {
      try {
        views.close();
      } catch (RuntimeException | Error cleanup) {
        if (failure != cleanup) {
          failure.addSuppressed(cleanup);
        }
      }
      throw failure;
    }
  }

  private static void openFunction(IViewNode<?> node, BiConsumer<IAddress, IAddress> open) {
    if (node instanceof RawCombinedFunction) {
      var pair = (RawCombinedFunction) node;
      open.accept(pair.getAddress(ESide.PRIMARY), pair.getAddress(ESide.SECONDARY));
    } else {
      var function = (RawFunction) node;
      var address = function.getAddress();
      var other = function.getMatchedFunctionAddress();
      if (function.getSide() == ESide.PRIMARY) {
        open.accept(address, other);
      } else {
        open.accept(other, address);
      }
    }
  }

  private void addNodeAction(JPopupMenu menu, String name, Runnable action) {
    menu.add(name)
        .addActionListener(
            event -> {
              if (getView() != null) {
                action.run();
              }
            });
  }

  private void populateMenu(
      JPopupMenu menu,
      EGraph role,
      IViewNode<?> node,
      BiConsumer<IAddress, IAddress> open,
      Consumer<String> copy) {
    boolean calls = getView().isCallGraphView();
    if (calls) {
      addNodeAction(menu, "Open Flow Graphs View", () -> openFunction(node, open));
      menu.addSeparator();
    } else if (workspaceFile != null && ownsMatch()) {
      var selected = views.selectedForMatching();
      for (var pair : selected) {
        if (pair != node
            && pair.getRawNode(ESide.PRIMARY) != node
            && pair.getRawNode(ESide.SECONDARY) != node) {
          continue;
        }
        boolean add =
            pair.getRawNode(ESide.PRIMARY) == null || pair.getRawNode(ESide.SECONDARY) == null;
        if (BlockMatchEdit.accepts(BlockMatchEdit.targets(selected, add), add)) {
          addNodeAction(
              menu,
              add ? ADD_MATCH : DELETE_MATCH,
              () -> {
                if (views.selectedForMatching().equals(selected)) {
                  changeMatch(add);
                }
              });
          menu.addSeparator();
        }
        break;
      }
    }
    addNodeAction(
        menu,
        calls ? "Zoom to Function" : "Zoom to Basic Block",
        () -> views.focusNode(role, node, true));
    menu.addSeparator();
    if (node instanceof CombinedViewNode) {
      var pair = (CombinedViewNode) node;
      addCopyActions(menu, "Primary ", pair.getRawNode(ESide.PRIMARY), copy);
      addCopyActions(menu, "Secondary ", pair.getRawNode(ESide.SECONDARY), copy);
    } else {
      addCopyActions(menu, "", (SingleViewNode) node, copy);
    }
  }

  private void addCopyActions(
      JPopupMenu menu, String side, SingleViewNode node, Consumer<String> copy) {
    if (node == null) {
      return;
    }
    String prefix = "Copy " + side;
    boolean function = node instanceof RawFunction;
    addNodeAction(
        menu,
        prefix + (function ? "Function Address" : "Basic Block Address"),
        () -> copy.accept(node.getAddress().toHexString()));
    if (function) {
      addNodeAction(
          menu, prefix + "Function Name", () -> copy.accept(((RawFunction) node).getName()));
    }
  }

  private void copyText(Consumer<String> copy, String text) {
    try {
      copy.accept(text);
    } catch (IllegalStateException unavailable) {
      CMessageBox.showError(this, "The clipboard is busy. Please try again.");
    }
  }

  private boolean ownsMatch() {
    if (owner == null
        || !owner.isLoaded()
        || getView() == null
        || !getDiff().isLoaded()
        || !getView()
            .hasAddresses(owner.getIAddress(ESide.PRIMARY), owner.getIAddress(ESide.SECONDARY))) {
      return false;
    }
    var matches = getDiff().getMatches();
    return matches != null
        && matches.getFunctionMatch(getView().getAddress(ESide.PRIMARY), ESide.PRIMARY) == owner
        && matches.getFunctionMatch(getView().getAddress(ESide.SECONDARY), ESide.SECONDARY)
            == owner;
  }

  private FunctionMatchData currentMatch() {
    return pending == null ? owner : pending;
  }

  FunctionMatchData pendingMatches() {
    SwingGraphView.requireEdt();
    return pending;
  }

  private void changeMatch(boolean add) {
    changeMatch(add, views::calculateLayout);
  }

  void changeMatch(boolean add, Predicate<SwingGraphLayout> calculate) {
    if (workspaceFile == null
        || !workspaceFile.equals(workspace.getWorkspaceFile())
        || !ownsMatch()) {
      return;
    }
    var selected = BlockMatchEdit.targets(views.selectedForMatching(), add);
    if (!BlockMatchEdit.accepts(selected, add)) {
      return;
    }
    var data = (FlowGraphViewData) getView();
    try {
      var before = currentMatch();
      var edit = BlockMatchEdit.create(data, before, selected, add);
      if (!views.applyMatchEdit(
          edit,
          bindInput,
          layout -> calculate.test(layout) && ownsMatch() && currentMatch() == before)) {
        return;
      }
      pending = edit.match;
      if (debugGraph != null) {
        debugGraph.showGraph(views.view(EGraph.SUPER_GRAPH).canvas.getGraph());
      }
      editedBlocks.clear();
      for (var side : ESide.values()) {
        for (var block : data.getRawGraph(side)) {
          if (block.hasChangedComments()) {
            editedBlocks.add(block);
          }
        }
      }
      refreshSaveAction();
      TabPanelManager.refreshTab(this);
    } catch (GraphCreationException | IllegalArgumentException failure) {
      CMessageBox.showError(this, "Cannot edit block matches: " + failure.getMessage());
    }
  }

  private void refreshSaveAction() {
    saveComments.setText(pending == null ? "Save Comments" : "Save Changes");
    saveComments.setEnabled(hasChanged());
  }

  private <T> T saveOnWorker(String message, Callable<T> task)
      throws InterruptedException, ExecutionException {
    var progress = isShowing() ? new JDialog(workspace.getWindow(), "Save View", true) : null;
    if (progress != null) {
      progress.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
      var label = new JLabel(message);
      label.setBorder(BorderFactory.createEmptyBorder(16, 32, 16, 32));
      progress.add(label);
      progress.pack();
      progress.setLocationRelativeTo(this);
    }
    var worker =
        new SwingWorker<T, Void>() {
          @Override
          protected T doInBackground() throws Exception {
            return task.call();
          }

          @Override
          protected void done() {
            if (progress != null) {
              progress.dispose();
            }
          }
        };
    worker.execute();
    if (progress != null) {
      progress.setVisible(true);
    }
    return worker.get();
  }

  private boolean saveViewAs() {
    var window = workspace.getWindow();
    var dialog = new SaveFunctionDiffViewDialog(window, workspace, getDiff(), getTitle());
    dialog.setVisible(true);
    if (!dialog.isOkPressed() || getView() == null) {
      return false;
    }
    try (var copy =
        new FunctionDiffSaveAs(
            getDiff(),
            dialog.getMatchesDatabaseTargetFile(),
            dialog.getExportBinaryTargetFile(ESide.PRIMARY),
            dialog.getExportBinaryTargetFile(ESide.SECONDARY))) {
      var edits = pending;
      saveOnWorker(
          "Saving function diff...",
          () -> {
            copy.prepare(edits);
            return null;
          });
      finishSaveAs(copy);
      return true;
    } catch (InterruptedException failure) {
      Thread.currentThread().interrupt();
    } catch (ExecutionException failure) {
      CMessageBox.showError(this, "Could not save view: " + failure.getCause().getMessage());
    } catch (IOException | SQLException failure) {
      CMessageBox.showError(this, "Could not save view: " + failure.getMessage());
    }
    return false;
  }

  void finishSaveAs(FunctionDiffSaveAs copy) throws IOException, SQLException {
    SwingGraphView.requireEdt();
    var view = getView();
    var target = workspace.getWorkspaceFile();
    if (!(view instanceof FlowGraphViewData)
        || target == null
        || !copy.isPreparedFor(pending)
        || (pending != null && !ownsMatch())
        || (workspaceFile != null && !workspaceFile.equals(target))) {
      throw new IOException("The original view or workspace is no longer open.");
    }
    var flow = (FlowGraphViewData) view;
    var comments = new EnumMap<ESide, FlowComments>(ESide.class);
    if (workspaceFile == null) {
      // A standalone function tab was loaded without access to this workspace's comments.
      var metadata = getDiff().getDiffMetaData();
      var primary = view.getAddress(ESide.PRIMARY);
      var secondary = view.getAddress(ESide.SECONDARY);
      try {
        saveOnWorker(
            "Loading workspace comments...",
            () -> {
              try (var db = new CommentsDatabase(target, true)) {
                comments.put(
                    ESide.PRIMARY,
                    new FlowComments(db, metadata.getImageHash(ESide.PRIMARY), primary));
                comments.put(
                    ESide.SECONDARY,
                    new FlowComments(db, metadata.getImageHash(ESide.SECONDARY), secondary));
              }
              return null;
            });
      } catch (InterruptedException failure) {
        Thread.currentThread().interrupt();
        throw new IOException("Loading workspace comments was interrupted.", failure);
      } catch (ExecutionException failure) {
        throw new IOException("Could not load workspace comments.", failure.getCause());
      }
      if (getView() != view
          || !target.equals(workspace.getWorkspaceFile())
          || !copy.isPreparedFor(pending)) {
        throw new IOException("The original view or workspace is no longer open.");
      }
    }
    copy.commit(workspace, flow);
    owner =
        getDiff().getMatches().getFunctionMatch(getView().getAddress(ESide.PRIMARY), ESide.PRIMARY);
    pending = null;
    if (workspaceFile == null) {
      workspaceFile = target;
      editActions.forEach(item -> item.setVisible(true));
      boolean changed = false;
      for (var side : ESide.values()) {
        changed |= comments.get(side).applyTo(flow.getRawGraph(side));
      }
      if (changed) {
        views.refreshAllComments(owner);
      }
    }
    refreshSaveAction();
    TabPanelManager.refreshTab(this);
    var window = workspace.getWindow();
    if (window != null
        && window.getController().getTabPanelManager().getTabbedPane().getSelectedComponent()
            == this) {
      window.updateTitle(workspace, this);
    }
  }

  void editComments(ESide preferred, Predicate<GraphCommentEditor> confirm) {
    if (workspaceFile == null || !(getView() instanceof FlowGraphViewData)) {
      return;
    }
    var block = views.selectedBlock();
    if (block == null) {
      CMessageBox.showInformation(this, "Select one basic block to edit its comments.");
      return;
    }
    var editor = new GraphCommentEditor(block, preferred);
    if (!confirm.test(editor) || getView() == null || !editor.applyChanges()) {
      return;
    }
    for (var side : ESide.values()) {
      var raw = block.getRawNode(side);
      if (raw == null) {
        continue;
      }
      if (raw.hasChangedComments()) {
        editedBlocks.add(raw);
      } else {
        editedBlocks.remove(raw);
      }
    }
    refreshSaveAction();
    views.refreshComments(block, currentMatch());
  }

  @Override
  public boolean hasChanged() {
    return pending != null || !editedBlocks.isEmpty();
  }

  @Override
  protected boolean saveChanges() {
    if (!hasChanged()) {
      return true;
    }
    if (needsDestination() && !saveViewAs()) {
      return false;
    }
    try {
      saveEdits();
      return true;
    } catch (SQLException failure) {
      CMessageBox.showError(this, "Could not save changes: " + failure.getMessage());
      return false;
    }
  }

  private boolean needsDestination() {
    return pending != null
        && getDiff().isFunctionDiff()
        && !workspace.getDiffList().contains(getDiff());
  }

  void saveEdits() throws SQLException {
    SwingGraphView.requireEdt();
    if (getView() == null
        || workspaceFile == null
        || !workspaceFile.equals(workspace.getWorkspaceFile())) {
      throw new SQLException("The original workspace is no longer open.");
    }
    if (pending != null) {
      if (!ownsMatch() || needsDestination() || !getDiff().getMatchesDatabase().isFile()) {
        throw new SQLException("The original function pair is no longer available.");
      }
      var original = owner;
      var edits = pending;
      var diff = getDiff();
      var file = diff.getMatchesDatabase();
      FunctionMatchData saved;
      try {
        saved =
            saveOnWorker(
                "Saving block matches...",
                () -> {
                  try (var db = new MatchesDatabase(file)) {
                    return db.saveEditedMatch(diff.getMetadata(), original, edits);
                  }
                });
      } catch (InterruptedException error) {
        Thread.currentThread().interrupt();
        throw new SQLException(
            "Saving interrupted. Check the stored matches before retrying.", error);
      } catch (ExecutionException error) {
        throw new SQLException(error.getCause().getMessage(), error.getCause());
      }
      if (!ownsMatch() || getDiff() != diff || owner != original || pending != edits) {
        throw new SQLException(
            "The view changed while saving. Reopen it to check the stored matches.");
      }
      publishSavedMatch(saved);
      refreshSaveAction();
      TabPanelManager.refreshTab(this);
    }
    // The workspace owns comments separately. Preserve them for retry if that write fails.
    if (!editedBlocks.isEmpty()) {
      var metadata = getDiff().getDiffMetaData();
      CommentsWriter.writeComments(
          workspace,
          metadata.getImageHash(ESide.PRIMARY),
          metadata.getImageHash(ESide.SECONDARY),
          getView());
      editedBlocks.clear();
      refreshSaveAction();
    }
  }

  private void publishSavedMatch(FunctionMatchData saved) {
    var matches = getDiff().getMatches();
    var function = getDiff().getFunction(owner.getIAddress(ESide.PRIMARY), ESide.PRIMARY);
    boolean wasChanged = function.isChanged();
    int blocks = pending.getSizeOfMatchedBasicBlocks() - owner.getSizeOfMatchedBasicBlocks();
    int jumps = pending.getSizeOfMatchedJumps() - owner.getSizeOfMatchedJumps();
    int instructions =
        pending.getSizeOfMatchedInstructions() - owner.getSizeOfMatchedInstructions();
    owner.replaceBasicBlockMatches(saved);
    pending = null;
    matches.setSizeOfMatchedBasicBlocks(matches.getSizeOfMatchedBasicBlocks() + blocks);
    matches.setSizeOfMatchedJumps(matches.getSizeOfMatchedJumps() + jumps);
    matches.setSizeOfMatchedInstructions(matches.getSizeOfMatchedInstructions() + instructions);
    if (wasChanged != function.isChanged()) {
      matches.setSizeOfChangedFunctions(
          matches.getSizeOfChangedFunctions() + (wasChanged ? -1 : 1));
    }
  }

  @Override
  public void setTabActive(boolean active) {
    views.setTabActive(active);
    updateDebugGraph(active);
  }

  private void updateDebugGraph(boolean active) {
    var config = BinDiffConfig.getInstance().getDebugSettings();
    if (!active
        || !config.getShowSuperGraph()
        || getView() == null
        || workspace.getWindow() == null) {
      closeDebugGraph();
      return;
    }
    if (debugWindow == null) {
      debugGraph = new SuperGraphPanel();
      debugWindow = new JDialog(workspace.getWindow(), "Super Graph: " + getTitle(), false);
      debugWindow.setContentPane(debugGraph);
      debugWindow.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
      debugWindow.addWindowListener(
          new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
              config.setShowSuperGraph(false);
              closeDebugGraph();
            }
          });
      debugWindow.pack();
      debugWindow.setLocationRelativeTo(workspace.getWindow());
      debugGraph.showGraph(views.view(EGraph.SUPER_GRAPH).canvas.getGraph());
      debugWindow.setVisible(true);
    }
  }

  private void closeDebugGraph() {
    if (debugWindow != null) {
      debugGraph.detach();
      debugWindow.dispose();
      debugGraph = null;
      debugWindow = null;
    }
  }

  private void chooseNodeColor(Predicate<IViewNode<?>> target) {
    Color color =
        CColorChooser.showDialog(
            this, "Color Nodes", Color.WHITE, recentColors.toArray(new Color[0]));
    if (color != null && getView() != null) {
      recentColors.add(color);
      views.colorNodes(target, color);
    }
  }

  private void selectByCriteria() {
    if (criteria == null) {
      criteria = new CriteriaDialog(workspace.getWindow(), views.selectionCriteria());
    }
    var predicate = criteria.requestSelection();
    if (predicate != null && getView() != null) {
      views.selectByCriteria(predicate);
    }
  }

  @Override
  public void dispose() {
    closeDebugGraph();
    if (getView() != null) {
      modes.dispose();
    }
    if (criteria != null) {
      criteria.delete();
      criteria.dispose();
      criteria = null;
    }
    editedBlocks.clear();
    pending = null;
    owner = null;
    saveComments.setEnabled(false);
    super.dispose();
  }

  private boolean hasGraph(EGraph role) {
    return views.view(role).canvas.getGraph().getNodes().size() > 0;
  }

  private JMenuItem addPrint(JMenu menu, EGraph role, String title, char mnemonic) {
    var item =
        GuiUtils.buildMenuItem(
            title,
            mnemonic,
            event -> {
              views.finishAnimation();
              var graph = views.view(role);
              try {
                new PrintGraphPreviewDialog(
                    workspace.getWindow(),
                    graph.image(false),
                    graph.hasViewport() ? graph.image(true) : null);
              } catch (IOException failure) {
                CMessageBox.showError(workspace.getWindow(), failure.getMessage());
              }
            });
    return menu.add(item);
  }

  private void exportImages() {
    views.finishAnimation();
    var dialog =
        new ExportViewDialog(
            workspace.getWindow(),
            "Export View as Image",
            "",
            getDiff().getMatchesDatabase().getAbsoluteFile().getParentFile(),
            getTitle());
    boolean primary = hasGraph(EGraph.PRIMARY_GRAPH);
    boolean secondary = hasGraph(EGraph.SECONDARY_GRAPH);
    dialog.setAvailableSides(primary, secondary);
    dialog.setVisible(true);
    if (!dialog.isOkPressed() || getView() == null) {
      return;
    }
    try {
      boolean region = dialog.isCapturePart();
      var images = new LinkedHashMap<Path, GraphImage>();
      if (primary) {
        images.put(
            dialog.getPrimaryImageFile().toPath(), views.view(EGraph.PRIMARY_GRAPH).image(region));
      }
      if (secondary) {
        images.put(
            dialog.getSecondaryImageFile().toPath(),
            views.view(EGraph.SECONDARY_GRAPH).image(region));
      }
      images.put(
          dialog.getCombinedImageFile().toPath(), views.view(EGraph.COMBINED_GRAPH).image(region));
      GraphImage.writeAll(images, dialog.getImageFormat());
    } catch (IOException failure) {
      CMessageBox.showError(
          workspace.getWindow(), "Couldn't export graph images: " + failure.getMessage());
    }
  }

  @Override
  public Icon getIcon() {
    return isFunctionDiffTab() && currentMatch() != null
        ? FunctionDiffIcon.get(workspace, (FlowGraphViewData) getView(), currentMatch())
        : super.getIcon();
  }

  @Override
  public SwingGraphViews getController() {
    return views;
  }

  @Override
  public JMenuBar getMenuBar() {
    return menus;
  }
}
