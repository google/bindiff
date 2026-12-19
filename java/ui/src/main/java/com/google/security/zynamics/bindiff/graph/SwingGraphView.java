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

import com.google.common.html.HtmlEscapers;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.backgroundrendering.GraphTitlePainter;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SingleViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SuperViewNode;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.zylib.gui.zygraph.edges.CBend;
import com.google.security.zynamics.zylib.gui.zygraph.edges.CViewEdge;
import com.google.security.zynamics.zylib.gui.zygraph.edges.IBendListener;
import com.google.security.zynamics.zylib.gui.zygraph.edges.IViewEdge;
import com.google.security.zynamics.zylib.gui.zygraph.edges.ViewEdgeListenerAdapter;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNodeListener;
import com.google.security.zynamics.zylib.types.graphs.IDirectedGraph;
import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.GraphImage;
import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.ImageFormat;
import com.yworks.yfiles.geometry.InsetsD;
import com.yworks.yfiles.geometry.PointD;
import com.yworks.yfiles.geometry.RectD;
import com.yworks.yfiles.graph.FilteredGraphWrapper;
import com.yworks.yfiles.graph.Graph;
import com.yworks.yfiles.graph.GraphItemTypes;
import com.yworks.yfiles.graph.IBend;
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.graph.ILabel;
import com.yworks.yfiles.graph.IModelItem;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.graph.labelmodels.ExteriorNodeLabelModel;
import com.yworks.yfiles.graph.labelmodels.FreeNodeLabelModel;
import com.yworks.yfiles.graph.styles.Arrow;
import com.yworks.yfiles.graph.styles.ArrowType;
import com.yworks.yfiles.graph.styles.LabelShape;
import com.yworks.yfiles.graph.styles.LabelStyle;
import com.yworks.yfiles.graph.styles.PolylineEdgeStyle;
import com.yworks.yfiles.graph.styles.ShapeNodeShape;
import com.yworks.yfiles.graph.styles.ShapeNodeStyle;
import com.yworks.yfiles.utils.IEventListener;
import com.yworks.yfiles.utils.ItemEventArgs;
import com.yworks.yfiles.view.ContextConfigurator;
import com.yworks.yfiles.view.DashStyle;
import com.yworks.yfiles.view.GraphComponent;
import com.yworks.yfiles.view.GraphOverviewComponent;
import com.yworks.yfiles.view.GraphOverviewRenderer;
import com.yworks.yfiles.view.IBoundsProvider;
import com.yworks.yfiles.view.IGraphSelection;
import com.yworks.yfiles.view.IObjectRenderer;
import com.yworks.yfiles.view.IRenderContext;
import com.yworks.yfiles.view.IRenderTreeElement;
import com.yworks.yfiles.view.IVisibilityTestable;
import com.yworks.yfiles.view.IVisual;
import com.yworks.yfiles.view.IVisualCreator;
import com.yworks.yfiles.view.MouseWheelBehaviors;
import com.yworks.yfiles.view.Pen;
import com.yworks.yfiles.view.PointerEventArgs;
import com.yworks.yfiles.view.ViewportDescriptor;
import com.yworks.yfiles.view.ViewportLimitingMode;
import com.yworks.yfiles.view.input.IHitTestable;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

/** Projects one model into an independently selectable Swing graph. Owned by the EDT. */
final class SwingGraphView implements AutoCloseable {
  static final int COLUMN_GAP = 20;
  private static final int PAD_X = 8;
  private static final int PAD_Y = 4;
  private final Graph master;
  private final Map<IViewNode<?>, INode> nodes = new IdentityHashMap<>();
  private final Map<IViewEdge<?>, IEdge> edges = new IdentityHashMap<>();
  private final Map<IViewEdge<?>, EdgeBends> bends = new IdentityHashMap<>();
  private final List<ILabel> expansionCounts = new ArrayList<>();
  private final FilteredGraphWrapper visible;
  private final IGraphSelection selection;
  private final IEventListener<ItemEventArgs<IModelItem>> added = e -> select(e.getItem(), true);
  private final IEventListener<ItemEventArgs<IModelItem>> removed = e -> select(e.getItem(), false);
  private final ModelListener listener = new ModelListener();
  private final IEventListener<PointerEventArgs> wheelListener = this::wheel;
  final GraphComponent canvas;
  final GraphOverviewComponent overview;
  private Runnable nodeSelectionChanged;
  private Runnable nodeVisibilityChanged;
  private final Set<IViewNode<?>> searchHits = Collections.newSetFromMap(new IdentityHashMap<>());
  private final Set<IViewNode<?>> sidebarHits = Collections.newSetFromMap(new IdentityHashMap<>());
  private Consumer<IViewNode<?>> nodeDoubleClicked;
  private Consumer<Set<IViewNode<?>>> expandNeighbors;
  private BiConsumer<JPopupMenu, IViewNode<?>> nodePopup;
  private Consumer<IModelItem> hoverChanged;
  private IModelItem hovered;
  private IRenderTreeElement background;
  private IRenderTreeElement bendMarkers;
  private IRenderContext wholeGraphContext;
  private boolean storingLayout;
  private long layoutRevision;
  private boolean closed;

  <N extends SingleViewNode, E extends IViewEdge<N>> SwingGraphView(
      ESide side, IDirectedGraph<N, E> model, Function<? super N, String> label) {
    this(model.getNodes(), model.getEdges(), label, node -> node.getSide() == side);
  }

  static SwingGraphView side(
      ESide side,
      List<SingleViewNode> nodes,
      List<? extends IViewEdge<?>> edges,
      Function<SingleViewNode, String> label) {
    return new SwingGraphView(nodes, edges, label, node -> node.getSide() == side);
  }

