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

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.backgroundrendering.GraphTitlePainter;
import com.google.security.zynamics.bindiff.graph.nodes.SuperViewNode;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.gui.components.treesearchfield.ITreeSearchFieldListener;
import com.google.security.zynamics.bindiff.gui.components.treesearchfield.TreeSearchFieldCombo;
import com.google.security.zynamics.bindiff.gui.dialogs.graphnodetreeoptionsdialog.GraphNodeTreeOptionsDialog.Options;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.IntStream;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Selection for the fixed node order of one tab, including unmatched nodes on either side. */
final class SwingGraphSelection {
  private final Map<EGraph, Pane> panes = new EnumMap<>(EGraph.class);
  private final List<Map<EGraph, BitSet>> history = new ArrayList<>();
  private final boolean calls;
  private BiConsumer<EGraph, IViewNode<?>> navigate;
  private int cursor = -1;
  private boolean updating;

  SwingGraphSelection(
      List<SuperViewNode> nodes,
      Function<EGraph, SwingGraphView> views,
      boolean calls,
      Consumer<EGraph> selected,
      IntConsumer restore) {
    this.calls = calls;
    for (var role : List.of(EGraph.PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH, EGraph.COMBINED_GRAPH)) {
      var pane = new Pane(role, views.apply(role), selected);
      pane.list.setFixedCellHeight(pane.list.getFontMetrics(pane.list.getFont()).getHeight() + 2);
      pane.list.addListSelectionListener(
          event -> {
            if (!updating && !event.getValueIsAdjusting()) {
              for (int i = 0; i < pane.rows.length; i++) {
                pane.select(pane.rows[i], pane.list.isSelectedIndex(i));
              }
              selected.accept(role);
            }
          });
      pane.snapshots.addTreeSelectionListener(
          event -> {
            if (!updating) {
              int index = pane.snapshots.snapshotIndex();
              if (index >= 0) {
                restore.accept(index);
              }
            }
          });
      panes.put(role, pane);
    }
    replaceNodes(nodes, views, false);
  }

  void replaceNodes(
      List<SuperViewNode> nodes, Function<EGraph, SwingGraphView> views, boolean linked) {
    updating = true;
    try {
      panes.forEach(
          (role, pane) -> {
            var previous = List.copyOf(pane.nodes);
            pane.graph = views.apply(role);
            pane.nodes.clear();
            pane.highlighted.clear();
            pane.rows = new int[0];
            pane.list.setListData(new String[0]);
            for (var shared : nodes) {
              var pair = shared.getCombinedNode();
              IViewNode<?> node =
                  role == EGraph.COMBINED_GRAPH
                      ? pair
                      : pair.getRawNode(
                          role == EGraph.PRIMARY_GRAPH ? ESide.PRIMARY : ESide.SECONDARY);
              if (node != null) {
                pane.nodes.add(new GraphSidebarNode(pair, node));
              }
            }
            if (!previous.isEmpty()) {
              var indices = new EnumMap<ESide, Map<IAddress, Integer>>(ESide.class);
              for (var side : ESide.values()) {
                var byAddress = new HashMap<IAddress, Integer>();
                for (int i = 0; i < pane.nodes.size(); i++) {
                  var address = pane.nodes.get(i).getAddress(side);
                  if (address != null) {
                    byAddress.put(address, i);
                  }
                }
                indices.put(side, byAddress);
              }
              for (var state : history) {
                state.put(role, remap(state.get(role), previous, indices));
              }
              if (pane.within != null) {
                pane.within = remap(pane.within, previous, indices);
              }
            }
            pane.refresh(pane.selected());
          });
    } finally {
      updating = false;
    }
    if (!history.isEmpty()) {
      if (linked) {
        relink(true);
      } else {
        rebuildHistory();
      }
    }
    record();
  }

  // Rows are not stable across match edits. A split projects to both halves; a join
  // selects the new row if either member was selected, never by opposite-side address.
  private static BitSet remap(
      BitSet old, List<GraphSidebarNode> previous, Map<ESide, Map<IAddress, Integer>> indices) {
    var result = new BitSet();
    for (var side : ESide.values()) {
      var byAddress = indices.get(side);
      for (int i = old.nextSetBit(0); i >= 0; i = old.nextSetBit(i + 1)) {
        var index = byAddress.get(previous.get(i).getAddress(side));
        if (index != null) {
          result.set(index);
        }
      }
    }
    return result;
  }

