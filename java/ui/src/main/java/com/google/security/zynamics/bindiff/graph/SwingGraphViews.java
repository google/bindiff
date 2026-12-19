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

import com.google.security.zynamics.bindiff.enums.EDiffViewMode;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.enums.EGraphLayout;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.bindiff.graph.backgroundrendering.GraphTitlePainter;
import com.google.security.zynamics.bindiff.graph.builders.GraphPresentation;
import com.google.security.zynamics.bindiff.graph.builders.ViewCodeNodeBuilder;
import com.google.security.zynamics.bindiff.graph.edges.CombinedViewEdge;
import com.google.security.zynamics.bindiff.graph.edges.SingleViewEdge;
import com.google.security.zynamics.bindiff.graph.edges.SuperViewEdge;
import com.google.security.zynamics.bindiff.graph.helpers.GraphSelector;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SingleViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SuperViewNode;
import com.google.security.zynamics.bindiff.graph.searchers.GraphSearcher;
import com.google.security.zynamics.bindiff.graph.searchers.SearchResult;
import com.google.security.zynamics.bindiff.graph.settings.GraphLayoutSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphMouseSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphProximityBrowsingSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettingsChangedListenerAdapter;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.CriteriaFactory;
import com.google.security.zynamics.bindiff.gui.dialogs.searchresultsdialog.SearchResultsDialog;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewTab;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.ViewTabPanelInitializer;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphOverviewPanel;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.subpanels.GraphPanelLayout;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedFunction;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawCombinedJump;
import com.google.security.zynamics.bindiff.project.userview.CallGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Pair;
import com.google.security.zynamics.zylib.gui.CMessageBox;
import com.google.security.zynamics.zylib.gui.ProgressDialogs.CUnlimitedProgressDialog;
import com.google.security.zynamics.zylib.gui.zygraph.MouseWheelAction;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import com.google.security.zynamics.zylib.types.graphs.IDirectedGraph;
import com.google.security.zynamics.zylib.types.graphs.IGraphNode;
import com.yworks.yfiles.geometry.PointD;
import com.yworks.yfiles.geometry.RectD;
import com.yworks.yfiles.geometry.SizeD;
import com.yworks.yfiles.graph.IBend;
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.graph.IModelItem;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.layout.ILayoutAlgorithm;
import com.yworks.yfiles.utils.IEventListener;
import com.yworks.yfiles.utils.PropertyChangedEventArgs;
import com.yworks.yfiles.view.DashStyle;
import com.yworks.yfiles.view.GraphComponent;
import com.yworks.yfiles.view.IAnimation;
import com.yworks.yfiles.view.MouseWheelBehaviors;
import com.yworks.yfiles.view.PointerEventArgs;
import com.yworks.yfiles.view.ViewportAnimation;
import com.yworks.yfiles.view.input.IInputModeContext;
import com.yworks.yfiles.view.input.IPositionHandler;
import java.awt.Color;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.Duration;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/** Owns the two visible sides, the combined view and the separate shared layout graph. */
public final class SwingGraphViews implements GraphViewCommands, AutoCloseable {
  private static final double ZOOM_STEP = 0.8;
  static final double MAX_ZOOM = 3.0;
  private static final List<EGraph> DISPLAYED =
      List.of(EGraph.PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH, EGraph.COMBINED_GRAPH);
  private ViewData viewData;
  private final Preferences preferences = new Preferences();
  private GraphSettings settings;
  private final IEventListener<PointerEventArgs> focusPrimary =
      e -> settings.setFocusSide(ESide.PRIMARY);
  private final IEventListener<PointerEventArgs> focusSecondary =
      e -> settings.setFocusSide(ESide.SECONDARY);
  private final Map<EGraph, SwingGraphView> views = new EnumMap<>(EGraph.class);
  private final Map<EGraph, GraphPanelLayout> panels = new EnumMap<>(EGraph.class);
  private final List<SuperViewNode> nodes = new ArrayList<>();
  private final List<SuperViewEdge<SuperViewNode>> edges = new ArrayList<>();
  private Camera primary;
  private Camera secondary;
  private final Map<SingleViewNode, SingleViewNode> peers = new IdentityHashMap<>();
  private EGraph hoverSource;
  private EGraph pendingSelection;
  private boolean applyingSelection;
  private boolean changingVisibility;
  private SwingGraphSelection history;
  private boolean synchronizedViews;
  private boolean moving;
  private ComponentAdapter pendingFit;
  private Transition transition;
  private final IEventListener<PointerEventArgs> interruptNavigation =
      event -> {
        if (transition != null && transition.layoutRole == null) {
          transition.stop();
        }
      };
  private AutomaticLayout pendingLayout;
  private SwingGraphSearch search;
  private String query;
  private final EnumSet<SearchOption> options = EnumSet.noneOf(SearchOption.class);
  private GraphSearcher matches;
  private Consumer<Boolean> resultsChanged;
  private Runnable matchSelectionChanged;
  private Runnable visibilityChanged;

  void onVisibilityChanged(Runnable listener) {
    visibilityChanged = listener;
    listener.run();
  }

  private void refreshVisibility() {
    refreshExpansionCounts();
    if (options.contains(SearchOption.VISIBLE_ONLY)) {
      invalidateSearch();
    }
    if (visibilityChanged != null) {
      visibilityChanged.run();
    }
    updateMatchCommands();
  }

  void onMatchSelectionChanged(Runnable listener) {
    matchSelectionChanged = listener;
    listener.run();
  }

  private void updateMatchCommands() {
    if (matchSelectionChanged != null) {
      matchSelectionChanged.run();
    }
  }

  public static SwingGraphViews forCalls(CallGraphViewData data) {
    SwingGraphView.requireEdt();
    var model = data.getCombinedRawGraph();
    model.getNodes().forEach(GraphPresentation::colorizeFunctions);
    model.getEdges().forEach(GraphPresentation::colorizeCalls);
    return new SwingGraphViews(
        data, model, n -> GraphPresentation.getFunctionLabel((RawFunction) n));
  }

  public static SwingGraphViews forFlows(FlowGraphViewData data, FunctionMatchData match) {
    return forFlows(data, match, true);
  }

  private static SwingGraphViews forFlows(
      FlowGraphViewData data, FunctionMatchData match, boolean initial) {
    SwingGraphView.requireEdt();
    var model = data.getCombinedRawGraph();
    if (initial) {
      GraphPresentation.colorizeFlowBorders(model);
    }
    var labels = new IdentityHashMap<SingleViewNode, SearchLabelStyle.CodeLabel>();
    for (var block : model.getNodes()) {
      if (initial) {
        GraphPresentation.colorizeBasicBlocks(match, block);
      }
      for (var side : ESide.values()) {
        var raw = block.getRawNode(side);
        if (raw != null) {
          labels.put(raw, blockLabel(data, match, block, side));
        }
      }
    }
    for (var jump : model.getEdges()) {
      GraphPresentation.colorizeJumps(jump);
      if (jump.getPrimaryEdge() != null) {
        jump.getPrimaryEdge().setColor(GraphPresentation.getJumpColor(jump, ESide.PRIMARY));
      }
      if (jump.getSecondaryEdge() != null) {
        jump.getSecondaryEdge().setColor(GraphPresentation.getJumpColor(jump, ESide.SECONDARY));
      }
    }
    return new SwingGraphViews(data, model, node -> labels.get(node).text(), labels);
  }

  private static SearchLabelStyle.CodeLabel blockLabel(
      FlowGraphViewData data, FunctionMatchData match, RawCombinedBasicBlock block, ESide side) {
    var label = new SearchLabelStyle.CodeLabel();
    ViewCodeNodeBuilder.buildSingleCodeNodeContent(
        match, data.getCombinedRawGraph(), block, label::add, side);
    return label;
  }

  List<RawCombinedBasicBlock> selectedForMatching() {
    SwingGraphView.requireEdt();
    flushSelection();
    var selected = new ArrayList<RawCombinedBasicBlock>();
    boolean combined = activeView() == EGraph.COMBINED_GRAPH;
    for (var shared : nodes) {
      var pair = (RawCombinedBasicBlock) shared.getCombinedNode();
      if (combined
          ? pair.isSelected()
          : selectedOrAbsent(pair, ESide.PRIMARY) && selectedOrAbsent(pair, ESide.SECONDARY)) {
        selected.add(pair);
      }
    }
    return selected;
  }

  private static boolean selectedOrAbsent(RawCombinedBasicBlock pair, ESide side) {
    var raw = pair.getRawNode(side);
    return raw == null || raw.isSelected();
  }

  boolean applyMatchEdit(
      BlockMatchEdit edit,
      Consumer<SwingGraphViews> bindInput,
      Predicate<SwingGraphLayout> calculate) {
    SwingGraphView.requireEdt();
    cancelAutomaticLayout();
    finishAnimation();
    var data = (FlowGraphViewData) viewData;
    var original = data.getCombinedRawGraph();
    var model = new FlowGraphViewData(data.getDiff(), edit.graph);
    // Construct and lay out the new panes before releasing any live input or changing ownership.
    var next = forFlows(model, edit.match, false);
    try {
      next.bind(settings);
      next.configureViews();
      if (settings.getLayoutSettings().getAutomaticLayouting()) {
        var layout = next.prepareLayout(DISPLAYED);
        // A modal layout may dispatch another event before returning to this tab.
        if (!calculate.test(layout)
            || viewData != data
            || data.getCombinedRawGraph() != original
            || !next.finishLayout(layout, DISPLAYED)) {
          next.close();
          return false;
        }
      }
      next.setTitles(role -> GraphTitlePainter.buildTitle(data, role));
      bindInput.accept(next);
      next.moving = true;
      for (var role : DISPLAYED) {
        var before = view(role).canvas;
        var after = next.view(role).canvas;
        after.updateContentBounds();
        after.setZoom(before.getZoom());
        after.setViewPoint(before.getViewPoint());
        next.view(role).selectIncidentEdges();
      }
    } catch (RuntimeException | Error failure) {
      next.close();
      throw failure;
    }

    next.detachFocus();
    settings.removeListener(next.preferences);
    next.primary.detach();
    next.secondary.detach();
    cancelInitialFit();
    clearHover();
    invalidateSearch();
    detachFocus();
    primary.detach();
    secondary.detach();
    var old = List.copyOf(views.values());
    data.replaceFlowGraph(edit.graph);
    views.clear();
    views.putAll(next.views);
    nodes.clear();
    nodes.addAll(next.nodes);
    edges.clear();
    edges.addAll(next.edges);
    peers.clear();
    peers.putAll(next.peers);
    pendingSelection = null;
    watchPanes();
    attachFocus();
    history.replaceNodes(nodes, this::view, synchronizedViews);
    refreshVisibility();
    for (var role : DISPLAYED) {
      var pane = view(role);
      panels.get(role).replaceGraph(pane.canvas, new GraphOverviewPanel(pane.overview));
    }
    old.forEach(SwingGraphView::close);
    return true;
  }