  static <N extends CombinedViewNode, E extends IViewEdge<N>> SwingGraphView combined(
      IDirectedGraph<N, E> model, Function<SingleViewNode, String> label) {
    var view =
        new SwingGraphView(
            model.getNodes(),
            model.getEdges(),
            node ->
                label.apply(
                    Objects.requireNonNullElse(
                        node.getRawNode(ESide.PRIMARY), node.getRawNode(ESide.SECONDARY))),
            node -> true);
    try {
      for (var pair : model.getNodes()) {
        var right = pair.getRawNode(ESide.SECONDARY);
        if (pair.getRawNode(ESide.PRIMARY) != null && right != null) {
          view.addSecondaryLabel(view.node(pair), label.apply(right));
        }
      }
      return view;
    } catch (RuntimeException | Error failure) {
      view.close();
      throw failure;
    }
  }

  static SwingGraphView shared(
      List<SuperViewNode> nodes, List<? extends IViewEdge<SuperViewNode>> edges) {
    var shared = new SwingGraphView(nodes, edges, node -> "", node -> true);
    shared.canvas.setInputMode(null);
    return shared;
  }

  private <N extends IViewNode<?>> SwingGraphView(
      List<N> modelNodes,
      List<? extends IViewEdge<?>> modelEdges,
      Function<? super N, String> label,
      Predicate<N> accepts) {
    requireEdt();
    master = new Graph();
    var labels = master.getNodeDefaults().getLabels();
    labels.setStyle(SearchLabelStyle.PLAIN);
    labels.setStyleInstanceSharingEnabled(true);
    for (N node : modelNodes) {
      if (!accepts.test(node) || nodes.containsKey(node)) {
        throw new IllegalArgumentException("Wrong side or duplicate node");
      }
      ShapeNodeStyle style = nodeStyle(node);
      String text = Objects.requireNonNull(label.apply(node));
      INode item = master.createNode(new RectD(node.getX(), node.getY(), 1, 1), style, node);
      var preferred = master.addLabel(item, text).getPreferredSize();
      double width = Math.max(node.getWidth(), preferred.getWidth() + 2 * PAD_X);
      double height = Math.max(node.getHeight(), preferred.getHeight() + 2 * PAD_Y);
      master.setNodeLayout(item, new RectD(node.getX(), node.getY(), width, height));
      nodes.put(node, item);
    }
    for (IViewEdge<?> edge : modelEdges) {
      INode source = nodes.get(edge.getSource());
      INode target = nodes.get(edge.getTarget());
      if (source == null || target == null || edges.containsKey(edge)) {
        throw new IllegalArgumentException("Missing endpoint or duplicate edge");
      }
      edges.put(
          edge, master.createEdge(source, target, edgeStyle(edge, DashStyle.getSolid()), edge));
    }

    visible =
        new FilteredGraphWrapper(
            master,
            n -> ((IViewNode<?>) n.getTag()).isVisible(),
            e -> ((IViewEdge<?>) e.getTag()).isVisible());
    canvas = new GraphComponent();
    var manager = canvas.getGraphModelManager();
    manager.setEdgeRenderer(new EdgeRenderer(manager.getEdgeRenderer()));
    canvas.setGraph(visible);
    canvas.addWheelListener(wheelListener);
    // A loader may be calculating against an earlier snapshot of this projection.
    visible.addNodeLayoutChangedListener((sender, node, old) -> layoutRevision++);
    visible.addBendAddedListener(event -> layoutRevision++);
    visible.addBendRemovedListener(event -> layoutRevision++);
    visible.addBendLocationChangedListener((sender, bend, old) -> layoutRevision++);
    visible.addPortLocationParameterChangedListener(event -> layoutRevision++);
    visible.addLabelAddedListener(event -> layoutRevision++);
    visible.addLabelRemovedListener(event -> layoutRevision++);
    visible.addLabelTextChangedListener(event -> layoutRevision++);
    var mode = new SwingGraphInputMode();
    var selectable = GraphItemTypes.NODE.or(GraphItemTypes.EDGE);
    var hover = mode.getItemHoverInputMode();
    hover.setEnabled(true);
    hover.setHoverItems(selectable.or(GraphItemTypes.LABEL));
    hover.setIgnoringInvalidItemsEnabled(false);
    hover.addHoveredItemChangedListener(
        event -> {
          var item = event.getItem();
          hover.setHoverCursor(
              item instanceof IBend ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : null);
          if (item instanceof IBend) {
            item = ((IBend) item).getOwner();
          }
          if (!closed && hoverChanged != null) {
            hoverChanged.accept(item instanceof ILabel ? ((ILabel) item).getOwner() : item);
          }
        });
    mode.setSelectableItems(selectable);
    mode.setClickSelectableItems(selectable);
    mode.setToolTipItems(selectable.or(GraphItemTypes.NODE_LABEL));
    mode.addQueryItemToolTipListener(
        event -> {
          var text = queryToolTip(event.getItem(), canvas.getZoom());
          if (text != null) {
            event.setToolTip(text);
          }
        });
    mode.addItemLeftClickedListener(
        event -> {
          var item = event.getItem();
          if (isExpansionCount(item) && expandNeighbors != null) {
            event.setHandled(true);
            var owner = (INode) ((ILabel) item).getOwner();
            if (visible.contains(item)) {
              Set<IViewNode<?>> hidden = Collections.newSetFromMap(new IdentityHashMap<>());
              collectHiddenNeighbors(owner, item.getTag() == Direction.PARENTS, hidden);
              expandNeighbors.accept(hidden);
            }
          }
        });
    mode.addItemLeftDoubleClickedListener(
        event -> {
          var node = visibleNode(event.getItem());
          if (node != null && nodeDoubleClicked != null) {
            event.setHandled(true);
            nodeDoubleClicked.accept(node);
          }
        });
    mode.setPopupMenuItems(GraphItemTypes.NODE.or(GraphItemTypes.NODE_LABEL));
    mode.addPopulateItemPopupMenuListener(
        event -> {
          var node = visibleNode(event.getItem());
          if (node != null && populateNodeMenu((JPopupMenu) event.getMenu(), node)) {
            event.setShowingMenuRequested(true);
            event.setHandled(true);
          }
        });
    canvas.setInputMode(mode);
    overview = new GraphOverviewComponent(canvas);
    overview.setGraphOverviewRenderer(
        new GraphOverviewRenderer() {
          @Override
          protected void paintEdge(IRenderContext context, Graphics2D g, IEdge edge) {
            if (visible.getEdges().size() < 1000) {
              super.paintEdge(context, g, edge);
            }
          }
        });
    selection = canvas.getSelection();
    nodes.forEach((n, item) -> reflect(item, n.isSelected()));
    edges.forEach((e, item) -> reflect(item, e.isSelected()));
    selection.addItemAddedListener(added);
    selection.addItemRemovedListener(removed);
    try {
      nodes.keySet().forEach(n -> n.addListener(listener));
      for (IViewEdge<?> edge : edges.keySet()) {
        edge.addListener(listener);
        restorePorts(edge);
        updateBends(edge);
      }
    } catch (RuntimeException | Error failure) {
      close();
      throw failure;
    }
  }