  void editOptions(EGraph role, Predicate<Options> edit) {
    var pane = panes.get(role);
    if (pane == null) {
      return;
    }
    var options =
        pane.options != null ? pane.options : new Options(calls, role == EGraph.COMBINED_GRAPH);
    if (edit.test(options) && panes.containsKey(role)) {
      pane.options = options;
      if (!options.getUseTemporaryResult()) {
        pane.within = null;
      }
      pane.refresh(pane.selected());
    }
  }

  void labelsChanged() {
    for (var pane : panes.values()) {
      if (!pane.query.isEmpty()) {
        pane.refresh(pane.selected());
      }
    }
  }

  void onNavigate(BiConsumer<EGraph, IViewNode<?>> callback) {
    navigate = callback;
  }

  void visibilityChanged(EGraph role) {
    var pane = panes.get(role);
    if (pane != null) {
      pane.list.repaint();
      pane.snapshots.visibilityChanged();
    }
    if (pane == null
        || pane.options == null
        || pane.refreshQueued
        || !pane.options.usesVisibility()) {
      return;
    }
    // A single command may hide many nodes. Rebuild only once when the event queue drains.
    pane.refreshQueued = true;
    SwingUtilities.invokeLater(
        () -> {
          pane.refreshQueued = false;
          if (panes.containsKey(role)) {
            pane.refresh(pane.selected());
          }
        });
  }

  private static Color functionBackground(EFunctionType type) {
    switch (type) {
      case NORMAL:
        return Colors.FUNCTION_TYPE_NORMAL;
      case IMPORTED:
        return Colors.FUNCTION_TYPE_IMPORTED;
      case LIBRARY:
        return Colors.FUNCTION_TYPE_LIBRARY;
      case THUNK:
        return Colors.FUNCTION_TYPE_THUNK;
      case MIXED:
        return Colors.TABLE_CELL_CHANGED_BACKGROUND;
      default:
        return Colors.FUNCTION_TYPE_UNKNOWN;
    }
  }

  JScrollPane nodes(EGraph role, ViewData data, Consumer<String> copy) {
    var pane = panes.get(role);
    var list = new JScrollPane(pane.list);
    var bar = new JPanel(new BorderLayout());
    bar.add(pane.filter, BorderLayout.CENTER);
    var actions = new JPanel(new GridLayout(1, 2));
    for (var button : List.of(pane.clear, pane.settings)) {
      button.setMargin(new Insets(0, 2, 0, 2));
      actions.add(button);
    }
    bar.add(actions, BorderLayout.EAST);
    var header = pane.header;
    header.setHorizontalAlignment(JToggleButton.LEADING);
    header.setBorderPainted(false);
    header.setContentAreaFilled(false);
    header.setMargin(new Insets(2, 4, 2, 4));
    header.setIcon(UIManager.getIcon("Tree.collapsedIcon"));
    header.setSelectedIcon(UIManager.getIcon("Tree.expandedIcon"));
    header.setSelected(true);
    header.setToolTipText(GraphTitlePainter.buildTitle(data, role));
    header.addActionListener(
        event -> {
          boolean expanded = header.isSelected();
          pane.list.setVisible(expanded);
          list.setViewportView(expanded ? pane.list : null);
        });
    var menu = new JPopupMenu();
    EFunctionType functionType = null;
    for (var side : ESide.values()) {
      if (role == EGraph.PRIMARY_GRAPH && side != ESide.PRIMARY
          || role == EGraph.SECONDARY_GRAPH && side != ESide.SECONDARY
          || data.getRawGraph(side) == null) {
        continue;
      }
      String prefix = "Copy ";
      if (role == EGraph.COMBINED_GRAPH) {
        prefix += side == ESide.PRIMARY ? "Primary " : "Secondary ";
      }
      if (menu.getComponentCount() > 0) {
        menu.addSeparator();
      }
      if (data instanceof FlowGraphViewData) {
        var type = ((FlowGraphViewData) data).getRawGraph(side).getFunctionType();
        functionType = functionType == null || functionType == type ? type : EFunctionType.MIXED;
        pane.copyItem(menu, prefix + "Function Address", data.getAddress(side).toHexString(), copy);
        pane.copyItem(
            menu, prefix + "Function Name", ((FlowGraphViewData) data).getFunctionName(side), copy);
      } else {
        var metadata = data.getDiff().getMetadata();
        pane.copyItem(menu, prefix + "Image Name", metadata.getImageName(side), copy);
        pane.copyItem(menu, prefix + "Image Hash", metadata.getImageHash(side), copy);
        pane.copyItem(menu, prefix + "IDB Name", metadata.getIdbName(side), copy);
      }
    }
    if (functionType != null) {
      header.setOpaque(true);
      header.setBackground(functionBackground(functionType));
      header.setForeground(Color.BLACK);
    }
    if (menu.getComponentCount() > 0) {
      header.setComponentPopupMenu(menu);
    }
    bar.add(header, BorderLayout.SOUTH);
    list.setColumnHeaderView(bar);
    return list;
  }