  RawCombinedBasicBlock selectedBlock() {
    SwingGraphView.requireEdt();
    if (!(viewData instanceof FlowGraphViewData)) {
      return null;
    }
    flushSelection();
    var role = GraphViewCommands.selectionTarget(settings, viewData);
    var pane = view(role);
    RawCombinedBasicBlock selected = null;
    for (var node : nodes) {
      var pair = (RawCombinedBasicBlock) node.getCombinedNode();
      var item = pane.node(nodeIn(pair, role));
      if (item != null && pane.canvas.getSelection().contains(item)) {
        if (selected != null) {
          return null;
        }
        selected = pair;
      }
    }
    return selected;
  }

  void refreshComments(RawCombinedBasicBlock block, FunctionMatchData match) {
    refreshComments(match, pair -> pair == block);
  }

  void refreshAllComments(FunctionMatchData match) {
    refreshComments(match, pair -> true);
  }

  private void refreshComments(FunctionMatchData match, Predicate<RawCombinedBasicBlock> changed) {
    SwingGraphView.requireEdt();
    finishAnimation();
    boolean resized = false;
    for (var node : nodes) {
      var block = (RawCombinedBasicBlock) node.getCombinedNode();
      if (changed.test(block)) {
        var pair = view(EGraph.COMBINED_GRAPH).node(block);
        var before = pair.getLayout().toRectD();
        // A comment on either side can change the alignment and size of both labels.
        installCodeLabels(
            block, side -> blockLabel((FlowGraphViewData) viewData, match, block, side));
        sizeNode(node);
        resized |= !before.equals(pair.getLayout().toRectD());
      }
    }
    invalidateSearch();
    if (history != null) {
      history.labelsChanged();
    }
    if (settings != null && resized) {
      relayout(DISPLAYED);
    }
  }

  private void installCodeLabels(
      CombinedViewNode block, Function<ESide, SearchLabelStyle.CodeLabel> labels) {
    var combined = view(EGraph.COMBINED_GRAPH);
    var pair = Objects.requireNonNull(combined.node(block));
    int column = 0;
    for (var side : ESide.values()) {
      var raw = block.getRawNode(side);
      if (raw != null) {
        var pane = view(side == ESide.PRIMARY ? EGraph.PRIMARY_GRAPH : EGraph.SECONDARY_GRAPH);
        var label = labels.apply(side);
        pane.setCodeLabel(pane.node(raw), 0, label);
        pane.sizeToLabel(pane.node(raw));
        combined.setCodeLabel(pair, column++, label);
      }
    }
  }

  <N extends CombinedViewNode, E extends CombinedViewEdge<N>> SwingGraphViews(
      IDirectedGraph<N, E> model, Function<SingleViewNode, String> label) {
    this(null, model, label);
  }

  private <N extends CombinedViewNode, E extends CombinedViewEdge<N>> SwingGraphViews(
      ViewData data, IDirectedGraph<N, E> model, Function<SingleViewNode, String> label) {
    this(data, model, label, Map.of());
  }

  private <N extends CombinedViewNode, E extends CombinedViewEdge<N>> SwingGraphViews(
      ViewData data,
      IDirectedGraph<N, E> model,
      Function<SingleViewNode, String> label,
      Map<SingleViewNode, SearchLabelStyle.CodeLabel> codeLabels) {
    SwingGraphView.requireEdt();
    viewData = data;
    var shared = new IdentityHashMap<CombinedViewNode, SuperViewNode>();
    for (N raw : model.getNodes()) {
      var node = new SuperViewNode(raw);
      node.setVisible(raw.isVisible());
      if (shared.put(raw, node) != null) {
        throw new IllegalArgumentException("Duplicate combined node");
      }
      nodes.add(node);
      var left = raw.getRawNode(ESide.PRIMARY);
      var right = raw.getRawNode(ESide.SECONDARY);
      if (left != null && right != null) {
        peers.put(left, right);
        peers.put(right, left);
      }
    }
    for (E edge : model.getEdges()) {
      var source = shared.get(edge.getSource());
      var target = shared.get(edge.getTarget());
      if (source == null || target == null) {
        throw new IllegalArgumentException("Unowned combined endpoint");
      }
      edges.add(new SuperViewEdge<>(edge, source, target));
    }

    try {
      views.put(EGraph.PRIMARY_GRAPH, side(ESide.PRIMARY, label));
      views.put(EGraph.SECONDARY_GRAPH, side(ESide.SECONDARY, label));
      views.put(EGraph.COMBINED_GRAPH, SwingGraphView.combined(model, label));
      views.put(EGraph.SUPER_GRAPH, SwingGraphView.shared(nodes, edges));
      if (!codeLabels.isEmpty()) {
        for (var block : model.getNodes()) {
          installCodeLabels(block, side -> codeLabels.get(block.getRawNode(side)));
        }
      }
      for (var edge : model.getEdges()) {
        if (edge instanceof RawCombinedJump<?>) {
          styleJump((RawCombinedJump<?>) edge);
        }
      }
      sizeNodes();
      watchPanes();
    } catch (RuntimeException | Error failure) {
      views.values().forEach(SwingGraphView::close);
      throw failure;
    }
  }

  private void watchPanes() {
    for (EGraph source : DISPLAYED) {
      var mode = (SwingGraphInputMode) view(source).canvas.getInputMode();
      mode.bindItemDrag(item -> new ItemDrag(source, item));
      mode.onEdgeNavigation(center -> navigate(source, center, view(source).canvas.getZoom()));
      view(source).onExpandNeighbors(hidden -> expandNeighbors(source, hidden));
      view(source).onHover(item -> hoverChanged(source, item));
      view(source).onNodeSelectionChanged(() -> queueSelection(source));
      view(source)
          .onNodeVisibilityChanged(
              () -> {
                if (history != null) {
                  history.visibilityChanged(source);
                }
                if (!changingVisibility) {
                  refreshVisibility();
                }
              });
    }
    primary = new Camera(EGraph.PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH);
    secondary = new Camera(EGraph.SECONDARY_GRAPH, EGraph.PRIMARY_GRAPH);
  }

  private final class ItemDrag implements IPositionHandler {
    private final EGraph source;
    private final IModelItem anchor;
    private final List<Consumer<PointD>> moves = new ArrayList<>();
    private final List<SwingGraphView> affected = new ArrayList<>();

    ItemDrag(EGraph source, IModelItem anchor) {
      this.source = source;
      this.anchor = anchor;
    }

    @Override
    public PointD getLocation() {
      return anchor instanceof IBend
          ? ((IBend) anchor).getLocation().toPointD()
          : ((INode) anchor).getLayout().getCenter();
    }

    @Override
    public void initializeDrag(IInputModeContext context) {
      flushSelection();
      finishAnimation();
      cancelAutomaticLayout();
      if (anchor instanceof IBend) {
        var pane = view(source);
        var bend = (IBend) anchor;
        var initial = bend.getLocation().toPointD();
        moves.add(d -> pane.canvas.getGraph().setBendLocation(bend, PointD.add(initial, d)));
        affected.add(pane);
        return;
      }
      var group = ((IViewNode<?>) anchor.getTag()).isSelected();
      boolean linked = synchronizedViews && source != EGraph.COMBINED_GRAPH;
      for (var role :
          linked
              ? List.of(EGraph.PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH, EGraph.SUPER_GRAPH)
              : List.of(source)) {
        var pane = view(role);
        var graph = pane.canvas.getGraph();
        var seen = new HashSet<IEdge>();
        for (var shared : nodes) {
          var pair = shared.getCombinedNode();
          var raw = nodeIn(pair, source);
          boolean selected = linked ? shared.isSelected() : raw != null && raw.isSelected();
          if (group ? !selected : raw != anchor.getTag()) {
            continue;
          }
          var item = pane.node(role == EGraph.SUPER_GRAPH ? shared : nodeIn(pair, role));
          if (item == null || !graph.contains(item)) {
            continue;
          }
          var box = item.getLayout().toRectD();
          pane.canvas.getGraphModelManager().toFront(item);
          moves.add(
              d ->
                  graph.setNodeLayout(
                      item,
                      new RectD(
                          box.getX() + d.getX(),
                          box.getY() + d.getY(),
                          box.getWidth(),
                          box.getHeight())));
          for (var edge : graph.edgesAt(item)) {
            if (seen.add(edge)) {
              for (var bend : edge.getBends()) {
                var initial = bend.getLocation().toPointD();
                moves.add(d -> graph.setBendLocation(bend, PointD.add(initial, d)));
              }
            }
          }
        }
        affected.add(pane);
      }
    }

    @Override
    public void handleMove(IInputModeContext context, PointD original, PointD current) {
      var delta = PointD.subtract(current, original);
      moves.forEach(move -> move.accept(delta));
    }