  // Visibility belongs to the render context: a full export can be at 100%
  // even while the live viewport is zoomed far out. Keep layout bounds intact.
  private final class EdgeRenderer implements IObjectRenderer {
    private final IObjectRenderer delegate;

    EdgeRenderer(IObjectRenderer delegate) {
      this.delegate = delegate;
    }

    @Override
    public IVisibilityTestable getVisibilityTestable(Object item) {
      return (context, clip) ->
          (context.getZoom() >= .1 || visible.getEdges().size() <= 3000)
              && delegate.getVisibilityTestable(item).isVisible(context, clip);
    }

    @Override
    public IHitTestable getHitTestable(Object item) {
      return (context, point) ->
          (canvas.getZoom() >= .1 || visible.getEdges().size() <= 3000)
              && delegate.getHitTestable(item).isHit(context, point);
    }

    @Override
    public IBoundsProvider getBoundsProvider(Object item) {
      return delegate.getBoundsProvider(item);
    }

    @Override
    public IVisualCreator getVisualCreator(Object item) {
      return delegate.getVisualCreator(item);
    }
  }

  void highlightSearch(IViewNode<?> raw) {
    if (searchHits.add(raw)) {
      master.setStyle(nodes.get(raw), nodeStyle(raw));
    }
  }

  void highlightText(IViewNode<?> raw, int column, SearchLabelStyle style) {
    highlightSearch(raw);
    var label = nodes.get(raw).getLabels().getItem(column);
    master.setStyle(label, style);
  }

  void highlightSidebar(IViewNode<?> raw, boolean highlight) {
    if (highlight ? sidebarHits.add(raw) : sidebarHits.remove(raw)) {
      master.setStyle(nodes.get(raw), nodeStyle(raw));
    }
  }

  void clearSearch() {
    for (var raw : searchHits) {
      var node = nodes.get(raw);
      master.setStyle(node, nodeStyle(raw, sidebarHits.contains(raw)));
      for (var label : node.getLabels()) {
        if (label.getStyle() instanceof SearchLabelStyle
            && label.getStyle() != SearchLabelStyle.PLAIN) {
          master.setStyle(label, SearchLabelStyle.PLAIN);
        }
      }
    }
    searchHits.clear();
  }

  private ShapeNodeStyle nodeStyle(IViewNode<?> node) {
    return nodeStyle(node, searchHits.contains(node) || sidebarHits.contains(node));
  }

  private ShapeNodeStyle nodeStyle(IViewNode<?> node, boolean hit) {
    var style = new ShapeNodeStyle();
    style.setShape(ShapeNodeShape.ROUND_RECTANGLE);
    style.setPaint(node.getColor());
    boolean active = hovered != null && hovered.getTag() == node;
    style.setPen(
        new Pen(
            hit ? Colors.SEARCH_HIGHLIGHT_COLOR : node.getBorderColor(), active ? 5 : hit ? 2 : 1));
    return style;
  }

  void setEdgePattern(IViewEdge<?> edge, DashStyle pattern) {
    master.setStyle(edges.get(edge), edgeStyle(edge, pattern));
  }

  private PolylineEdgeStyle edgeStyle(IViewEdge<?> edge, DashStyle pattern) {
    PolylineEdgeStyle style = new PolylineEdgeStyle();
    var active = hovered == null ? null : hovered.getTag();
    boolean emphasized = active == edge || active == edge.getSource() || active == edge.getTarget();
    var pen = new Pen(edge.getColor(), emphasized ? 5 : 2);
    pen.setDashStyle(pattern);
    if (DashStyle.getDot().equals(pattern)) {
      // Zero-length dashes disappear with a flat cap.
      pen.setEndLineCap(BasicStroke.CAP_ROUND);
    }
    style.setPen(pen);
    style.setTargetArrow(new Arrow(ArrowType.TRIANGLE, edge.getColor()));
    return style;
  }

  INode node(IViewNode<?> raw) {
    return nodes.get(raw);
  }

  long layoutRevision() {
    return layoutRevision;
  }

  void invalidateLayout() {
    layoutRevision++;
  }

  private enum Direction {
    PARENTS,
    CHILDREN
  }

  static boolean isExpansionCount(IModelItem item) {
    return item instanceof ILabel && item.getTag() instanceof Direction;
  }