  JScrollPane history(EGraph role, Consumer<String> copy) {
    var tree = panes.get(role).snapshots;
    tree.onCopy(copy);
    var scroll = new JScrollPane(tree);
    scroll.setBorder(BorderFactory.createTitledBorder("Selection History"));
    return scroll;
  }

  private Map<EGraph, BitSet> currentSelection() {
    var state = new EnumMap<EGraph, BitSet>(EGraph.class);
    panes.forEach((role, pane) -> state.put(role, pane.selected()));
    return state;
  }

  // Record once after synchronization, not once per changed node or mirrored event.
  void record() {
    var state = currentSelection();
    boolean preview = updating;
    updating = true;
    try {
      if (cursor >= 0 && history.get(cursor).equals(state)) {
        showSelection(state, cursor);
        return;
      }
      if (preview) {
        // A history member click previews a change without replacing the redo branch.
        showSelection(state, -1);
        return;
      }
      history.subList(cursor + 1, history.size()).clear();
      history.add(state);
      if (history.size() > GraphSettings.MAX_SELECTION_UNDO_CACHE) {
        history.remove(0);
      }
      for (var role : panes.keySet()) {
        var pane = panes.get(role);
        pane.snapshots.truncate(cursor + 1);
        pane.snapshots.append(state.get(role));
      }
      cursor = history.size() - 1;
      showSelection(state, cursor);
    } finally {
      updating = preview;
    }
  }

  int position() {
    return cursor;
  }

  // Project the bounded history onto the linked model, preserving the cursor and redo
  // branch. Neighboring independent states may now represent the same selection.
  void relink(boolean combined) {
    var pairs = panes.get(EGraph.COMBINED_GRAPH).nodes;
    for (var state : history) {
      var both = state.get(EGraph.COMBINED_GRAPH);
      var left = state.get(EGraph.PRIMARY_GRAPH);
      var right = state.get(EGraph.SECONDARY_GRAPH);
      int p = 0;
      int s = 0;
      for (int i = 0; i < pairs.size(); i++) {
        var pair = pairs.get(i).pair;
        boolean primary = pair.getRawNode(ESide.PRIMARY) != null;
        boolean secondary = pair.getRawNode(ESide.SECONDARY) != null;
        boolean select =
            combined ? both.get(i) : primary && left.get(p) || secondary && right.get(s);
        both.set(i, select);
        if (primary) {
          left.set(p++, select);
        }
        if (secondary) {
          right.set(s++, select);
        }
      }
    }
    rebuildHistory();
  }

  private void rebuildHistory() {
    int write = 0;
    int position = 0;
    for (int read = 0; read < history.size(); read++) {
      var state = history.get(read);
      if (write == 0 || !state.equals(history.get(write - 1))) {
        history.set(write++, state);
      }
      if (read == cursor) {
        position = write - 1;
      }
    }
    history.subList(write, history.size()).clear();
    cursor = position;
    updating = true;
    try {
      panes.forEach(
          (role, pane) -> {
            pane.snapshots.clearSnapshots();
            for (var state : history) {
              pane.snapshots.append(state.get(role));
            }
          });
      var live = currentSelection();
      showSelection(live, history.get(cursor).equals(live) ? cursor : -1);
    } finally {
      updating = false;
    }
  }

