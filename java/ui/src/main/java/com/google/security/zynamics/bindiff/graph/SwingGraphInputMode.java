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
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.graph.ILabel;
import com.yworks.yfiles.graph.IModelItem;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.view.ModifierKeys;
import com.yworks.yfiles.view.PointerButtons;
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
  private Function<INode, IPositionHandler> nodeDrag;
  private Consumer<PointD> edgeNavigation;

  void onEdgeNavigation(Consumer<PointD> navigation) {
    edgeNavigation = navigation;
  }

  SwingGraphInputMode() {
    // A Ctrl-drag extends the node selection; dragging the background pans.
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

  void bindNodeDrag(Function<INode, IPositionHandler> handler) {
    // A replacement pane is first prepared offscreen and then adopted by the live controller.
    boolean installed = nodeDrag != null;
    nodeDrag = handler;
    if (installed) {
      return;
    }
    var move = new MoveInputMode();
    move.setPriority(getMoveViewportInputMode().getPriority() - 1);
    var start = move.getBeginRecognizer();
    move.setBeginRecognizer(
        e ->
            start.isRecognized(e)
                && !IEventRecognizer.CTRL_IS_DOWN.isRecognized(e)
                && !IEventRecognizer.ALT_IS_DOWN.isRecognized(e));
    move.setHitTestable((context, location) -> nodeAt(location) != null);
    move.addQueryPositionHandlerListener(
        event -> {
          var node = nodeAt(event.getQueryLocation());
          if (node != null) {
            event.setPositionHandler(nodeDrag.apply(node));
          }
        });
    add(move);
  }

  private INode nodeAt(PointD location) {
    for (var item :
        findItems(
            location, new GraphItemTypes[] {GraphItemTypes.NODE_LABEL, GraphItemTypes.NODE})) {
      if (SwingGraphView.isExpansionCount(item)) {
        return null;
      }
      var owner = item instanceof ILabel ? ((ILabel) item).getOwner() : item;
      if (owner instanceof INode) {
        return (INode) owner;
      }
    }
    return null;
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

  // Shift-click adds all directed paths to or from the original selection.
  @Override
  protected void click(IModelItem item, ClickEventArgs args) {
    if (SwingGraphView.isExpansionCount(item)) {
      super.click(item, args);
      return;
    }
    var target = item instanceof ILabel ? ((ILabel) item).getOwner() : item;
    if (target instanceof IEdge && args.getPointerButtons().equals(PointerButtons.MOUSE_LEFT)) {
      var edge = (IEdge) target;
      if (args.getModifiers().contains(ModifierKeys.SHIFT)) {
        setSelected(edge, !getGraphSelection().contains(edge));
      } else if (edge.getSourceNode() != edge.getTargetNode()) {
        var location = args.getLocation();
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
          var canvas = args.getContext().getCanvasComponent();
          canvas.zoomTo(canvas.getZoom(), center);
        } else {
          edgeNavigation.accept(center);
        }
      }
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
