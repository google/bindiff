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

import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.Icon;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeWillExpandListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

/** Newest-first view of one pane's bounded selection history. */
final class GraphSelectionHistoryTree extends JTree {
  private static final long serialVersionUID = 1L;
  private static final Map<String, Icon> ICONS = new HashMap<>();

  private static final class Snapshot extends DefaultMutableTreeNode {
    private static final long serialVersionUID = 1L;
    final BitSet members;

    Snapshot(BitSet members, String name) {
      super(name, !members.isEmpty());
      this.members = members;
    }
  }

  private final DefaultMutableTreeNode root = new DefaultMutableTreeNode();
  private final DefaultTreeModel snapshots = new DefaultTreeModel(root, true);
  private final EGraph role;
  private final boolean calls;
  private final List<GraphSidebarNode> nodes;
  private final BiConsumer<JPopupMenu, GraphSidebarNode> nodeMenu;
  private final Runnable deselectGroup;
  private Consumer<String> copy;
  private BitSet selected = new BitSet();
  private BitSet hidden;
  private final BitSet remaining = new BitSet();

  GraphSelectionHistoryTree(
      EGraph role,
      boolean calls,
      List<GraphSidebarNode> nodes,
      BiConsumer<JPopupMenu, GraphSidebarNode> nodeMenu,
      Consumer<GraphSidebarNode> toggle,
      Runnable deselectGroup) {
    super((DefaultTreeModel) null);
    this.role = role;
    this.calls = calls;
    this.nodes = nodes;
    this.nodeMenu = nodeMenu;
    this.deselectGroup = deselectGroup;
    setModel(snapshots);
    setRootVisible(false);
    setShowsRootHandles(true);
    setCellRenderer(
        new DefaultTreeCellRenderer() {
          @Override
          public Component getTreeCellRendererComponent(
              JTree tree,
              Object value,
              boolean selected,
              boolean expanded,
              boolean leaf,
              int row,
              boolean focus) {
            var part = (DefaultMutableTreeNode) value;
            var label = part.getUserObject();
            if (label instanceof GraphSidebarNode) {
              label = ((GraphSidebarNode) label).name;
            }
            super.getTreeCellRendererComponent(tree, label, selected, expanded, leaf, row, focus);
            if (part instanceof Snapshot) {
              var state = folderState(((Snapshot) part).members);
              setIcon(
                  ICONS.computeIfAbsent(
                      state,
                      key ->
                          ResourceUtils.getImageIcon(
                              "data/selectionicons/graph-selection-folder-" + key + ".png")));
            } else if (part.getUserObject() instanceof GraphSidebarNode) {
              setIcon(((GraphSidebarNode) part.getUserObject()).icon());
            }
            return this;
          }
        });
    getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
    // A large saved selection costs only a bit set until the user inspects its members.
    addTreeWillExpandListener(
        new TreeWillExpandListener() {
          @Override
          public void treeWillExpand(TreeExpansionEvent event) {
            var part = event.getPath().getLastPathComponent();
            if (part instanceof Snapshot) {
              var group = (Snapshot) part;
              if (group.getParent() == root && group.getChildCount() == 0) {
                group.members.stream()
                    .forEach(
                        index -> group.add(new DefaultMutableTreeNode(nodes.get(index), false)));
              }
            }
          }

          @Override
          public void treeWillCollapse(TreeExpansionEvent event) {}
        });
    addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent event) {
            if (event.getClickCount() != 1 || !SwingUtilities.isLeftMouseButton(event)) {
              return;
            }
            var path = getPathForLocation(event.getX(), event.getY());
            if (path != null) {
              var node = (DefaultMutableTreeNode) path.getLastPathComponent();
              if (node.getUserObject() instanceof GraphSidebarNode) {
                toggle.accept((GraphSidebarNode) node.getUserObject());
              }
            }
          }

          @Override
          public void mousePressed(MouseEvent event) {
            showPopup(event);
          }