  boolean restore(int index) {
    if (index < 0 || index >= history.size()) {
      return false;
    }
    updating = true;
    try {
      cursor = index;
      var state = history.get(cursor);
      for (var role : panes.keySet()) {
        var pane = panes.get(role);
        var bits = state.get(role);
        for (int i = 0; i < pane.nodes.size(); i++) {
          pane.select(i, bits.get(i));
        }
      }
      showSelection(state, cursor);
      return true;
    } finally {
      updating = false;
    }
  }

  void close() {
    updating = true;
    for (var pane : panes.values()) {
      pane.list.removeMouseListener(pane);
      pane.header.setComponentPopupMenu(null);
      pane.header.setEnabled(false);
      pane.list.getInputMap().remove(KeyStroke.getKeyStroke("ENTER"));
      pane.list.getActionMap().remove("focusNode");
      pane.list.setToolTipText(null);
      pane.filter.removeListener(pane);
      pane.filter.dispose();
      pane.highlighted.stream()
          .forEach(i -> pane.graph.highlightSidebar(pane.nodes.get(i).node, false));
      pane.highlighted.clear();
      pane.rows = new int[0];
      pane.list.setListData(new String[0]);
      pane.nodes.clear();
      pane.settings.setEnabled(false);
      pane.clear.setEnabled(false);
      pane.snapshots.clearSnapshots();
      pane.snapshots.onCopy(null);
    }
    history.clear();
    navigate = null;
    panes.clear();
  }

  private void showSelection(Map<EGraph, BitSet> state, int index) {
    for (var role : panes.keySet()) {
      var pane = panes.get(role);
      if (pane.options != null && pane.options.usesSelection()) {
        pane.refresh(state.get(role));
      } else {
        pane.showSelection(state.get(role));
      }
      pane.snapshots.selectSnapshot(index, state.get(role));
    }
  }

  private final class Pane extends MouseAdapter implements ITreeSearchFieldListener {
    final List<GraphSidebarNode> nodes = new ArrayList<>();
    final JList<String> list =
        new JList<String>() {
          @Override
          protected void processMouseEvent(MouseEvent event) {
            if (event.getID() == MouseEvent.MOUSE_PRESSED
                && SwingUtilities.isLeftMouseButton(event)) {
              int index = rowAt(event);
              if (index < 0) {
                // The default list UI selects the closest row even below the last item.
                return;
              }
              if (isEnabled()
                  && !event.isShiftDown()
                  && !event.isControlDown()
                  && !event.isMetaDown()
                  && !event.isAltDown()
                  && isSelectedIndex(index)) {
                requestFocusInWindow();
                clearSelection();
                return;
              }
            }
            super.processMouseEvent(event);
          }

          @Override
          public String getToolTipText(MouseEvent event) {
            int index = rowAt(event);
            return index < 0 ? null : nodes.get(rows[index]).status();
          }
        };
    final TreeSearchFieldCombo filter = new TreeSearchFieldCombo();
    private final JTextField editor = (JTextField) filter.getEditor().getEditorComponent();
    private final Color editorBackground = editor.getBackground();
    final JButton clear = new JButton(ResourceUtils.getImageIcon("data/buttonicons/clear.png"));
    final GraphSelectionHistoryTree snapshots;

    // Row positions map back to the model indices used by selection history.
    private int[] rows = new int[0];
    private SwingGraphView graph;
    private final JButton settings =
        new JButton(ResourceUtils.getImageIcon("data/buttonicons/options.png"));
    private Options options;
    private String query = "";
    private BitSet within;
    private BitSet highlighted = new BitSet();
    private boolean invalidQuery;
    private boolean refreshQueued;
    private final JToggleButton header = new JToggleButton();