  String queryToolTip(IModelItem item, double zoom) {
    if (!isExpansionCount(item)) {
      return toolTip(item, zoom);
    }
    var label = (ILabel) item;
    if (!(label.getOwner() instanceof INode)) {
      return toolTip(item, zoom);
    }
    var owner = (INode) label.getOwner();
    boolean incoming = item.getTag() == Direction.PARENTS;
    var titles = new LinkedHashSet<String>();
    for (var edge : incoming ? master.inEdgesAt(owner) : master.outEdgesAt(owner)) {
      var other = incoming ? edge.getSourceNode() : edge.getTargetNode();
      if (visible.contains(other)) {
        continue;
      }
      var node = other.getTag();
      if (node instanceof CombinedViewNode) {
        var combined = (CombinedViewNode) node;
        addHiddenTitle(titles, combined.getRawNode(ESide.PRIMARY));
        addHiddenTitle(titles, combined.getRawNode(ESide.SECONDARY));
      } else if (node instanceof SingleViewNode) {
        addHiddenTitle(titles, (SingleViewNode) node);
      }
      if (titles.size() > 25) {
        break;
      }
    }
    if (titles.isEmpty()) {
      return toolTip(item, zoom);
    }
    var text = new StringJoiner("<br>");
    text.add(HtmlEscapers.htmlEscaper().escape(toolTip(item, zoom)));
    titles.stream()
        .limit(25)
        .map(title -> title.length() > 120 ? title.substring(0, 117) + "..." : title)
        .map(HtmlEscapers.htmlEscaper()::escape)
        .forEach(text::add);
    if (titles.size() > 25) {
      text.add("...");
    }
    return "<html>" + text + "</html>";
  }

  private static void addHiddenTitle(Set<String> titles, SingleViewNode node) {
    if (node instanceof RawFunction) {
      titles.add("F: " + ((RawFunction) node).getName());
    } else if (node instanceof RawBasicBlock) {
      titles.add("B: " + node.getAddress().toHexString());
    }
  }

  static String toolTip(IModelItem item, double zoom) {
    if (isExpansionCount(item)) {
      return ((ILabel) item).getText()
          + (item.getTag() == Direction.PARENTS ? " hidden predecessors" : " hidden successors");
    }
    var owner = item instanceof ILabel ? ((ILabel) item).getOwner() : item;
    if (owner instanceof INode && zoom < 0.3) {
      return "<html>" + nodePreview((INode) owner) + "</html>";
    }
    if (owner instanceof IEdge) {
      var edge = (IEdge) owner;
      return "<html>"
          + nodePreview(edge.getSourceNode())
          + "<hr>"
          + nodePreview(edge.getTargetNode())
          + "</html>";
    }
    return null;
  }

  private static String nodePreview(INode node) {
    var text = new StringJoiner("<hr>");
    for (var label : node.getLabels()) {
      if (!isExpansionCount(label)) {
        var rows =
            label
                .getText()
                .lines()
                .limit(12)
                .map(line -> line.length() > 120 ? line.substring(0, 117) + "..." : line)
                .map(HtmlEscapers.htmlEscaper()::escape)
                .collect(Collectors.joining("\n"));
        text.add("<pre>" + rows + "</pre>");
      }
    }
    return text.toString();
  }

  void onExpandNeighbors(Consumer<Set<IViewNode<?>>> callback) {
    expandNeighbors = callback;
  }

  // Keep counts attached to the projected node, never in the model or selection history.
  void showExpansionCounts(boolean enabled) {
    expansionCounts.forEach(master::remove);
    expansionCounts.clear();
    if (!enabled || visible.getNodes().size() == nodes.size()) {
      return;
    }
    var style = new LabelStyle();
    style.setShape(LabelShape.PILL);
    style.setBackgroundPaint(new Color(250, 250, 255));
    style.setBackgroundPen(new Pen(Color.DARK_GRAY, 1));
    style.setPadding(new InsetsD(3));
    Set<IViewNode<?>> hidden = Collections.newSetFromMap(new IdentityHashMap<>());
    for (var node : visible.getNodes()) {
      for (var direction : Direction.values()) {
        boolean incoming = direction == Direction.PARENTS;
        collectHiddenNeighbors(node, incoming, hidden);
        if (!hidden.isEmpty()) {
          var position = incoming ? ExteriorNodeLabelModel.TOP : ExteriorNodeLabelModel.BOTTOM;
          var label = master.addLabel(node, Integer.toString(hidden.size()), position, style);
          label.setTag(direction);
          expansionCounts.add(label);
          hidden.clear();
        }
      }
    }
  }

  private void collectHiddenNeighbors(INode node, boolean incoming, Set<IViewNode<?>> hidden) {
    for (var edge : incoming ? master.inEdgesAt(node) : master.outEdgesAt(node)) {
      var other = incoming ? edge.getSourceNode() : edge.getTargetNode();
      if (!visible.contains(other)) {
        hidden.add((IViewNode<?>) other.getTag());
      }
    }
  }

  // Use the unfiltered graph. Each direction has its own visited set: a node can
  // be both a predecessor and a successor of the selection.
  Set<IViewNode<?>> neighborhood(List<IViewNode<?>> roots, int parents, int children) {
    if (!nodes.keySet().containsAll(roots)) {
      throw new IllegalArgumentException("Proximity root does not belong to this graph");
    }
    Set<IViewNode<?>> result = Collections.newSetFromMap(new IdentityHashMap<>());
    result.addAll(roots);
    expand(roots, parents, true, result);
    expand(roots, children, false, result);
    return result;
  }