    @Override
    public void dragFinished(IInputModeContext context, PointD original, PointD current) {
      handleMove(context, original, current);
      for (var pane : affected) {
        pane.storeLayout();
        // Shrinking bounds here can pan the linked camera on mouse release.
        pane.canvas.growContentBounds(pane.graphBounds());
      }
    }

    @Override
    public void cancelDrag(IInputModeContext context, PointD original) {
      handleMove(context, original, original);
    }
  }

  // A single view marks both kinds of unmatched jump with dashes. The combined view
  // also indicates which side owns it; endpoint identity alone cannot tell us this.
  private void styleJump(RawCombinedJump<?> jump) {
    if (jump.getPrimaryEdge() == null) {
      view(EGraph.SECONDARY_GRAPH).setEdgePattern(jump.getSecondaryEdge(), DashStyle.getDash());
      view(EGraph.COMBINED_GRAPH).setEdgePattern(jump, DashStyle.getDot());
    } else if (jump.getSecondaryEdge() == null) {
      view(EGraph.PRIMARY_GRAPH).setEdgePattern(jump.getPrimaryEdge(), DashStyle.getDash());
      view(EGraph.COMBINED_GRAPH).setEdgePattern(jump, DashStyle.getDash());
    }
  }

  private void clearHover() {
    hoverSource = null;
    for (var role : DISPLAYED) {
      view(role).hover(null);
    }
  }

  private void hoverChanged(EGraph source, IModelItem item) {
    if (item == null && source != hoverSource) {
      // A delayed exit from another pane must not clear the new hover.
      return;
    }
    if (source != hoverSource) {
      clearHover();
    }
    hoverSource = item == null ? null : source;
    view(source).hover(item);
    mirrorHover(source);
  }

  private void mirrorHover(EGraph source) {
    if (source == EGraph.COMBINED_GRAPH || source == null) {
      return;
    }
    var other =
        view(source == EGraph.PRIMARY_GRAPH ? EGraph.SECONDARY_GRAPH : EGraph.PRIMARY_GRAPH);
    var item = view(source).hoveredItem();
    var peer = synchronizedViews && item instanceof INode ? peers.get(item.getTag()) : null;
    other.hover(peer == null ? null : other.node(peer));
  }

  private SwingGraphView side(ESide side, Function<SingleViewNode, String> label) {
    List<SingleViewNode> sideNodes = new ArrayList<>();
    List<SingleViewEdge<?>> sideEdges = new ArrayList<>();
    for (var node : nodes) {
      SingleViewNode raw = node.getCombinedNode().getRawNode(side);
      if (raw != null) {
        sideNodes.add(raw);
      }
    }
    for (var edge : edges) {
      SingleViewEdge<?> raw = edge.getSingleEdge(side);
      if (raw != null) {
        if (raw.getSource() != edge.getSource().getCombinedNode().getRawNode(side)
            || raw.getTarget() != edge.getTarget().getCombinedNode().getRawNode(side)) {
          throw new IllegalArgumentException("Edge does not belong to the mapped endpoints");
        }
        sideEdges.add(raw);
      }
    }
    return SwingGraphView.side(side, sideNodes, sideEdges, label);
  }

  SwingGraphView view(EGraph role) {
    if (views.isEmpty()) {
      throw new IllegalStateException("Graph views closed");
    }
    return views.get(Objects.requireNonNull(role));
  }

  void mount(GraphViewTab tab, Consumer<String> copy) {
    SwingGraphView.requireEdt();
    if (history != null) {
      throw new IllegalStateException("Graph already mounted");
    }
    history =
        new SwingGraphSelection(
            nodes,
            this::view,
            viewData.isCallGraphView(),
            role -> {
              if (role != EGraph.COMBINED_GRAPH) {
                settings.setFocusSide(
                    role == EGraph.PRIMARY_GRAPH ? ESide.PRIMARY : ESide.SECONDARY);
              }
              selectionChanged(role);
            },
            this::restoreSelection);
    history.onNavigate((role, node) -> focusNode(role, node, true));
    mount(tab, role -> history.nodes(role, viewData, copy), role -> history.history(role, copy));
  }

  /** Mounts the three panes on the event thread. The tab owns their lifetime after installation. */
  public void mount(
      GraphViewTab tab,
      Function<EGraph, JComponent> trees,
      Function<EGraph, JComponent> histories) {
    SwingGraphView.requireEdt();
    if (settings == null
        || tab.getView() != viewData
        || tab.getController() != this
        || tab.getNormalViewPanel() != null) {
      throw new IllegalStateException("Expected an empty tab owned by these bound views");
    }
    // Resolve the sidebar factories before parenting any of the live canvases.
    var treePanels = new EnumMap<EGraph, JComponent>(EGraph.class);
    var historyPanels = new EnumMap<EGraph, JComponent>(EGraph.class);
    for (var role : DISPLAYED) {
      if (view(role).canvas.getParent() != null) {
        throw new IllegalStateException("Graph already mounted");
      }
      treePanels.put(role, trees.apply(role));
      historyPanels.put(role, histories.apply(role));
    }
    setTitles(role -> GraphTitlePainter.buildTitle(viewData, role));
    for (var role : DISPLAYED) {
      panels.put(role, createPanel(role, treePanels.get(role), historyPanels.get(role)));
    }
    tab.installGraphViews(
        settings,
        panels.get(EGraph.PRIMARY_GRAPH),
        panels.get(EGraph.SECONDARY_GRAPH),
        panels.get(EGraph.COMBINED_GRAPH),
        this::close);
  }

  GraphPanelLayout createPanel(EGraph role, JComponent tree, JComponent history) {
    SwingGraphView.requireEdt();
    if (role == EGraph.SUPER_GRAPH) {
      throw new IllegalArgumentException("The shared layout is not an input view");
    }
    SwingGraphView view = view(role);
    if (view.canvas.getParent() != null) {
      throw new IllegalStateException("Graph already mounted");
    }
    return GraphPanelLayout.create(
        role, view.canvas, new GraphOverviewPanel(view.overview), tree, history);
  }

  void setTitles(Function<EGraph, String> titles) {
    for (var role : DISPLAYED) {
      view(role).setTitle(new GraphTitlePainter(role, titles.apply(role)));
    }
  }

  void fit(EGraph role) {
    SwingGraphView.requireEdt();
    finishAnimation();
    if (role == EGraph.COMBINED_GRAPH || !synchronizedViews) {
      var canvas = view(role).canvas;
      if (canvas.getGraph().getNodes().size() > 0) {
        canvas.fitGraphBounds();
        canvas.setZoom(canvas.getZoom() * 0.95);
      }
      return;
    }
    // Use both displayed graphs. A larger peer, a hidden item, or a scrollbar can change the fit.
    var first = view(EGraph.PRIMARY_GRAPH);
    var second = view(EGraph.SECONDARY_GRAPH);
    // GraphOverviewComponent follows its own canvas's content bounds. A shared
    // camera move alone leaves the overview at the initial 400 x 400 rectangle.
    first.canvas.updateContentBounds();
    second.canvas.updateContentBounds();
    fitBounds(
        role, RectD.add(first.canvas.getContentBounds(), second.canvas.getContentBounds()), false);
  }

  @Override
  public void zoom(boolean zoomIn) {
    zoom(activeView(), zoomIn);
  }

  void pan(EGraph role, int x, int y) {
    finishAnimation();
    var canvas = view(role).canvas;
    if (canvas.getGraph().getNodes().size() == 0) {
      return;
    }
    cancelInitialFit();
    var origin = canvas.getViewPoint();
    double step = 50.0 / canvas.getZoom();
    canvas.setViewPoint(new PointD(origin.getX() + x * step, origin.getY() + y * step));
  }

  void zoom(EGraph role, boolean zoomIn) {
    finishAnimation();
    var pane = view(role);
    var canvas = pane.canvas;
    if (canvas.getGraph().getNodes().size() == 0) {
      return;
    }
    double zoom = canvas.getZoom();
    double next;
    if (zoomIn) {
      if (zoom >= MAX_ZOOM) {
        return;
      }
      next = Math.min(MAX_ZOOM, zoom / ZOOM_STEP);
    } else {
      // Keep half the fit scale as the lower limit without moving the live camera to measure it.
      var bounds = pane.graphBounds();
      var size = canvas.getInnerSize();
      if (bounds.getWidth() <= 0
          || bounds.getHeight() <= 0
          || size.getWidth() <= 0
          || size.getHeight() <= 0) {
        return;
      }
      double minimum =
          0.5
              * Math.min(
                  size.getWidth() / bounds.getWidth(), size.getHeight() / bounds.getHeight());
      if (zoom <= minimum) {
        return;
      }
      next = Math.max(minimum, zoom * ZOOM_STEP);
    }
    cancelInitialFit();
    canvas.zoomTo(next, canvas.getCenter());
  }

  @Override
  public void zoomToSelectedNodes() {
    zoomToSelectedNodes(activeView());
  }

  void zoomToSelectedNodes(EGraph role) {
    finishAnimation();
    flushSelection();
    // An unmatched node may exist only on the other side. Incident edges are also selected.
    RectD bounds = RectD.EMPTY;
    for (var pane : cameraPanes(role)) {
      for (var item : pane.canvas.getSelection()) {
        if (item instanceof INode) {
          bounds = RectD.add(bounds, ((INode) item).getLayout().toRectD());
        }
      }
    }
    fitBounds(role, bounds, true);
  }

  private List<SwingGraphView> cameraPanes(EGraph role) {
    return synchronizedViews && role != EGraph.COMBINED_GRAPH
        ? List.of(view(EGraph.PRIMARY_GRAPH), view(EGraph.SECONDARY_GRAPH))
        : List.of(view(role));
  }

