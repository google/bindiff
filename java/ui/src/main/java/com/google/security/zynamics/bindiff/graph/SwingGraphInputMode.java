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

import com.google.common.collect.Sets;
import com.google.common.graph.Traverser;
import com.google.security.zynamics.bindiff.enums.EGraph;
import com.google.security.zynamics.bindiff.resources.Fonts;
import com.yworks.yfiles.geometry.PointD;
import com.yworks.yfiles.graph.GraphItemTypes;
import com.yworks.yfiles.graph.IBend;
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.graph.ILabel;
import com.yworks.yfiles.graph.IModelItem;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.view.ModifierKeys;
import com.yworks.yfiles.view.PointerButtons;
import com.yworks.yfiles.view.PointerEventArgs;
import com.yworks.yfiles.view.input.ClickEventArgs;
import com.yworks.yfiles.view.input.Command;
import com.yworks.yfiles.view.input.GraphViewerInputMode;
import com.yworks.yfiles.view.input.IEventRecognizer;
import com.yworks.yfiles.view.input.IInputModeContext;
import com.yworks.yfiles.view.input.IPositionHandler;
import com.yworks.yfiles.view.input.MoveInputMode;
import com.yworks.yfiles.view.input.TextAreaPlacementPolicy;
import com.yworks.yfiles.view.input.TextEditorInputMode;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.AbstractAction;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/** BinDiff selection gestures on the displayed graph. */
final class SwingGraphInputMode extends GraphViewerInputMode {
  private Function<IModelItem, IPositionHandler> itemDrag;
  private Consumer<PointD> edgeNavigation;

  void onEdgeNavigation(Consumer<PointD> navigation) {
    edgeNavigation = navigation;
  }

  SwingGraphInputMode() {
    // Ctrl-drag on the background extends the node selection.
    setMarqueeSelectableItems(GraphItemTypes.NODE);
    var box = getMarqueeSelectionInputMode();
    box.setEnabled(true);
    box.setBeginRecognizer(
        event ->
            IEventRecognizer.MOUSE_LEFT_DOWN.isRecognized(event)
                && IEventRecognizer.CTRL_IS_DOWN.isRecognized(event));
    box.setExtendSelectionRecognizer(IEventRecognizer.ALWAYS);
    box.setToggleSelectionRecognizer(IEventRecognizer.NEVER);
    box.setSubtractSelectionRecognizer(IEventRecognizer.NEVER);
  }

  void bindItemDrag(Function<IModelItem, IPositionHandler> handler) {
    // A replacement pane is first prepared offscreen and then adopted by the live controller.
    boolean installed = itemDrag != null;
    itemDrag = handler;
    if (installed) {
      return;
    }
    var move = new MoveInputMode();
    move.setPriority(
        Math.min(
                getMarqueeSelectionInputMode().getPriority(),
                getMoveViewportInputMode().getPriority())
            - 1);
    var begin = move.getBeginRecognizer();
    // Test modifiers at the press, not on hover: Ctrl can be pressed without moving the pointer.
    move.setBeginRecognizer(
        e -> {
          if (IEventRecognizer.ALT_IS_DOWN.isRecognized(e)) {
            return false;
          }
          if (IEventRecognizer.CTRL_IS_DOWN.isRecognized(e)) {
            return IEventRecognizer.MOUSE_LEFT_DOWN.isRecognized(e);
          }
          return begin.isRecognized(e)
              && (!(e instanceof PointerEventArgs)
                  || !(dragTarget(((PointerEventArgs) e).getLocation()) instanceof IBend));
        });
    move.setHitTestable((context, location) -> dragTarget(location) != null);
    move.addQueryPositionHandlerListener(
        event -> {
          var point = event.getQueryLocation();
          var item = dragTarget(point);
          if (item instanceof IEdge) {
            event.setPositionHandler(new EdgePress((IEdge) item, point));
          } else if (item != null) {
            event.setPositionHandler(itemDrag.apply(item));
          }
        });
    add(move);
  }

  private IModelItem dragTarget(PointD location) {
    for (var item :
        findItems(
            location,
            new GraphItemTypes[] {
              GraphItemTypes.NODE_LABEL,
              GraphItemTypes.NODE,
              GraphItemTypes.BEND,
              GraphItemTypes.EDGE
            })) {
      if (SwingGraphView.isExpansionCount(item)) {
        return null;
      }
      return item instanceof ILabel ? ((ILabel) item).getOwner() : item;
    }
    return null;
  }

  // As in a click, the release location determines which end of the pressed edge to follow.
  private final class EdgePress implements IPositionHandler {
    private final IEdge edge;
    private final PointD start;