    Pane(EGraph role, SwingGraphView graph, Consumer<EGraph> selected) {
      this.graph = graph;
      Consumer<Runnable> preview =
          change -> {
            updating = true;
            try {
              change.run();
              selected.accept(role);
            } finally {
              updating = false;
            }
          };
      snapshots =
          new GraphSelectionHistoryTree(
              role,
              calls,
              nodes,
              (menu, entry) -> this.graph.populateNodeMenu(menu, entry.node),
              entry -> preview.accept(() -> entry.node.setSelected(!entry.isSelected())),
              () -> preview.accept(() -> selected().stream().forEach(i -> select(i, false))));
      list.addMouseListener(this);
      list.setToolTipText("");
      list.setCellRenderer(
          new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                JList<?> owner, Object value, int index, boolean selected, boolean focus) {
              var label =
                  (JLabel) super.getListCellRendererComponent(owner, value, index, selected, focus);
              if (index >= 0 && index < rows.length) {
                var entry = nodes.get(rows[index]);
                label.setIcon(entry.icon());
                if (calls && !selected) {
                  label.setBackground(functionBackground(entry.getFunctionType()));
                  label.setForeground(Color.BLACK);
                }
                label.setFont(
                    entry.isSelected() ? owner.getFont().deriveFont(Font.BOLD) : owner.getFont());
                if (!selected && !entry.isVisible()) {
                  label.setForeground(Color.GRAY);
                }
              }
              return label;
            }
          });
      list.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "focusNode");
      list.getActionMap()
          .put(
              "focusNode",
              new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent event) {
                  int index = list.getLeadSelectionIndex();
                  if (navigate != null
                      && index >= 0
                      && index < rows.length
                      && list.isSelectedIndex(index)) {
                    navigate.accept(role, nodes.get(rows[index]).node);
                  }
                }
              });
      filter.addListener(this);
      clear.setToolTipText("Clear node filter");
      clear.addActionListener(
          event -> {
            if (options != null) {
              options.resetFilters();
            }
            if (query.isEmpty()) {
              refresh(selected());
            } else {
              filter.clear();
            }
          });
      settings.setToolTipText("Node search, filter and sort options");
      settings.addActionListener(
          event -> {
            String title =
                role == EGraph.PRIMARY_GRAPH
                    ? "Primary"
                    : role == EGraph.SECONDARY_GRAPH ? "Secondary" : "Combined";
            editOptions(
                role,
                controls ->
                    controls.edit(SwingUtilities.getWindowAncestor(list), title + " Tree Options"));
          });
    }

    @Override
    public void mousePressed(MouseEvent event) {
      showPopup(event);
    }

    @Override
    public void mouseReleased(MouseEvent event) {
      showPopup(event);
    }

    private void showPopup(MouseEvent event) {
      if (!event.isPopupTrigger()) {
        return;
      }
      int index = rowAt(event);
      if (index < 0) {
        return;
      }
      var menu = new JPopupMenu();
      if (graph.populateNodeMenu(menu, nodes.get(rows[index]).node)) {
        event.consume();
        if (list.isShowing()) {
          menu.show(list, event.getX(), event.getY());
        }
      }
    }

    private int rowAt(MouseEvent event) {
      int index = list.locationToIndex(event.getPoint());
      // locationToIndex returns the closest row even when clicking below the list.
      return index >= 0
              && index < rows.length
              && list.getCellBounds(index, index).contains(event.getPoint())
          ? index
          : -1;
    }

    private void copyItem(JPopupMenu menu, String title, String value, Consumer<String> copy) {
      var item = menu.add(title);
      item.setEnabled(value != null && !value.isEmpty());
      item.addActionListener(
          event -> {
            if (header.getComponentPopupMenu() == menu) {
              copy.accept(value);
            }
          });
    }

    @Override
    public void searchChanged(String text) {
      if (text.isEmpty() || options == null || !options.getUseTemporaryResult()) {
        within = null;
      } else if (!query.isEmpty() && !invalidQuery) {
        within = new BitSet();
        for (int row : rows) {
          within.set(row);
        }
      }
      query = text;
      refresh(selected());
    }

    private boolean matches(GraphSidebarNode entry, Matcher matcher, ESide side) {
      var raw = entry.pair.getRawNode(side);
      if (raw == null || entry.node != entry.pair && entry.node != raw) {
        return false;
      }
      int column =
          side == ESide.SECONDARY
                  && entry.node == entry.pair
                  && entry.pair.getRawNode(ESide.PRIMARY) != null
              ? 1
              : 0;
      var label = graph.node(entry.node).getLabels().getItem(column).getText();
      // Flow labels start with the function address. The row itself names the block.
      return contains(matcher, label)
          || raw instanceof RawBasicBlock && contains(matcher, raw.getAddress().toHexString());
    }

    private boolean contains(Matcher matcher, String text) {
      matcher.reset(text);
      while (matcher.find()) {
        if (matcher.start() != matcher.end()) {
          return true;
        }
      }
      return false;
    }

    private int[] matchingRows() {
      var indices = IntStream.range(0, nodes.size());
      String error = null;
      if (!query.isEmpty()) {
        try {
          int flags = options != null && options.getRegEx() ? Pattern.MULTILINE : Pattern.LITERAL;
          if (options == null || !options.getCaseSensitive()) {
            flags |= Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
          }
          var matcher = Pattern.compile(query, flags).matcher("");
          boolean primary = options == null || options.getPrimarySide();
          boolean secondary = options == null || options.getSecondarySide();
          indices =
              indices.filter(
                  i ->
                      (within == null || within.get(i))
                          && (primary && matches(nodes.get(i), matcher, ESide.PRIMARY)
                              || secondary && matches(nodes.get(i), matcher, ESide.SECONDARY)));
        } catch (PatternSyntaxException invalid) {
          error = invalid.getDescription();
          indices = IntStream.empty();
        }
      }
      if (options != null) {
        if (options.hasFilters()) {
          var criteria = options.nodeFilter();
          indices = indices.filter(i -> criteria.test(nodes.get(i)));
        }
        var order = options.comparator();
        if (order != null) {
          indices =
              indices
                  .boxed()
                  .sorted((a, b) -> order.compare(nodes.get(a), nodes.get(b)))
                  .mapToInt(Integer::intValue);
        }
      }
      invalidQuery = error != null;
      editor.setToolTipText(
          invalidQuery
              ? "Invalid regular expression: " + error
              : "Filter nodes by text or address");
      editor.setBackground(invalidQuery ? Colors.GRAY224 : editorBackground);
      return indices.toArray();
    }

    void refresh(BitSet state) {
      var next = matchingRows();
      boolean previous = updating;
      updating = true;
      try {
        if (!Arrays.equals(next, rows)) {
          rows = next;
          list.setListData(
              Arrays.stream(rows).mapToObj(i -> nodes.get(i).name).toArray(String[]::new));
        }
        header.setText(
            (calls ? "Functions" : "Basic Blocks")
                + " ("
                + rows.length
                + " / "
                + nodes.size()
                + ")");
        clear.setEnabled(!query.isEmpty() || options != null && options.hasFilters());
        showSelection(state);
        var hits = new BitSet();
        if (!query.isEmpty() && options != null && options.getHighlightGraphNodes()) {
          for (int row : rows) {
            hits.set(row);
          }
        }
        // Only restyle nodes entering or leaving this pane's results.
        highlighted.xor(hits);
        highlighted.stream().forEach(i -> graph.highlightSidebar(nodes.get(i).node, hits.get(i)));
        highlighted = hits;
      } finally {
        updating = previous;
      }
    }

    void showSelection(BitSet state) {
      int[] indices =
          options == null && rows.length == nodes.size()
              ? state.stream().toArray()
              : IntStream.range(0, rows.length).filter(i -> state.get(rows[i])).toArray();
      // Mirroring an unchanged list would move the anchor to the last selected row.
      if (!Arrays.equals(list.getSelectedIndices(), indices)) {
        list.setSelectedIndices(indices);
      }
      list.repaint();
    }

    void select(int index, boolean selected) {
      var node = nodes.get(index).node;
      if (node.isSelected() != selected) {
        node.setSelected(selected);
      }
    }

    BitSet selected() {
      var bits = new BitSet();
      for (int i = 0; i < nodes.size(); i++) {
        if (nodes.get(i).isSelected()) {
          bits.set(i);
        }
      }
      return bits;
    }
  }
}