  private static double fitScale(GraphComponent canvas, RectD bounds) {
    var size = canvas.getInnerSize();
    if (canvas.getGraph().getNodes().size() == 0 || size.getWidth() <= 0 || size.getHeight() <= 0) {
      return Double.POSITIVE_INFINITY;
    }
    return Math.min(size.getWidth() / bounds.getWidth(), size.getHeight() / bounds.getHeight());
  }

  private void fitBounds(EGraph role, RectD bounds, boolean selection) {
    if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
      return;
    }
    double zoom = Double.POSITIVE_INFINITY;
    for (var side : cameraPanes(role)) {
      zoom = Math.min(zoom, fitScale(side.canvas, bounds));
    }
    if (!Double.isFinite(zoom)) {
      return;
    }
    navigate(
        role,
        bounds.getCenter(),
        selection ? Math.min(MAX_ZOOM, zoom * .95) : zoom * .95,
        selection ? animationSpeed(role) : 0);
  }

  private int animationSpeed(EGraph role) {
    return settings != null && view(role).canvas.isShowing()
        ? settings.getDisplaySettings().getAnimationSpeed()
        : 0;
  }

  private void navigate(EGraph role, PointD center, double zoom) {
    navigate(role, center, zoom, animationSpeed(role));
  }

  // Move both panes on the same clock. Camera feedback would otherwise apply the pan twice.
  Transition navigate(EGraph role, PointD center, double zoom, int speed) {
    finishAnimation();
    cancelInitialFit();
    var panes = cameraPanes(role);
    boolean animate = speed > 0 && speed <= 10;
    var duration = Duration.ofMillis(animate ? 100L * speed : 0);
    var tracks = new ArrayList<IAnimation>();
    moving = true;
    try {
      for (var pane : panes) {
        var canvas = pane.canvas;
        if (canvas.getGraph().getNodes().size() == 0) {
          continue;
        }
        if (!animate) {
          canvas.zoomTo(zoom, center);
          continue;
        }
        var from = canvas.getCenter();
        var scale = canvas.getZoom();
        tracks.add(
            IAnimation.fromCallback(
                t ->
                    canvas.zoomTo(
                        t == 1 ? zoom : scale + (zoom - scale) * t,
                        t == 1 ? center : PointD.interpolate(from, center, t)),
                duration));
      }
    } finally {
      moving = false;
    }
    if (tracks.isEmpty()) {
      return null;
    }
    transition = new Transition(null, IAnimation.createParallelAnimation(tracks), duration);
    transition.start();
    return transition;
  }

  public void bind(GraphSettings settings) {
    SwingGraphView.requireEdt();
    Objects.requireNonNull(settings);
    if (this.settings != null || views.isEmpty()) {
      throw new IllegalStateException("Graph views closed or settings already bound");
    }
    setSynchronized(settings.isSync());
    preferences.drawBendsChanged(settings);
    preferences.showScrollbarsChanged(settings);
    preferences.mouseWheelActionChanged(settings.getMouseSettings());
    settings.addListener(preferences);
    this.settings = settings;
    attachFocus();
  }

  private void attachFocus() {
    for (var role : DISPLAYED) {
      view(role).canvas.addPointerDownListener(interruptNavigation);
      view(role).canvas.addWheelListener(interruptNavigation);
    }
    view(EGraph.PRIMARY_GRAPH).canvas.addPointerUpListener(focusPrimary);
    view(EGraph.SECONDARY_GRAPH).canvas.addPointerUpListener(focusSecondary);
  }

  private void detachFocus() {
    for (var role : DISPLAYED) {
      view(role).canvas.removePointerDownListener(interruptNavigation);
      view(role).canvas.removeWheelListener(interruptNavigation);
    }
    view(EGraph.PRIMARY_GRAPH).canvas.removePointerUpListener(focusPrimary);
    view(EGraph.SECONDARY_GRAPH).canvas.removePointerUpListener(focusSecondary);
  }

  private final class Preferences extends GraphSettingsChangedListenerAdapter {
    @Override
    public void autoLayoutChanged(GraphLayoutSettings layout) {
      if (!layout.getAutomaticLayouting()) {
        cancelAutomaticLayout();
      }
    }

    @Override
    public void focusSideChanged(GraphSettings settings) {
      if (!settings.isSync() && settings.getDiffViewMode() == EDiffViewMode.NORMAL_VIEW) {
        invalidateSearch();
      }
    }

    @Override
    public void diffViewModeChanged(GraphSettings settings) {
      finishAnimation();
      clearHover();
      invalidateSearch();
      updateMatchCommands();
    }

    @Override
    public void graphSyncChanged(GraphSettings settings) {
      setSynchronized(settings.isSync());
      if (synchronizedViews) {
        relink();
      }
    }

    @Override
    public void proximityBrowsingChanged(GraphProximityBrowsingSettings proximity) {
      if (changingVisibility) {
        return;
      }
      flushSelection();
      if (proximity.getProximityBrowsing()) {
        if (!updateProximity(activeView())) {
          refreshExpansionCounts();
        }
      } else {
        restoreVisibility(proximity);
      }
    }

    @Override
    public void proximityBrowsingFrozenChanged(GraphProximityBrowsingSettings proximity) {
      if (!proximity.getProximityBrowsingFrozen()) {
        updateProximity(activeView());
      }
    }

    @Override
    public void proximityBrowsingDepthsChanged(
        GraphProximityBrowsingSettings proximity, boolean parentsChanged, boolean childrenChanged) {
      updateProximity(activeView());
    }

    @Override
    public void drawBendsChanged(GraphSettings settings) {
      for (var role : DISPLAYED) {
        view(role).setDrawBends(settings.getDrawBends());
      }
    }

    @Override
    public void showScrollbarsChanged(GraphSettings settings) {
      boolean show = settings.getShowScrollbars();
      for (var role : DISPLAYED) {
        var canvas = view(role).canvas;
        canvas.setHorizontalScrollBarPolicy(
            show
                ? ScrollPaneConstants.HORIZONTAL_SCROLLBAR_ALWAYS
                : ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        canvas.setVerticalScrollBarPolicy(
            show
                ? ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS
                : ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
      }
    }

    @Override
    public void mouseWheelActionChanged(GraphMouseSettings mouse) {
      boolean zoom = mouse.getMouseWheelAction() == MouseWheelAction.ZOOM;
      for (var role : DISPLAYED) {
        var canvas = view(role).canvas;
        canvas.setMouseWheelBehavior(zoom ? MouseWheelBehaviors.ZOOM : MouseWheelBehaviors.SCROLL);
        canvas.setMouseWheelZoomFactor(1 + 0.02 * Math.max(1, mouse.getZoomSensitivity()));
        canvas.setMouseWheelScrollFactor(0.6 * Math.max(1, mouse.getScrollSensitivity()));
      }
    }

    @Override
    public void scrollSensitivityChanged(GraphMouseSettings mouse) {
      mouseWheelActionChanged(mouse);
    }

    @Override
    public void zoomSensitivityChanged(GraphMouseSettings mouse) {
      mouseWheelActionChanged(mouse);
    }
  }

  private EGraph activeView() {
    SwingGraphView.requireEdt();
    if (settings == null) {
      throw new IllegalStateException("Graph settings not bound");
    }
    return GraphViewCommands.activeView(settings, viewData);
  }

  @Override
  public void changeSelection(GraphSelector action) {
    SwingGraphView.requireEdt();
    flushSelection();
    var target = GraphViewCommands.selectionTarget(settings, viewData);
    var proximity = settings.getProximitySettings();
    boolean frozen = proximity.getProximityBrowsing() && proximity.getProximityBrowsingFrozen();
    if (target == EGraph.COMBINED_GRAPH) {
      List<CombinedViewNode> combined = new ArrayList<>(nodes.size());
      for (SuperViewNode node : nodes) {
        combined.add(node.getCombinedNode());
      }
      applySelection(action, combined, frozen);
    } else {
      var side = target == EGraph.PRIMARY_GRAPH ? ESide.PRIMARY : ESide.SECONDARY;
      List<SingleViewNode> single = new ArrayList<>();
      for (SuperViewNode node : nodes) {
        var raw = node.getCombinedNode().getRawNode(side);
        if (raw != null) {
          single.add(raw);
        }
      }
      applySelection(action, single, frozen);
    }
    flushSelection();
  }

  private static <N extends IViewNode<?> & IGraphNode<N>> void applySelection(
      GraphSelector action, List<N> nodes, boolean frozen) {
    var selected = action.select(nodes, IViewNode::isSelected, n -> !frozen || n.isVisible());
    for (N node : nodes) {
      boolean select = selected.contains(node);
      if (node.isSelected() != select) {
        node.setSelected(select);
      }
    }
  }

  void colorNodes(Predicate<IViewNode<?>> target, Color color) {
    SwingGraphView.requireEdt();
    if (color == null || viewData == null) {
      return;
    }
    flushSelection();
    var roles = synchronizedViews ? DISPLAYED : List.of(activeView());
    for (var node : nodes) {
      for (var role : roles) {
        var raw = nodeIn(node.getCombinedNode(), role);
        if (raw != null && target.test(raw)) {
          raw.setColor(color);
        }
      }
    }
  }

  void resetNodeColors(FunctionMatchData match) {
    SwingGraphView.requireEdt();
    for (var node : nodes) {
      var pair = node.getCombinedNode();
      if (pair instanceof RawCombinedFunction) {
        GraphPresentation.colorizeFunctions((RawCombinedFunction) pair);
      } else {
        GraphPresentation.colorizeBasicBlocks(match, (RawCombinedBasicBlock) pair);
      }
    }
  }

  CriteriaFactory selectionCriteria() {
    return new CriteriaFactory(this::nodeColors, this::nodeText);
  }

  private List<Color> nodeColors() {
    SwingGraphView.requireEdt();
    var colors = new LinkedHashSet<Color>();
    for (var node : nodes) {
      var pair = node.getCombinedNode();
      colors.add(pair.getColor());
      for (var side : ESide.values()) {
        var raw = pair.getRawNode(side);
        if (raw != null) {
          colors.add(raw.getColor());
        }
      }
    }
    return List.copyOf(colors);
  }

  void selectVisible(EGraph role) {
    flushSelection();
    for (var item : view(role).canvas.getGraph().getNodes()) {
      var node = (IViewNode<?>) item.getTag();
      if (!node.isSelected()) {
        node.setSelected(true);
      }
    }
    flushSelection();
  }

  String selectedText(EGraph role) {
    flushSelection();
    var text = new StringBuilder();
    for (var shared : nodes) {
      var node = nodeIn(shared.getCombinedNode(), role);
      if (node != null && node.isSelected()) {
        text.append(nodeText(node)).append("\n\n");
      }
    }
    return text.toString();
  }

  private String nodeText(IViewNode<?> node) {
    var role = EGraph.COMBINED_GRAPH;
    if (node instanceof SingleViewNode) {
      role =
          ((SingleViewNode) node).getSide() == ESide.PRIMARY
              ? EGraph.PRIMARY_GRAPH
              : EGraph.SECONDARY_GRAPH;
    }
    var text = new StringJoiner("\n");
    for (var label : view(role).node(node).getLabels()) {
      if (!SwingGraphView.isExpansionCount(label)) {
        text.add(label.getText());
      }
    }
    return text.toString();
  }

  void selectByCriteria(Predicate<IViewNode<?>> criterion) {
    SwingGraphView.requireEdt();
    flushSelection();
    var active = activeView();
    var target = synchronizedViews ? EGraph.COMBINED_GRAPH : active;
    var proximity = settings.getProximitySettings();
    boolean frozen = proximity.getProximityBrowsing() && proximity.getProximityBrowsingFrozen();
    var selected = new BitSet(nodes.size());
    // Synchronized normal views evaluate each side separately, then select the pair.
    // Do not change selection until all selection-dependent conditions have been evaluated.
    for (int i = 0; i < nodes.size(); i++) {
      var pair = nodes.get(i).getCombinedNode();
      var node = nodeIn(pair, target);
      if (node == null) {
        continue;
      }
      if (frozen && !node.isVisible()) {
        selected.set(i, node.isSelected());
      } else if (active != target) {
        var left = pair.getRawNode(ESide.PRIMARY);
        var right = pair.getRawNode(ESide.SECONDARY);
        selected.set(
            i, (left != null && criterion.test(left)) || (right != null && criterion.test(right)));
      } else {
        selected.set(i, criterion.test(node));
      }
    }
    applyingSelection = true;
    try {
      for (int i = 0; i < nodes.size(); i++) {
        var node = nodeIn(nodes.get(i).getCombinedNode(), target);
        if (node != null && node.isSelected() != selected.get(i)) {
          node.setSelected(selected.get(i));
        }
      }
    } finally {
      applyingSelection = false;
    }
    selectionChanged(target);
  }

  @Override
  public void undoSelection() {
    stepSelection(-1);
  }

  @Override
  public void redoSelection() {
    stepSelection(1);
  }

  private void stepSelection(int delta) {
    SwingGraphView.requireEdt();
    flushSelection();
    if (history != null) {
      restoreSelection(history.position() + delta);
    }
  }

  private void restoreSelection(int index) {
    flushSelection();
    applyingSelection = true;
    try {
      if (!history.restore(index)) {
        return;
      }
      invalidateSelectionSearch();
      for (var node : nodes) {
        node.setSelected(node.getCombinedNode().isSelected());
      }
      updateProximity(activeView());
      views.values().forEach(SwingGraphView::selectIncidentEdges);
      updateMatchCommands();
    } finally {
      applyingSelection = false;
    }
  }

  @Override
  public void selectFunctions(Set<Pair<IAddress, IAddress>> functions) {
    SwingGraphView.requireEdt();
    flushSelection();
    var calls = ((CallGraphViewData) viewData).getCombinedRawGraph();
    for (var function : calls.getNodes()) {
      boolean select =
          functions.contains(
              Pair.make(function.getAddress(ESide.PRIMARY), function.getAddress(ESide.SECONDARY)));
      if (function.isSelected() != select) {
        function.setSelected(select);
      }
    }
    flushSelection();
  }

  SwingGraphSearch createSearchBar() {
    SwingGraphView.requireEdt();
    if (search == null) {
      search = new SwingGraphSearch(this);
    }
    return search;
  }

  @Override
  public void setCaretIntoSearchField() {
    if (search != null) {
      search.focusText();
    }
  }

  @Override
  public void setCaretIntoJumpToAddressField(ESide side) {
    if (search != null) {
      search.focusAddress(side);
    }
  }

  @Override
  public void configureViews() {
    SwingGraphView.requireEdt();
    if (settings == null) {
      throw new IllegalStateException("Graph settings not bound");
    }
    preferences.showScrollbarsChanged(settings);
    for (var role : DISPLAYED) {
      view(role).canvas.setDoubleBuffered(true);
    }
  }

  @Override
  public void applyInitialLayout() throws GraphCreationException {
    if (SwingUtilities.isEventDispatchThread()) {
      initializeProximity();
      layoutInitialViews();
      return;
    }
    var layout =
        ViewTabPanelInitializer.onEdt(
            () -> {
              initializeProximity();
              return settings != null && settings.getLayoutSettings().getAutomaticLayouting()
                  ? prepareLayout(DISPLAYED)
                  : null;
            });
    if (layout != null) {
      layout.execute();
      ViewTabPanelInitializer.onEdt(
          () -> {
            if (settings != null && settings.getLayoutSettings().getAutomaticLayouting()) {
              finishLayout(layout, DISPLAYED);
            }
          });
    }
  }

  private SwingGraphLayout prepareLayout(List<EGraph> independent) {
    return prepareLayout(
        independent, SwingGraphLayout.create(settings.getLayoutSettings(), synchronizedViews));
  }

  private SwingGraphLayout prepareLayout(List<EGraph> independent, ILayoutAlgorithm algorithm) {
    finishAnimation();
    flushSelection();
    var targets = new ArrayList<SwingGraphView>();
    if (synchronizedViews) {
      sizeNodes();
      targets.add(view(EGraph.SUPER_GRAPH));
      targets.add(view(EGraph.COMBINED_GRAPH));
    } else {
      independent.forEach(role -> targets.add(view(role)));
    }
    return new SwingGraphLayout(
        views.values(), targets, algorithm, synchronizedViews ? view(EGraph.COMBINED_GRAPH) : null);
  }

  private boolean finishLayout(SwingGraphLayout layout, List<EGraph> independent) {
    if (!layout.commit()) {
      return false;
    }
    storeLayout(independent);
    return true;
  }

  private void storeLayout(List<EGraph> independent) {
    if (synchronizedViews) {
      copySharedLayout();
      views.values().forEach(SwingGraphView::storeLayout);
    } else {
      independent.forEach(role -> view(role).storeLayout());
    }
  }

  private void initializeProximity() {
    if (settings == null || nodes.isEmpty()) {
      return;
    }
    var proximity = settings.getProximitySettings();
    int threshold = proximity.getAutoProximityBrowsingActivationThreshold();
    if (!proximity.getProximityBrowsing() && (threshold <= 0 || nodes.size() < threshold)) {
      return;
    }

    // Configure the first range before automatic layout, not once per pane or match edit.
    changingVisibility = true;
    try {
      proximity.setProximityBrowsing(true);
    } finally {
      changingVisibility = false;
    }
    var seeds = new ArrayList<IViewNode<?>>();
    for (var shared : nodes) {
      if (shared.getCombinedNode().isSelected()) {
        seeds.add(shared.getCombinedNode());
      }
    }
    if (seeds.isEmpty()) {
      seeds.add(startNode());
    }
    var range = neighborhood(EGraph.COMBINED_GRAPH, seeds);
    applyVisibility(EGraph.COMBINED_GRAPH, true, range::contains);
  }

  // Prefer a function entry or a small connected matched call. A graph without
  // either still needs a visible starting point, including a secondary-only flow.
  private CombinedViewNode startNode() {
    for (var side : ESide.values()) {
      CombinedViewNode first = null;
      for (var shared : nodes) {
        var pair = shared.getCombinedNode();
        var node = pair.getRawNode(side);
        if (node == null) {
          continue;
        }
        if (node instanceof RawBasicBlock) {
          if (node.getAddress().equals(((RawBasicBlock) node).getFunctionAddr())) {
            return pair;
          }
        } else if (pair.getRawNode(ESide.PRIMARY) != null
            && pair.getRawNode(ESide.SECONDARY) != null
            && node.getParents().size() + node.getChildren().size() == 3
            && (first == null || node.getAddress().compareTo(first.getAddress(side)) < 0)) {
          first = pair;
        }
      }
      if (first != null) {
        return first;
      }
    }
    return nodes.get(0).getCombinedNode();
  }

  private Set<IViewNode<?>> neighborhood(EGraph role, List<IViewNode<?>> seeds) {
    var proximity = settings.getProximitySettings();
    return view(role)
        .neighborhood(
            seeds,
            proximity.getProximityBrowsingParents(),
            proximity.getProximityBrowsingChildren());
  }

  private void refreshExpansionCounts() {
    boolean enabled = settings != null && settings.getProximitySettings().getProximityBrowsing();
    for (var role : DISPLAYED) {
      view(role).showExpansionCounts(enabled);
    }
  }

  private void expandNeighbors(EGraph source, Set<IViewNode<?>> hidden) {
    // Expanding a neighbor count warns only above the limit, not at equality.
    if (hidden.isEmpty()
        || (hidden.size() > settings.getLayoutSettings().getVisibilityWarningThreshold()
            && !confirmVisibility(source, hidden.size()))) {
      return;
    }
    var role = synchronizedViews ? EGraph.COMBINED_GRAPH : source;
    if (applyVisibility(
            role,
            synchronizedViews,
            node ->
                node.isVisible()
                    || hidden.contains(
                        synchronizedViews ? nodeIn((CombinedViewNode) node, source) : node))
        && settings.getLayoutSettings().getAutomaticLayouting()) {
      relayout(List.of(role));
    }
  }

  private boolean updateProximity(EGraph source) {
    if (settings == null || changingVisibility) {
      return false;
    }
    var proximity = settings.getProximitySettings();
    if (!proximity.getProximityBrowsing() || proximity.getProximityBrowsingFrozen()) {
      return false;
    }
    var role = synchronizedViews ? EGraph.COMBINED_GRAPH : source;
    var seeds = new ArrayList<IViewNode<?>>();
    for (var node : nodes) {
      var raw = nodeIn(node.getCombinedNode(), role);
      if (raw != null && raw.isSelected()) {
        seeds.add(raw);
      }
    }
    if (seeds.isEmpty()) {
      return false;
    }
    var range = neighborhood(role, seeds);
    boolean changed =
        confirmExpansion(role, range.size() - view(role).canvas.getGraph().getNodes().size())
            && applyVisibility(role, synchronizedViews, range::contains);
    if (changed && settings.getLayoutSettings().getAutomaticLayouting()) {
      relayout(List.of(role));
    }
    return changed;
  }

  private boolean confirmExpansion(EGraph role, int increase) {
    int threshold = settings.getLayoutSettings().getVisibilityWarningThreshold();
    if (increase <= 0 || threshold <= 0 || increase < threshold) {
      return true;
    }
    return confirmVisibility(role, increase);
  }

  private boolean confirmVisibility(EGraph role, int increase) {
    return CMessageBox.showYesNoQuestion(
                SwingUtilities.getWindowAncestor(view(role).canvas),
                "This will show "
                    + increase
                    + " more "
                    + (increase == 1 ? "node" : "nodes")
                    + ". Continue?")
            == JOptionPane.YES_OPTION
        && !views.isEmpty();
  }

  private void restoreVisibility(GraphProximityBrowsingSettings proximity) {
    var role = synchronizedViews ? EGraph.COMBINED_GRAPH : activeView();
    var graph = view(role).canvas.getGraph();
    int hidden = 0;
    for (var shared : nodes) {
      var node = nodeIn(shared.getCombinedNode(), role);
      if (node != null && !node.isVisible()) {
        hidden++;
      }
    }
    // On deactivation BinDiff's legacy edge filter counted the currently visible edges.
    if (hidden > 0
        && graph.getEdges().size() >= settings.getLayoutSettings().getVisibilityWarningThreshold()
        && !confirmVisibility(role, hidden)) {
      changingVisibility = true;
      try {
        proximity.setProximityBrowsing(true);
      } finally {
        changingVisibility = false;
      }
      return;
    }
    if (applyVisibility(EGraph.COMBINED_GRAPH, true, node -> true)) {
      relayout(DISPLAYED);
    }
  }

  // Project combined membership onto both sides and the shared layout in one pass.
  // A bulk operation must not rescan every selected block once per hidden node.
  private boolean applyVisibility(EGraph role, boolean all, Predicate<IViewNode<?>> visible) {
    finishAnimation();
    boolean changed = false;
    changingVisibility = true;
    try {
      for (var shared : nodes) {
        var pair = shared.getCombinedNode();
        var node = nodeIn(pair, role);
        if (node == null) {
          continue;
        }
        boolean show = visible.test(node);
        changed |= node.isVisible() != show;
        node.setVisible(show);
        if (all) {
          changed |= shared.isVisible() != show;
          shared.setVisible(show);
          for (var side : ESide.values()) {
            var peer = pair.getRawNode(side);
            if (peer != null) {
              changed |= peer.isVisible() != show;
              peer.setVisible(show);
            }
          }
        }
      }
    } finally {
      changingVisibility = false;
    }
    if (changed) {
      refreshVisibility();
      if (all) {
        views.values().forEach(SwingGraphView::selectIncidentEdges);
      } else {
        view(role).selectIncidentEdges();
      }
    }
    return changed;
  }

  private boolean revealNode(EGraph role, IViewNode<?> raw) {
    if (settings == null || !settings.getProximitySettings().getProximityBrowsing()) {
      raw.setVisible(true);
      return true;
    }
    if (synchronizedViews && role != EGraph.COMBINED_GRAPH) {
      for (var shared : nodes) {
        if (nodeIn(shared.getCombinedNode(), role) == raw) {
          raw = shared.getCombinedNode();
          role = EGraph.COMBINED_GRAPH;
          break;
        }
      }
    }
    var range = neighborhood(role, List.of(raw));
    int increase = (int) range.stream().filter(node -> !node.isVisible()).count();
    if (!confirmExpansion(role, increase)) {
      return false;
    }
    if (applyVisibility(role, synchronizedViews, node -> node.isVisible() || range.contains(node))
        && settings.getLayoutSettings().getAutomaticLayouting()) {
      // A search jump needs the final coordinates before centering on its target.
      cancelAutomaticLayout();
      var independent = List.of(role);
      var request = prepareLayout(independent);
      if (!calculateLayout(request) || !finishLayout(request, independent)) {
        return false;
      }
    }
    return true;
  }

  private void relink() {
    boolean combined = settings.getDiffViewMode() == EDiffViewMode.COMBINED_VIEW;
    applyingSelection = true;
    try {
      synchronizeSelection(EGraph.COMBINED_GRAPH, !combined);
      if (history != null) {
        history.relink(combined);
      }
    } finally {
      applyingSelection = false;
    }
    if (settings.getProximitySettings().getProximityBrowsing()) {
      applyVisibility(
          EGraph.COMBINED_GRAPH,
          true,
          node -> {
            var pair = (CombinedViewNode) node;
            var left = pair.getRawNode(ESide.PRIMARY);
            var right = pair.getRawNode(ESide.SECONDARY);
            return combined
                ? pair.isVisible()
                : left != null && left.isVisible() || right != null && right.isVisible();
          });
    }
    updateMatchCommands();
    relayout(DISPLAYED);
    // Subsequent synchronized pans propagate deltas, so remove any old camera offset now.
    var camera = settings.getFocus() == ESide.PRIMARY ? primary : secondary;
    if (camera.source.getGraph().getNodes().size() > 0
        && camera.target.getGraph().getNodes().size() > 0) {
      moving = true;
      try {
        camera.target.zoomTo(camera.source.getZoom(), camera.source.getCenter());
      } finally {
        moving = false;
      }
    }
  }

  private void relayout(List<EGraph> independent) {
    if (!settings.getLayoutSettings().getAutomaticLayouting()) {
      for (var role : synchronizedViews ? DISPLAYED : independent) {
        var pane = view(role);
        pane.canvas.growContentBounds(pane.graphBounds());
      }
      return;
    }
    if (view(activeView()).canvas.isShowing()) {
      scheduleLayout(independent);
    } else if (independent.size() == 1) {
      layout(independent.get(0));
    } else {
      layoutInitialViews();
    }
  }

  private void cancelAutomaticLayout() {
    if (pendingLayout != null) {
      pendingLayout.request.cancel();
      pendingLayout = null;
    }
  }

  AutomaticLayout scheduleLayout(List<EGraph> independent) {
    SwingGraphView.requireEdt();
    // Flushing a queued selection can itself schedule a proximity update.
    flushSelection();
    if (pendingLayout != null) {
      // Recalculate every affected independent pane, not just the most recent selection.
      var roles = EnumSet.copyOf(pendingLayout.roles);
      roles.addAll(independent);
      independent = List.copyOf(roles);
      cancelAutomaticLayout();
    }
    var worker = new AutomaticLayout(independent, prepareLayout(independent));
    pendingLayout = worker;
    worker.execute();
    return worker;
  }

  final class AutomaticLayout extends SwingWorker<Void, Void> {
    private final List<EGraph> roles;
    private final SwingGraphLayout request;

    AutomaticLayout(List<EGraph> roles, SwingGraphLayout request) {
      this.roles = roles;
      this.request = request;
    }

    @Override
    protected Void doInBackground() {
      request.execute();
      return null;
    }

    @Override
    protected void done() {
      if (pendingLayout != this) {
        return;
      }
      pendingLayout = null;
      try {
        get();
        if (finishLayout(request, roles)) {
          fitAfterLayout(roles);
        }
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
      } catch (ExecutionException failure) {
        CMessageBox.showError(
            SwingUtilities.getWindowAncestor(view(activeView()).canvas),
            "Could not lay out graph: " + failure.getCause().getMessage());
      }
    }
  }

  private void layoutInitialViews() {
    if (!settings.getLayoutSettings().getAutomaticLayouting()) {
      return;
    }
    if (synchronizedViews) {
      layout(EGraph.COMBINED_GRAPH);
      return;
    }
    for (var role : DISPLAYED) {
      if (view(role).canvas.getGraph().getNodes().size() > 0) {
        layout(role);
      }
    }
  }

  @Override
  public void focusCallGraph(IAddress primaryAddress) {
    jumpToAddress(ESide.PRIMARY, primaryAddress);
  }

  void onSearchResultsChanged(Consumer<Boolean> listener) {
    resultsChanged = listener;
  }

  void setTabActive(boolean active) {
    if (!active && !views.isEmpty()) {
      finishAnimation();
      clearHover();
    }
    if (search != null) {
      search.setActive(active);
    }
  }

  @Override
  public void setSearchOption(SearchOption option, boolean enabled) {
    if (enabled ? options.add(option) : options.remove(option)) {
      invalidateSearch();
    }
  }

  private void invalidateSearch() {
    query = null;
    if (matches != null) {
      matches = null;
      views.values().forEach(SwingGraphView::clearSearch);
    }
    if (search != null) {
      search.resetFeedback();
    }
    if (resultsChanged != null) {
      resultsChanged.accept(false);
    }
  }

  @Override
  public void clearSearch() {
    invalidateSearch();
    if (search != null) {
      search.clear();
    }
  }

  @Override
  public void showSearchResults() {
    if (search != null && matches != null && matches.current() != null) {
      search.showResults();
    }
  }

  private String searchableLabel(CombinedViewNode pair, ESide side) {
    var raw = pair.getRawNode(side);
    var owner = settings.getDiffViewMode() == EDiffViewMode.COMBINED_VIEW ? pair : raw;
    if (options.contains(SearchOption.VISIBLE_ONLY) && !owner.isVisible()
        || options.contains(SearchOption.SELECTED_ONLY) && !owner.isSelected()) {
      return null;
    }
    return view(side == ESide.PRIMARY ? EGraph.PRIMARY_GRAPH : EGraph.SECONDARY_GRAPH)
        .node(raw)
        .getLabels()
        .getItem(0)
        .getText();
  }

  boolean findText(String text, boolean previous, boolean zoom) {
    SwingGraphView.requireEdt();
    if (viewData == null) {
      return false;
    }
    flushSelection();
    if (text.isEmpty()) {
      invalidateSearch();
      return true;
    }
    if (!text.equals(query)) {
      invalidateSearch();
      var target = GraphViewCommands.selectionTarget(settings, viewData);
      ESide onlySide =
          target == EGraph.COMBINED_GRAPH
              ? null
              : target == EGraph.PRIMARY_GRAPH ? ESide.PRIMARY : ESide.SECONDARY;
      matches = new GraphSearcher(text, options, nodes, onlySide, this::searchableLabel);
      query = text;
      // The searcher emits each node's primary then secondary occurrences in line order.
      var hits = matches.results();
      for (int start = 0; start < hits.size(); ) {
        var hit = hits.get(start);
        var pair = hit.getNode();
        var side = hit.getSide();
        int end = start + 1;
        while (end < hits.size()
            && hits.get(end).getNode() == pair
            && hits.get(end).getSide() == side) {
          end++;
        }
        var marks = new SearchLabelStyle(hits.subList(start, end));
        if (synchronizedViews || target != EGraph.COMBINED_GRAPH) {
          view(side == ESide.PRIMARY ? EGraph.PRIMARY_GRAPH : EGraph.SECONDARY_GRAPH)
              .highlightText(pair.getRawNode(side), 0, marks);
        }
        if (target == EGraph.COMBINED_GRAPH) {
          int column = side == ESide.SECONDARY && pair.getRawNode(ESide.PRIMARY) != null ? 1 : 0;
          view(target).highlightText(pair, column, marks);
        }
        start = end;
      }
      if (resultsChanged != null) {
        resultsChanged.accept(matches.current() != null);
      }
    } else {
      matches.advance(previous);
    }
    return matches.current() != null && focusHit(matches.current(), zoom);
  }

  JTable searchResultsTable() {
    var source = matches;
    return SearchResultsDialog.createTable(
        source.results(),
        hit -> {
          flushSelection();
          if (source == matches && viewData != null) {
            source.select(hit);
            focusHit(hit, false);
          }
        });
  }

  private boolean focusHit(SearchResult hit, boolean zoom) {
    var pair = hit.getNode();
    var target = activeView();
    if (target != EGraph.COMBINED_GRAPH && synchronizedViews) {
      var side = hit.getSide() == ESide.PRIMARY ? EGraph.PRIMARY_GRAPH : EGraph.SECONDARY_GRAPH;
      var canvas = view(side).canvas;
      if (nodeIn(pair, target) == null || canvas.getWidth() > 0 && canvas.getHeight() > 0) {
        target = side;
      }
    }
    return focusNode(target, nodeIn(pair, target), zoom);
  }

  private static IViewNode<?> nodeIn(CombinedViewNode pair, EGraph role) {
    if (role == EGraph.COMBINED_GRAPH) {
      return pair;
    }
    return pair.getRawNode(role == EGraph.PRIMARY_GRAPH ? ESide.PRIMARY : ESide.SECONDARY);
  }

  boolean jumpToAddress(ESide side, IAddress address) {
    SwingGraphView.requireEdt();
    if (viewData == null || viewData.getRawGraph(side) == null) {
      return false;
    }
    boolean combined = settings.getDiffViewMode() == EDiffViewMode.COMBINED_VIEW;
    EGraph role =
        combined
            ? EGraph.COMBINED_GRAPH
            : side == ESide.PRIMARY ? EGraph.PRIMARY_GRAPH : EGraph.SECONDARY_GRAPH;
    if (viewData instanceof CallGraphViewData) {
      var call = (CallGraphViewData) viewData;
      var function = call.getRawGraph(side).getFunction(address);
      if (function == null) {
        return false;
      }
      IViewNode<?> raw = function;
      if (combined) {
        var other = function.getMatchedFunctionAddress();
        raw =
            call.getCombinedRawGraph()
                .getCombinedFunction(
                    side == ESide.PRIMARY ? address : other,
                    side == ESide.SECONDARY ? address : other);
      }
      return focusNode(role, raw, true);
    }
    // Flow addresses can identify any instruction in a block, not just its first line.
    for (var node : nodes) {
      var pair = node.getCombinedNode();
      var block = (RawBasicBlock) pair.getRawNode(side);
      if (block != null && block.getInstruction(address) != null) {
        return focusNode(role, combined ? pair : block, true);
      }
    }
    return false;
  }

  boolean focusNode(EGraph role, IViewNode<?> raw, boolean zoomToFit) {
    finishAnimation();
    var pane = view(role);
    var item = pane.node(raw);
    if (item == null) {
      return false;
    }
    if (!raw.isVisible() && !revealNode(role, raw)) {
      return false;
    }
    cancelInitialFit();
    var canvas = pane.canvas;
    if (waitForSize(canvas, () -> focusNode(role, raw, zoomToFit))) {
      return true;
    }
    var bounds = item.getLayout();
    double zoom = canvas.getZoom();
    if (zoomToFit) {
      double fit = Double.POSITIVE_INFINITY;
      for (var side : cameraPanes(role)) {
        fit = Math.min(fit, fitScale(side.canvas, bounds.toRectD()));
      }
      zoom = Math.min(MAX_ZOOM, 0.95 * fit);
    }
    navigate(role, bounds.getCenter(), zoom);
    return true;
  }

  // Adding a tab may enqueue layout. Wait for a usable viewport, not an arbitrary delay.
  private boolean waitForSize(GraphComponent canvas, Runnable action) {
    var size = canvas.getInnerSize();
    if (size.getWidth() > 0 && size.getHeight() > 0) {
      return false;
    }
    if (pendingFit == null) {
      pendingFit =
          new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
              if (pendingFit == this) {
                cancelInitialFit();
                action.run();
              }
            }
          };
      canvas.addComponentListener(pendingFit);
    }
    return true;
  }

  @Override
  public void centerInitialGraphs() {
    SwingGraphView.requireEdt();
    for (var role : DISPLAYED) {
      var canvas = view(role).canvas;
      if (canvas.getGraph().getNodes().size() > 0
          && waitForSize(canvas, this::centerInitialGraphs)) {
        return;
      }
    }
    cancelInitialFit();
    fit(EGraph.PRIMARY_GRAPH);
    if (!synchronizedViews) {
      fit(EGraph.SECONDARY_GRAPH);
    }
    fit(EGraph.COMBINED_GRAPH);
  }

  private void cancelInitialFit() {
    if (pendingFit != null) {
      for (var role : DISPLAYED) {
        view(role).canvas.removeComponentListener(pendingFit);
      }
      pendingFit = null;
    }
  }

  @Override
  public void doLayout(EGraphLayout layout) {
    flushSelection();
    cancelAutomaticLayout();
    var role = activeView();
    settings.getLayoutSettings().setDefaultGraphLayout(layout);
    var request = prepareLayout(List.of(role));
    if (calculateLayout(request) && !views.isEmpty()) {
      applyLayout(role, request, animationSpeed(role));
    }
  }

  private void fitAfterLayout(List<EGraph> roles) {
    if (synchronizedViews) {
      // A synchronized layout also moved the graph behind the other view mode.
      centerInitialGraphs();
    } else {
      roles.forEach(this::fit);
    }
  }

  Transition applyLayout(EGraph role, SwingGraphLayout request, int speed) {
    SwingGraphView.requireEdt();
    finishAnimation();
    if (speed < 1 || speed > 10) {
      if (finishLayout(request, List.of(role))) {
        fitAfterLayout(List.of(role));
      }
      return null;
    }
    var duration = Duration.ofMillis(100L * speed);
    var animation = request.animation(duration);
    if (animation != null) {
      // Drive the tighter pane and let the existing camera listener mirror its world view.
      boolean linked = synchronizedViews && role != EGraph.COMBINED_GRAPH;
      var bounds = request.bounds(view(linked ? EGraph.SUPER_GRAPH : role));
      if (bounds.getWidth() > 0 && bounds.getHeight() > 0) {
        double scale = Double.POSITIVE_INFINITY;
        GraphComponent anchor = null;
        for (var candidate :
            linked ? List.of(EGraph.PRIMARY_GRAPH, EGraph.SECONDARY_GRAPH) : List.of(role)) {
          var canvas = view(candidate).canvas;
          double fit = fitScale(canvas, bounds);
          if (fit < scale) {
            scale = fit;
            anchor = canvas;
          }
        }
        if (anchor != null) {
          var target =
              RectD.fromCenter(
                  bounds.getCenter(), new SizeD(bounds.getWidth() / .95, bounds.getHeight() / .95));
          animation =
              IAnimation.createParallelAnimation(
                  animation, new ViewportAnimation(anchor, target, duration));
        }
      }
      transition = new Transition(role, animation, duration);
      transition.start();
    }
    return transition;
  }

  void finishAnimation() {
    if (transition != null) {
      transition.advance(1);
    }
  }

  // A single clock drives both layouts and their projected side views. Only the final
  // geometry is written to the model, even if a second command interrupts the animation.
  final class Transition {
    // A camera-only transition never writes geometry or fits the graph on completion.
    private final EGraph layoutRole;
    private final IAnimation animation;
    private final Timer timer;
    private long start;

    Transition(EGraph layoutRole, IAnimation animation, Duration duration) {
      this.layoutRole = layoutRole;
      this.animation = animation;
      timer =
          new Timer(
              16, event -> advance((double) (System.nanoTime() - start) / duration.toNanos()));
    }

    void start() {
      try {
        animation.initialize();
      } catch (RuntimeException | Error failure) {
        transition = null;
        throw failure;
      }
      start = System.nanoTime();
      timer.start();
      advance(0);
    }

    void advance(double time) {
      if (transition != this) {
        return;
      }
      boolean done = time >= 1;
      try {
        moving = layoutRole == null;
        animation.animate(done ? 1 : time * time * (3 - 2 * time));
        if (!done
            && layoutRole != null
            && synchronizedViews
            && layoutRole != EGraph.COMBINED_GRAPH) {
          copySharedLayout();
        }
      } catch (RuntimeException | Error failure) {
        stop();
        throw failure;
      } finally {
        moving = false;
      }
      if (done) {
        stop();
        if (layoutRole != null) {
          storeLayout(List.of(layoutRole));
          fitAfterLayout(List.of(layoutRole));
        }
      }
    }

    void stop() {
      timer.stop();
      transition = null;
      animation.cleanUp();
    }
  }

  boolean calculateLayout(SwingGraphLayout request) {
    var canvas = view(activeView()).canvas;
    if (canvas.isShowing()) {
      var window = SwingUtilities.getWindowAncestor(canvas);
      var dialog =
          new CUnlimitedProgressDialog(
              window,
              Constants.DEFAULT_WINDOW_TITLE,
              "Calculating the new graph layout...",
              request);
      dialog.setVisible(true);
      if (dialog.wasCanceled()) {
        return false;
      }
      if (dialog.getException() != null) {
        CMessageBox.showError(
            window, "Could not lay out graph: " + dialog.getException().getMessage());
        return false;
      }
    } else {
      request.execute();
    }
    return true;
  }

  @Override
  public void fitGraphContentToView() {
    fitGraphContentToView(activeView());
  }

  void fitGraphContentToView(EGraph role) {
    cancelInitialFit();
    fit(role);
  }

  void layout(EGraph source) {
    if (settings == null) {
      throw new IllegalStateException("Graph settings not bound");
    }
    layout(source, SwingGraphLayout.create(settings.getLayoutSettings(), synchronizedViews));
  }

  private void sizeNodes() {
    nodes.forEach(this::sizeNode);
  }

  private void sizeNode(SuperViewNode raw) {
    var left = view(EGraph.PRIMARY_GRAPH);
    var right = view(EGraph.SECONDARY_GRAPH);
    var combined = view(EGraph.COMBINED_GRAPH);
    var shared = view(EGraph.SUPER_GRAPH);
    var pair = raw.getCombinedNode();
    INode a = left.node(pair.getRawNode(ESide.PRIMARY));
    INode b = right.node(pair.getRawNode(ESide.SECONDARY));
    double width =
        Math.max(
            a == null ? 0 : a.getLayout().getWidth(), b == null ? 0 : b.getLayout().getWidth());
    double height =
        Math.max(
            a == null ? 0 : a.getLayout().getHeight(), b == null ? 0 : b.getLayout().getHeight());
    shared.size(shared.node(raw), width, height);
    if (a != null) {
      left.size(a, width, height);
    }
    if (b != null) {
      right.size(b, width, height);
    }
    combined.size(
        combined.node(pair),
        a != null && b != null ? 2 * width + SwingGraphView.COLUMN_GAP : width,
        height);
  }

  void setSynchronized(boolean enabled) {
    SwingGraphView.requireEdt();
    finishAnimation();
    flushSelection();
    if (enabled != synchronizedViews) {
      cancelAutomaticLayout();
      views.values().forEach(SwingGraphView::invalidateLayout);
      invalidateSearch();
      synchronizedViews = enabled;
      mirrorHover(hoverSource);
    }
  }

  // A clear followed by many additions is one user action, not one traversal per item.
  private void queueSelection(EGraph source) {
    if (applyingSelection || pendingSelection == source) {
      return;
    }
    if (pendingSelection != null) {
      if (synchronizedViews) {
        // Flushing the previous source here would overwrite the new source's edit.
        pendingSelection = source;
        return;
      }
      flushSelection();
    }
    pendingSelection = source;
    SwingUtilities.invokeLater(this::flushSelection);
  }

  private void invalidateSelectionSearch() {
    if (options.contains(SearchOption.SELECTED_ONLY)) {
      invalidateSearch();
    }
  }

  private void flushSelection() {
    if (pendingSelection != null) {
      selectionChanged(pendingSelection);
    }
  }

  /** Called once per completed selection, not while a multi-selection is being assembled. */
  void selectionChanged(EGraph source) {
    SwingGraphView.requireEdt();
    if (source == EGraph.SUPER_GRAPH) {
      throw new IllegalArgumentException("The shared layout is not an input view");
    }
    invalidateSelectionSearch();
    SwingGraphView owner = view(source);
    pendingSelection = null;
    if (synchronizedViews) {
      applyingSelection = true;
      try {
        synchronizeSelection(source, false);
      } finally {
        applyingSelection = false;
      }
    } else {
      owner.selectIncidentEdges();
    }
    updateProximity(source);
    if (history != null) {
      history.record();
    }
    updateMatchCommands();
  }

  private void synchronizeSelection(EGraph source, boolean mergeSides) {
    for (SuperViewNode raw : nodes) {
      CombinedViewNode pair = raw.getCombinedNode();
      var left = pair.getRawNode(ESide.PRIMARY);
      var right = pair.getRawNode(ESide.SECONDARY);
      // A single-side selection must preserve unmatched selections on the opposite side.
      boolean selected;
      if (mergeSides) {
        selected = left != null && left.isSelected() || right != null && right.isSelected();
      } else if (source == EGraph.COMBINED_GRAPH) {
        selected = pair.isSelected();
      } else if (right == null || (left != null && source == EGraph.PRIMARY_GRAPH)) {
        selected = left.isSelected();
      } else {
        selected = right.isSelected();
      }
      pair.setSelected(selected);
      raw.setSelected(selected);
      if (left != null) {
        left.setSelected(selected);
      }
      if (right != null) {
        right.setSelected(selected);
      }
    }
    views.values().forEach(SwingGraphView::selectIncidentEdges);
  }

  void layout(EGraph source, ILayoutAlgorithm algorithm) {
    SwingGraphView.requireEdt();
    var roles = List.of(source);
    var request = prepareLayout(roles, algorithm);
    request.execute();
    finishLayout(request, roles);
  }

  private void copySharedLayout() {
    var shared = view(EGraph.SUPER_GRAPH);
    var left = view(EGraph.PRIMARY_GRAPH);
    var right = view(EGraph.SECONDARY_GRAPH);
    for (SuperViewNode raw : nodes) {
      INode from = shared.node(raw);
      left.copyPosition(raw.getCombinedNode().getRawNode(ESide.PRIMARY), from);
      right.copyPosition(raw.getCombinedNode().getRawNode(ESide.SECONDARY), from);
    }
    for (var raw : edges) {
      IEdge from = shared.edge(raw);
      left.copyPath(raw.getSingleEdge(ESide.PRIMARY), from);
      right.copyPath(raw.getSingleEdge(ESide.SECONDARY), from);
    }
  }

  private final class Camera implements IEventListener<PropertyChangedEventArgs> {
    private final GraphComponent source;
    private final GraphComponent target;
    private PointD origin;
    private double zoom;

    Camera(EGraph from, EGraph to) {
      source = view(from).canvas;
      target = view(to).canvas;
      origin = source.getViewPoint();
      zoom = source.getZoom();
      source.addViewportChangedListener(this);
    }

    @Override
    public void onEvent(PropertyChangedEventArgs event) {
      PointD before = origin;
      double previous = zoom;
      origin = source.getViewPoint();
      zoom = source.getZoom();
      if (!synchronizedViews
          || moving
          || source.getGraph().getNodes().size() == 0
          || target.getGraph().getNodes().size() == 0) {
        return;
      }
      moving = true;
      try {
        if (zoom != previous) {
          target.zoomTo(zoom, source.getCenter());
        } else {
          PointD peer = target.getViewPoint();
          target.setViewPoint(
              new PointD(
                  peer.getX() + origin.getX() - before.getX(),
                  peer.getY() + origin.getY() - before.getY()));
        }
      } finally {
        moving = false;
      }
    }

    void detach() {
      source.removeViewportChangedListener(this);
    }
  }

  @Override
  public void close() {
    SwingGraphView.requireEdt();
    if (views.isEmpty()) {
      return;
    }
    cancelAutomaticLayout();
    if (transition != null) {
      transition.stop();
    }
    cancelInitialFit();
    pendingSelection = null;
    clearHover();
    peers.clear();
    invalidateSearch();
    resultsChanged = null;
    matchSelectionChanged = null;
    visibilityChanged = null;
    if (search != null) {
      search.dispose();
      search = null;
    }
    if (settings != null) {
      detachFocus();
      settings.removeListener(preferences);
      settings = null;
    }
    if (history != null) {
      history.close();
      history = null;
    }
    primary.detach();
    secondary.detach();
    primary = null;
    secondary = null;
    views.values().forEach(SwingGraphView::close);
    views.clear();
    panels.clear();
    viewData = null;
    nodes.clear();
    edges.clear();
  }
}