          @Override
          public void mouseReleased(MouseEvent event) {
            showPopup(event);
          }
        });
  }

  @Override
  protected void processMouseEvent(MouseEvent event) {
    // Compare before the tree UI restores a newly clicked snapshot.
    if (event.getID() == MouseEvent.MOUSE_PRESSED
        && event.getClickCount() == 1
        && SwingUtilities.isLeftMouseButton(event)
        && !selected.isEmpty()) {
      var path = getPathForLocation(event.getX(), event.getY());
      if (path != null
          && path.getLastPathComponent() instanceof Snapshot
          && selected.equals(((Snapshot) path.getLastPathComponent()).members)) {
        deselectGroup.run();
        event.consume();
        return;
      }
    }
    super.processMouseEvent(event);
  }

  void onCopy(Consumer<String> copy) {
    this.copy = copy;
  }

  void clearSnapshots() {
    selected = new BitSet();
    hidden = null;
    root.removeAllChildren();
    snapshots.reload();
  }

  void truncate(int keep) {
    while (root.getChildCount() > keep) {
      snapshots.removeNodeFromParent((Snapshot) root.getChildAt(0));
    }
  }

  void append(BitSet members) {
    int count = members.cardinality();
    String label = count == 1 ? nodes.get(members.nextSetBit(0)).name : count + " nodes";
    snapshots.insertNodeInto(new Snapshot(members, label), root, 0);
    if (root.getChildCount() > GraphSettings.MAX_SELECTION_UNDO_CACHE) {
      snapshots.removeNodeFromParent((Snapshot) root.getLastChild());
    }
  }

  int snapshotIndex() {
    var selected = getLastSelectedPathComponent();
    if (!(selected instanceof Snapshot) || ((Snapshot) selected).getParent() != root) {
      return -1;
    }
    return root.getChildCount() - 1 - root.getIndex((Snapshot) selected);
  }

  void selectSnapshot(int index, BitSet selection) {
    selected = selection;
    repaint();
    if (index < 0) {
      clearSelection();
      return;
    }
    var group = root.getChildAt(root.getChildCount() - 1 - index);
    var path = new TreePath(root).pathByAddingChild(group);
    setSelectionPath(path);
    scrollPathToVisible(path);
  }

  void visibilityChanged() {
    hidden = null;
    repaint();
  }

  private String folderState(BitSet members) {
    if (members.isEmpty()) {
      return "empty";
    }
    // Visibility notifications arrive in batches. Compute once on the next paint.
    if (hidden == null) {
      hidden = new BitSet(nodes.size());
      for (int i = 0; i < nodes.size(); i++) {
        if (!nodes.get(i).isVisible()) {
          hidden.set(i);
        }
      }
    }
    boolean partlyHidden = members.intersects(hidden);
    if (partlyHidden && containsAll(hidden, members)) {
      return "all-unselected-gray";
    }
    String shade = partlyHidden ? "-halfgray" : "";
    if (!members.intersects(selected)) {
      return "all-unselected" + shade;
    }
    return containsAll(selected, members) ? "open" : "some-unselected" + shade;
  }

  private boolean containsAll(BitSet state, BitSet members) {
    // Reuse scratch space on the event thread rather than cloning each group on every repaint.
    remaining.clear();
    remaining.or(members);
    remaining.andNot(state);
    return remaining.isEmpty();
  }

  private void showPopup(MouseEvent event) {
    if (!event.isPopupTrigger()) {
      return;
    }
    var menu = menuFor(getPathForLocation(event.getX(), event.getY()));
    if (menu.getComponentCount() > 0 && isShowing()) {
      menu.show(this, event.getX(), event.getY());
      event.consume();
    }
  }

  JPopupMenu menuFor(TreePath path) {
    var menu = new JPopupMenu();
    if (path == null) {
      return menu;
    }
    var part = (DefaultMutableTreeNode) path.getLastPathComponent();
    if (part.getRoot() != root) {
      return menu;
    }
    if (part instanceof Snapshot) {
      var group = (Snapshot) part;
      if (copy != null && !group.members.isEmpty()) {
        if (role != EGraph.SECONDARY_GRAPH) {
          addCopyItems(menu, group, ESide.PRIMARY);
        }
        if (role != EGraph.PRIMARY_GRAPH) {
          addCopyItems(menu, group, ESide.SECONDARY);
        }
      }
    } else if (part.getUserObject() instanceof GraphSidebarNode) {
      nodeMenu.accept(menu, (GraphSidebarNode) part.getUserObject());
    }
    return menu;
  }

  private void addCopyItems(JPopupMenu menu, Snapshot group, ESide side) {
    String prefix = "Copy ";
    if (role == EGraph.COMBINED_GRAPH) {
      prefix += side == ESide.PRIMARY ? "Primary " : "Secondary ";
    }
    menu.add(prefix + (calls ? "Function Addresses" : "Basic Block Addresses"))
        .addActionListener(event -> copyMembers(group, side, false));
    if (calls) {
      menu.add(prefix + "Function Names")
          .addActionListener(event -> copyMembers(group, side, true));
    }
  }

  private void copyMembers(Snapshot group, ESide side, boolean names) {
    // A graph edit may have replaced this pane's rows while the popup was open.
    if (group.getParent() != root || copy == null) {
      return;
    }
    var text = new StringBuilder();
    for (int i = group.members.nextSetBit(0); i >= 0; i = group.members.nextSetBit(i + 1)) {
      var raw = nodes.get(i).pair.getRawNode(side);
      if (raw != null) {
        text.append(names ? ((RawFunction) raw).getName() : raw.getAddress().toHexString())
            .append('\n');
      }
    }
    if (text.length() != 0) {
      copy.accept(text.toString());
    }
  }
}