  private void expand(
      List<IViewNode<?>> roots, int depth, boolean incoming, Set<IViewNode<?>> result) {
    if (depth == 0) {
      return;
    }
    var queue = new ArrayDeque<INode>();
    Set<INode> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    for (var root : roots) {
      var item = nodes.get(root);
      if (visited.add(item)) {
        queue.add(item);
      }
    }
    for (int layer = 0; !queue.isEmpty() && (depth == -1 || layer < depth); layer++) {
      for (int remaining = queue.size(); remaining > 0; remaining--) {
        var node = queue.remove();
        for (var edge : incoming ? master.inEdgesAt(node) : master.outEdgesAt(node)) {
          var next = incoming ? edge.getSourceNode() : edge.getTargetNode();
          if (visited.add(next)) {
            result.add((IViewNode<?>) next.getTag());
            queue.add(next);
          }
        }
      }
    }
  }

  IEdge edge(IViewEdge<?> raw) {
    return edges.get(raw);
  }

  void setTitle(GraphTitlePainter title) {
    requireEdt();
    var tree = canvas.getRenderTree();
    if (background != null) {
      tree.remove(background);
      background = null;
    }
    if (title == null || closed) {
      return;
    }
    IVisual visual =
        (context, graphics) -> {
          if (context == wholeGraphContext) {
            return;
          }
          Graphics2D copy = (Graphics2D) graphics.create();
          try {
            copy.transform(context.getViewToWorldTransform());
            title.paint(copy, (int) canvas.getInnerSize().getWidth());
          } finally {
            copy.dispose();
          }
        };
    background = tree.createElement(tree.getBackgroundGroup(), visual);
  }

  void setDrawBends(boolean draw) {
    requireEdt();
    if (closed || draw == (bendMarkers != null)) {
      return;
    }
    var tree = canvas.getRenderTree();
    var hover = ((SwingGraphInputMode) canvas.getInputMode()).getItemHoverInputMode();
    var items = GraphItemTypes.NODE.or(GraphItemTypes.EDGE).or(GraphItemTypes.LABEL);
    hover.setHoverItems(draw ? items.or(GraphItemTypes.BEND) : items);
    if (draw) {
      // Keep markers in world space but outside the graph bounds used for fitting.
      bendMarkers = tree.createElement(tree.getForegroundGroup(), this::paintBends);
    } else {
      tree.remove(bendMarkers);
      bendMarkers = null;
    }
    canvas.repaint();
  }

  private void paintBends(IRenderContext context, Graphics2D graphics) {
    if (context.getZoom() < .2) {
      return;
    }
    var g = (Graphics2D) graphics.create();
    try {
      var marker = new Ellipse2D.Double();
      var normal = new BasicStroke(1);
      var selected = new BasicStroke(2);
      for (var raw : bends.keySet()) {
        var edge = edges.get(raw);
        if (!visible.contains(edge)) {
          continue;
        }
        boolean active = selection.contains(edge);
        int size = active ? 7 : 5;
        g.setStroke(active ? selected : normal);
        for (var bend : edge.getBends()) {
          var point = bend.getLocation();
          if (!context.getClip().contains(point, 5)) {
            continue;
          }
          marker.setFrame(point.getX() - size / 2, point.getY() - size / 2, size, size);
          g.setColor(active ? Color.ORANGE : Color.WHITE);
          g.fill(marker);
          g.setColor(Color.BLACK);
          g.draw(marker);
        }
      }
    } finally {
      g.dispose();
    }
  }

  // Use the same content limits as dragging the viewport, without clamping linked camera updates.
  void pan(double dx, double dy) {
    var center = canvas.getCenter();
    double step = 50.0 / canvas.getZoom();
    var target = new PointD(center.getX() + dx * step, center.getY() + dy * step);
    var viewport = new ViewportDescriptor(target, canvas.getZoom());
    var limited =
        canvas
            .getViewportLimiter()
            .limitViewport(canvas, viewport, ViewportLimitingMode.INTERACTIVE_PANNING);
    canvas.setCenter(limited.getCenter());
  }

  private void wheel(PointerEventArgs event) {
    if (closed || event.isHandled() || !(event.getOriginalEvent() instanceof MouseWheelEvent)) {
      return;
    }
    var wheel = (MouseWheelEvent) event.getOriginalEvent();
    double units = wheel.getPreciseWheelRotation() * wheel.getScrollAmount();
    if (units == 0 || visible.getNodes().size() == 0) {
      return;
    }
    boolean zoom = canvas.getMouseWheelBehavior() == MouseWheelBehaviors.ZOOM;
    if (zoom == wheel.isControlDown()) {
      double steps = units * canvas.getMouseWheelScrollFactor();
      pan(wheel.isAltDown() ? steps : 0, wheel.isAltDown() ? 0 : steps);
    } else {
      var center = canvas.getCenter();
      var anchor = event.getLocation();
      var selected = canvas.getSelection().getNodes();
      double step = canvas.getMouseWheelZoomFactor() - 1;
      double factor = Math.pow(units < 0 ? 1 + step : Math.max(0, 1 - step), Math.abs(units));
      double next =
          Math.max(
              canvas.getMinimumZoom(),
              Math.min(SwingGraphViews.MAX_ZOOM, canvas.getZoom() * factor));
      if (wheel.isShiftDown() && !selected.isEmpty()) {
        var bounds = RectD.EMPTY;
        for (var item : selected) {
          bounds = RectD.add(bounds, item.getLayout().toRectD());
        }
        center = bounds.getCenter();
      } else {
        // Keep the world point under the cursor fixed when changing scale.
        double ratio = canvas.getZoom() / next;
        center =
            new PointD(
                anchor.getX() + (center.getX() - anchor.getX()) * ratio,
                anchor.getY() + (center.getY() - anchor.getY()) * ratio);
      }
      canvas.zoomTo(next, center);
    }
    event.setHandled(true);
  }