    EdgePress(IEdge edge, PointD start) {
      this.edge = edge;
      this.start = start;
    }

    @Override
    public PointD getLocation() {
      return start;
    }

    @Override
    public void initializeDrag(IInputModeContext context) {}

    @Override
    public void handleMove(IInputModeContext context, PointD original, PointD current) {}

    @Override
    public void cancelDrag(IInputModeContext context, PointD original) {}

    @Override
    public void dragFinished(IInputModeContext context, PointD original, PointD current) {
      var pointer = context.getCanvasComponent().getLastPointerEvent();
      if (pointer != null && getGraph().contains(edge)) {
        followEdge(edge, pointer.getLocation(), pointer.getModifiers(), context);
      }
    }
  }

  private INode nodeAt(PointD location) {
    var target = dragTarget(location);
    return target instanceof INode ? (INode) target : null;
  }

  void bindKeyboard(SwingGraphViews views, EGraph role, Consumer<String> copy) {
    bindTextSelection(copy);
    // The keyboard input mode is installed only on the graph, not the tab's text fields.
    bind(Command.MOVE_LEFT, () -> views.pan(role, -1, 0));
    bind(Command.MOVE_RIGHT, () -> views.pan(role, 1, 0));
    bind(Command.MOVE_UP, () -> views.pan(role, 0, -1));
    bind(Command.MOVE_DOWN, () -> views.pan(role, 0, 1));
    bind(Command.SELECT_ALL, () -> views.selectVisible(role));
    // BinDiff copies displayed text, never the graph clipboard's model objects.
    getAvailableCommands().remove(Command.COPY);
    bind(
        Command.COPY,
        () -> {
          var text = views.selectedText(role);
          if (!text.isEmpty()) {
            copy.accept(text);
          }
        });
    Runnable zoomIn = () -> views.zoom(role, true);
    Runnable zoomOut = () -> views.zoom(role, false);
    Runnable fit = () -> views.fitGraphContentToView(role);
    Runnable selected = () -> views.zoomToSelectedNodes(role);
    bind(Command.INCREASE_ZOOM, zoomIn);
    bind(Command.DECREASE_ZOOM, zoomOut);
    bind(Command.FIT_GRAPH_BOUNDS, fit);
    bind(Command.ZOOM_TO_SELECTION, selected);
    var keyboard = getKeyboardInputMode();
    keyboard.addKeyBinding(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0), fit);
    keyboard.addKeyBinding(KeyStroke.getKeyStroke(KeyEvent.VK_S, 0), selected);
    keyboard.addKeyBinding(KeyStroke.getKeyStroke(KeyEvent.VK_PLUS, 0), zoomIn);
    keyboard.addKeyBinding(
        KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.SHIFT_DOWN_MASK), zoomIn);
    keyboard.addKeyBinding(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, 0), zoomIn);
    keyboard.addKeyBinding(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, 0), zoomOut);
    keyboard.addKeyBinding(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, 0), zoomOut);
  }

  // Labels remain read-only. Use the viewer's own positioning and keyboard handling.
  private void bindTextSelection(Consumer<String> copy) {
    var area =
        new JTextArea() {
          @Override
          public void copy() {
            var text = getSelectedText();
            if (text != null && !text.isEmpty()) {
              copy.accept(text);
            }
          }
        };
    area.setEditable(false);
    // This overlay only exports the selected text through copy(); never accept drops or paste.
    area.setTransferHandler(null);
    area.getInputMap()
        .put(
            KeyStroke.getKeyStroke(KeyEvent.VK_INSERT, InputEvent.CTRL_DOWN_MASK),
            javax.swing.text.DefaultEditorKit.copyAction);
    area.setFont(Fonts.NORMAL_FONT);
    var editor = new TextEditorInputMode(area);
    editor.setAutoStartEditingEnabled(false);
    editor.setSelectingContentEnabled(false);
    editor.setTextAreaPlacementPolicy(TextAreaPlacementPolicy.MOVE_TEXT_AREA);
    editor.setAnchor(PointD.ORIGIN);
    add(editor);
    area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeSelection");
    area.getActionMap()
        .put(
            "closeSelection",
            new AbstractAction() {
              @Override
              public void actionPerformed(ActionEvent event) {
                editor.cancel();
              }
            });
    getClickInputMode()
        .addClickedListener(
            event -> {
              var buttons = event.getPointerButtons();
              if (!buttons.equals(PointerButtons.MOUSE_MIDDLE)
                  && !(buttons.equals(PointerButtons.MOUSE_LEFT)
                      && event.getModifiers().contains(ModifierKeys.ALT))) {
                return;
              }
              var location = event.getLocation();
              var node = nodeAt(location);
              if (node == null) {
                return;
              }
              for (var label : node.getLabels()) {
                var box = label.getLayout().getBounds();
                if (!SwingGraphView.isExpansionCount(label) && box.contains(location, 0)) {
                  event.setHandled(true);
                  editor.setLocation(box.getTopLeft());
                  area.setText(label.getText());
                  editor.setEditing(true);
                  area.setCaretPosition(
                      SearchLabelStyle.caretAt(
                          label.getText(),
                          location.getX() - box.getX(),
                          location.getY() - box.getY()));
                  return;
                }
              }
            });
  }

  private void bind(Command command, Runnable action) {
    getKeyboardInputMode()
        .addCommandBinding(
            command,
            event -> {
              event.setHandled(true);
              action.run();
            });
  }

  // Expansion badges are controls, even when the route passes through their center.
  @Override
  protected boolean shouldSkipHitLabel(IInputModeContext context, ILabel label, PointD location) {
    return !SwingGraphView.isExpansionCount(label)
        && super.shouldSkipHitLabel(context, label, location);
  }

  private void followEdge(
      IEdge edge, PointD location, ModifierKeys modifiers, IInputModeContext context) {
    if (modifiers.contains(ModifierKeys.SHIFT)) {
      setSelected(edge, !getGraphSelection().contains(edge));
    } else if (edge.getSourceNode() != edge.getTargetNode()) {
      var source = edge.getSourcePort().getLocation().toPointD();
      var destination = edge.getTargetPort().getLocation().toPointD();
      double sourceDistance =
          Math.hypot(source.getX() - location.getX(), source.getY() - location.getY());
      double targetDistance =
          Math.hypot(destination.getX() - location.getX(), destination.getY() - location.getY());
      var center =
          (sourceDistance > targetDistance ? edge.getSourceNode() : edge.getTargetNode())
              .getLayout()
              .getCenter();
      if (edgeNavigation == null) {
        var canvas = context.getCanvasComponent();
        canvas.zoomTo(canvas.getZoom(), center);
      } else {
        edgeNavigation.accept(center);
      }
    }
  }

  @Override
  protected void doubleClick(IModelItem item, ClickEventArgs args) {
    // The second Shift-click on an edge toggles it back, even inside the double-click interval.
    if (item instanceof IEdge
        && args.getModifiers().contains(ModifierKeys.SHIFT)
        && args.getPointerButtons().equals(PointerButtons.MOUSE_LEFT)) {
      click(item, args);
    } else {
      super.doubleClick(item, args);
    }
  }

  // Shift-click adds all directed paths to or from the original selection.
  @Override
  protected void click(IModelItem item, ClickEventArgs args) {
    if (SwingGraphView.isExpansionCount(item)) {
      super.click(item, args);
      return;
    }
    var target = item instanceof ILabel ? ((ILabel) item).getOwner() : item;
    if (target instanceof IEdge && args.getPointerButtons().equals(PointerButtons.MOUSE_LEFT)) {
      followEdge((IEdge) target, args.getLocation(), args.getModifiers(), args.getContext());
      args.setHandled(true);
      return;
    }
    if (!(target instanceof INode)
        || !args.getPointerButtons().equals(PointerButtons.MOUSE_LEFT)
        || !args.getModifiers().contains(ModifierKeys.SHIFT)
        || args.getModifiers().contains(ModifierKeys.ALT)
        || getGraphSelection().getNodes().isEmpty()) {
      super.click(item, args);
      return;
    }

    var end = (INode) target;
    var starts = new ArrayList<>(getGraphSelection().getNodes());
    // The filtered graph, not the model, determines which paths are visible.
    var graph = getGraph();
    Traverser<INode> forward = Traverser.forGraph(n -> graph.successors(INode.class, n));
    Traverser<INode> backward = Traverser.forGraph(n -> graph.predecessors(INode.class, n));
    selectPaths(starts, end, forward, backward);
    selectPaths(starts, end, backward, forward);
    args.setHandled(true);
  }

  private void selectPaths(
      List<INode> starts, INode end, Traverser<INode> from, Traverser<INode> to) {
    var graph = getGraph();
    if (!graph.contains(end)) {
      return;
    }
    starts.removeIf(n -> !graph.contains(n));
    var reachable = Sets.newHashSet(from.breadthFirst(starts));
    var reachingEnd = Sets.newHashSet(to.breadthFirst(end));
    for (var node : Sets.intersection(reachable, reachingEnd)) {
      if (graph.contains(node)) {
        setSelected(node, true);
      }
    }
  }
}