  RectD graphBounds() {
    var tree = canvas.getRenderTree();
    RectD bounds = RectD.EMPTY;
    for (var item : tree.getElements(canvas.getGraphModelManager().getContentGroup())) {
      if (item.isVisible()) {
        bounds = RectD.add(bounds, tree.getBounds(item));
      }
    }
    return bounds;
  }

  void export(String filename, ImageFormat format, boolean viewportOnly) throws IOException {
    image(viewportOnly).write(filename, format);
  }

  boolean hasViewport() {
    var size = canvas.getInnerSize();
    return size.getWidth() >= 1 && size.getHeight() >= 1;
  }

  GraphImage image(boolean viewportOnly) throws IOException {
    requireEdt();
    if (closed) {
      throw new IllegalStateException("Graph view closed");
    }
    if (viewportOnly && !hasViewport()) {
      throw new IOException("Expand the graph pane before exporting its current view.");
    }
    RectD bounds = viewportOnly ? canvas.getViewport() : graphBounds();
    if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
      throw new IOException("Cannot export an empty graph canvas");
    }
    if (!viewportOnly) {
      // Enclose both edges before padding. Rounding the extent alone can lose a pixel.
      double x = Math.floor(bounds.getX());
      double y = Math.floor(bounds.getY());
      var enclosed =
          new RectD(x, y, Math.ceil(bounds.getMaxX()) - x, Math.ceil(bounds.getMaxY()) - y);
      bounds = RectD.add(enclosed, new InsetsD(15));
    }
    var config = new ContextConfigurator(bounds);
    if (viewportOnly) {
      config.setScale(canvas.getZoom());
      config.setZoom(canvas.getZoom());
    }
    // Scaling a fractional viewport back to pixels can round up by one.
    var size =
        viewportOnly
            ? new Dimension(
                (int) canvas.getInnerSize().getWidth(), (int) canvas.getInnerSize().getHeight())
            : new Dimension(config.getViewWidth(), config.getViewHeight());
    return new GraphImage(
        size,
        g -> {
          requireEdt();
          if (closed) {
            throw new IllegalStateException("Graph view closed");
          }
          var context = config.createRenderContext(canvas);
          g.transform(context.getWorldToViewTransform());
          g.clip(config.createClip());
          // Omit the viewport badge without changing visibility in the live render tree.
          var previous = wholeGraphContext;
          try {
            if (!viewportOnly) {
              wholeGraphContext = context;
            }
            canvas.exportContent(context).paint(context, g);
          } finally {
            wholeGraphContext = previous;
          }
        });
  }

  void onHover(Consumer<IModelItem> callback) {
    hoverChanged = callback;
  }

  IModelItem hoveredItem() {
    return hovered;
  }

  void hover(IModelItem item) {
    if (closed || item == hovered) {
      return;
    }
    var previous = hovered;
    hovered = item != null && visible.contains(item) ? item : null;
    refreshHover(previous);
    refreshHover(hovered);
  }

  private void refreshHover(IModelItem item) {
    if (item instanceof INode) {
      var node = (INode) item;
      master.setStyle(node, nodeStyle((IViewNode<?>) node.getTag()));
      for (var edge : master.edgesAt(node)) {
        refreshEdge(edge);
      }
    } else if (item instanceof IEdge) {
      refreshEdge((IEdge) item);
    }
  }

  private void refreshEdge(IEdge edge) {
    var style = (PolylineEdgeStyle) edge.getStyle();
    setEdgePattern((IViewEdge<?>) edge.getTag(), style.getPen().getDashStyle());
  }

  private IViewNode<?> visibleNode(IModelItem item) {
    if (isExpansionCount(item)) {
      return null;
    }
    var target = item instanceof ILabel ? ((ILabel) item).getOwner() : item;
    if (closed
        || !(target instanceof INode)
        || nodes.get(target.getTag()) != target
        || !visible.contains(target)) {
      return null;
    }
    return (IViewNode<?>) target.getTag();
  }

  void onNodePopup(BiConsumer<JPopupMenu, IViewNode<?>> callback) {
    nodePopup = callback;
  }

  boolean populateNodeMenu(JPopupMenu menu, IViewNode<?> node) {
    // Sidebar rows can identify a hidden node. Zooming to that row reveals it.
    if (nodePopup == null || !nodes.containsKey(node)) {
      return false;
    }
    nodePopup.accept(menu, node);
    return true;
  }

  void onNodeDoubleClick(Consumer<IViewNode<?>> callback) {
    nodeDoubleClicked = callback;
  }

  void onNodeVisibilityChanged(Runnable callback) {
    nodeVisibilityChanged = callback;
  }

  void onNodeSelectionChanged(Runnable callback) {
    nodeSelectionChanged = callback;
  }

  private void addSecondaryLabel(INode node, String text) {
    var model = FreeNodeLabelModel.INSTANCE;
    var topLeft = PointD.ORIGIN;
    master.setLabelLayoutParameter(
        node.getLabels().getItem(0),
        model.createParameter(topLeft, new PointD(PAD_X, PAD_Y), topLeft));
    master.addLabel(
        node,
        text,
        model.createParameter(
            new PointD(0.5, 0), new PointD(COLUMN_GAP / 2.0 + PAD_X, PAD_Y), topLeft));
  }

  void setCodeLabel(INode node, int column, SearchLabelStyle.CodeLabel code) {
    var label = node.getLabels().getItem(column);
    label.setTag(code);
    String text = code.text();
    if (!label.getText().equals(text)) {
      master.setLabelText(label, text);
    }
    master.adjustLabelPreferredSize(label);
  }

  void sizeToLabel(INode node) {
    var preferred = node.getLabels().getItem(0).getPreferredSize();
    size(node, preferred.getWidth() + 2 * PAD_X, preferred.getHeight() + 2 * PAD_Y);
  }

  void size(INode node, double width, double height) {
    var box = node.getLayout();
    master.setNodeLayout(node, new RectD(box.getX(), box.getY(), width, height));
  }

  void copyPosition(IViewNode<?> raw, INode source) {
    if (raw != null) {
      master.setNodeLayout(nodes.get(raw), source.getLayout().toRectD());
    }
  }

  void copyPath(IViewEdge<?> raw, IEdge source) {
    if (raw == null) {
      return;
    }
    IEdge target = edges.get(raw);
    master.setPortLocation(target.getSourcePort(), source.getSourcePort().getLocation().toPointD());
    master.setPortLocation(target.getTargetPort(), source.getTargetPort().getLocation().toPointD());
    int index = 0;
    for (var bend : source.getBends()) {
      var location = bend.getLocation().toPointD();
      if (index < target.getBends().size()) {
        master.setBendLocation(target.getBends().getItem(index), location);
      } else {
        master.addBend(target, location);
      }
      index++;
    }
    while (target.getBends().size() > index) {
      master.remove(target.getBends().getItem(target.getBends().size() - 1));
    }
  }

  void selectIncidentEdges() {
    for (IEdge edge : visible.getEdges()) {
      boolean selected =
          selection.contains(edge.getSourceNode()) || selection.contains(edge.getTargetNode());
      ((IViewEdge<?>) edge.getTag()).setSelected(selected);
    }
  }

  private void restorePorts(IViewEdge<?> raw) {
    if (closed || storingLayout) {
      return;
    }
    IEdge edge = edges.get(raw);
    var start = edge.getSourceNode().getLayout().getCenter();
    var end = edge.getTargetNode().getLayout().getCenter();
    master.setPortLocation(
        edge.getSourcePort(), PointD.add(start, new PointD(raw.getX1(), raw.getY1())));
    master.setPortLocation(
        edge.getTargetPort(), PointD.add(end, new PointD(raw.getX2(), raw.getY2())));
  }

  void storeLayout() {
    storingLayout = true;
    try {
      for (INode item : visible.getNodes()) {
        IViewNode<?> node = (IViewNode<?>) item.getTag();
        var box = item.getLayout();
        node.setX(box.getX());
        node.setY(box.getY());
        node.setWidth(box.getWidth());
        node.setHeight(box.getHeight());
      }
      for (IEdge item : visible.getEdges()) {
        IViewEdge<?> raw = (IViewEdge<?>) item.getTag();
        var start =
            PointD.subtract(
                item.getSourcePort().getLocation().toPointD(),
                item.getSourceNode().getLayout().getCenter());
        var end =
            PointD.subtract(
                item.getTargetPort().getLocation().toPointD(),
                item.getTargetNode().getLayout().getCenter());
        raw.setX1(start.getX());
        raw.setY1(start.getY());
        raw.setX2(end.getX());
        raw.setY2(end.getY());
        List<CBend> previous = raw.getBends();
        int index = 0;
        for (var bend : item.getBends()) {
          var point = bend.getLocation();
          if (index < previous.size()) {
            CBend existing = previous.get(index);
            existing.setX(point.getX());
            existing.setY(point.getY());
          } else {
            raw.addBend(point.getX(), point.getY());
          }
          index++;
        }
        while (raw.getBendCount() > index) {
          raw.removeBend(raw.getBendCount() - 1);
        }
        if (index != previous.size()) {
          trackBends(raw);
        }
      }
    } finally {
      storingLayout = false;
    }
  }

  // CBend uses mutable value equality. Keep listeners local to their edge, including on clear.
  private final class EdgeBends implements IBendListener {
    final IViewEdge<?> owner;
    final List<CBend> observed;

    EdgeBends(IViewEdge<?> edge) {
      owner = edge;
      observed = new ArrayList<>(edge.getBends());
      observed.forEach(b -> b.addListener(this));
    }

    void detach() {
      observed.forEach(b -> b.removeListener(this));
    }

    @Override
    public void changedX(CBend bend, double x) {
      if (!storingLayout && !closed) {
        redrawBends(owner);
      }
    }

    @Override
    public void changedY(CBend bend, double y) {
      changedX(bend, bend.getX());
    }
  }

  private void trackBends(IViewEdge<?> raw) {
    EdgeBends old = bends.remove(raw);
    if (old != null) {
      old.detach();
    }
    if (raw.getBendCount() > 0) {
      bends.put(raw, new EdgeBends(raw));
    }
  }

  private void updateBends(IViewEdge<?> raw) {
    if (!closed && !storingLayout) {
      trackBends(raw);
      redrawBends(raw);
    }
  }

  private void redrawBends(IViewEdge<?> edge) {
    IEdge item = edges.get(edge);
    master.clearBends(item);
    for (CBend bend : edge.getBends()) {
      master.addBend(item, new PointD(bend.getX(), bend.getY()));
    }
  }

  static void requireEdt() {
    if (!SwingUtilities.isEventDispatchThread()) {
      throw new IllegalStateException("Graph views require the Swing event dispatch thread");
    }
  }

  private void reflect(IModelItem item, boolean selected) {
    if (closed || !visible.contains(item) || selection.contains(item) == selected) {
      return;
    }
    if (selected) {
      selection.add(item);
    } else {
      selection.remove(item);
    }
  }

  // Filtering also removes items from the display selection. That is not a user deselection.
  private void select(IModelItem item, boolean selected) {
    if (closed || !visible.contains(item)) {
      return;
    }
    Object model = item.getTag();
    if (nodes.get(model) == item) {
      ((IViewNode<?>) model).setSelected(selected);
    } else if (edges.get(model) == item) {
      ((IViewEdge<?>) model).setSelected(selected);
    }
  }

  private void clearHiddenHover() {
    if (hovered != null && !visible.contains(hovered)) {
      hover(null);
      if (hoverChanged != null) {
        hoverChanged.accept(null);
      }
    }
  }

  private final class ModelListener extends ViewEdgeListenerAdapter implements IViewNodeListener {
    @Override
    public void changedSelection(IViewNode<?> node, boolean selected) {
      var item = nodes.get(node);
      reflect(item, selected);
      if (visible.contains(item)) {
        var manager = canvas.getGraphModelManager();
        if (selected) {
          manager.toFront(item);
        }
        for (var label : item.getLabels()) {
          if (label.getTag() instanceof SearchLabelStyle.CodeLabel) {
            manager.getRenderTreeElement(label).invalidate();
          }
        }
      }
      if (nodeSelectionChanged != null) {
        nodeSelectionChanged.run();
      }
    }

    @Override
    public void changedSelection(IViewEdge<?> edge, boolean selected) {
      reflect(edges.get(edge), selected);
    }

    @Override
    public void changedVisibility(IViewNode<?> node, boolean shown) {
      if (closed) {
        return;
      }
      INode item = nodes.get(node);
      layoutRevision++;
      visible.nodePredicateChanged(item);
      clearHiddenHover();
      if (nodeVisibilityChanged != null) {
        nodeVisibilityChanged.run();
      }
      if (shown) {
        reflect(item, node.isSelected());
        for (IEdge edge : visible.edgesAt(item)) {
          reflect(edge, ((IViewEdge<?>) edge.getTag()).isSelected());
        }
      }
    }

    @Override
    public void changedVisibility(IViewEdge<?> edge, boolean shown) {
      if (closed) {
        return;
      }
      IEdge item = edges.get(edge);
      layoutRevision++;
      visible.edgePredicateChanged(item);
      clearHiddenHover();
      if (shown) {
        reflect(item, edge.isSelected());
      }
    }

    @Override
    public void changedBorderColor(IViewNode<?> node, Color color) {
      changedColor(node, color);
    }

    @Override
    public void changedColor(IViewNode<?> node, Color color) {
      if (!closed) {
        master.setStyle(nodes.get(node), nodeStyle(node));
      }
    }

    @Override
    public void changedColor(CViewEdge<?> edge, Color color) {
      if (!closed) {
        refreshEdge(edges.get(edge));
      }
    }

    @Override
    public void heightChanged(IViewNode<?> node, double height) {
      if (!closed && !storingLayout && height > 0) {
        INode item = nodes.get(node);
        size(item, item.getLayout().getWidth(), height);
      }
    }

    @Override
    public void widthChanged(IViewNode<?> node, double width) {
      if (!closed && !storingLayout && width > 0) {
        INode item = nodes.get(node);
        size(item, width, item.getLayout().getHeight());
      }
    }

    @Override
    public void xposChanged(IViewNode<?> node, double x) {
      if (!closed && !storingLayout) {
        var rect = nodes.get(node).getLayout();
        master.setNodeLayout(
            nodes.get(node), new RectD(x, rect.getY(), rect.getWidth(), rect.getHeight()));
      }
    }

    @Override
    public void yposChanged(IViewNode<?> node, double y) {
      if (!closed && !storingLayout) {
        var rect = nodes.get(node).getLayout();
        master.setNodeLayout(
            nodes.get(node), new RectD(rect.getX(), y, rect.getWidth(), rect.getHeight()));
      }
    }

    @Override
    public void changedSourceX(CViewEdge<?> edge, double x) {
      restorePorts(edge);
    }

    @Override
    public void changedSourceY(CViewEdge<?> edge, double y) {
      restorePorts(edge);
    }

    @Override
    public void changedTargetX(CViewEdge<?> edge, double x) {
      restorePorts(edge);
    }

    @Override
    public void changedTargetY(CViewEdge<?> edge, double y) {
      restorePorts(edge);
    }

    @Override
    public void addedBend(IViewEdge<?> edge, CBend bend) {
      updateBends(edge);
    }

    @Override
    public void insertedBend(IViewEdge<?> edge, int index, CBend bend) {
      updateBends(edge);
    }

    @Override
    public void removedBend(CViewEdge<?> edge, int index, CBend bend) {
      updateBends(edge);
    }

    @Override
    public void clearedBends(IViewEdge<?> edge) {
      updateBends(edge);
    }
  }

  @Override
  public void close() {
    requireEdt();
    if (closed) {
      return;
    }
    setDrawBends(false);
    layoutRevision++;
    closed = true;
    canvas.removeWheelListener(wheelListener);
    setTitle(null);
    nodeSelectionChanged = null;
    nodeVisibilityChanged = null;
    searchHits.clear();
    sidebarHits.clear();
    expansionCounts.clear();
    expandNeighbors = null;
    nodeDoubleClicked = null;
    nodePopup = null;
    hovered = null;
    hoverChanged = null;
    nodes.keySet().forEach(n -> n.removeListener(listener));
    edges.keySet().forEach(e -> e.removeListener(listener));
    bends.values().forEach(EdgeBends::detach);
    bends.clear();
    selection.removeItemAddedListener(added);
    selection.removeItemRemovedListener(removed);
    selection.clear();
    // Uninstall the resize listener before detaching its target canvas.
    overview.setOverviewInputMode(null);
    overview.setGraphComponent(null);
    canvas.setCurrentItem(null);
    canvas.setInputMode(null);
    canvas.setGraph(new Graph());
    visible.dispose();
    master.clear();
    nodes.clear();
    edges.clear();
  }
}
