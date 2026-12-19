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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.bindiff.enums.EJumpType;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.yworks.yfiles.geometry.PointD;
import com.yworks.yfiles.geometry.SizeD;
import com.yworks.yfiles.graph.IEdge;
import com.yworks.yfiles.view.ModifierKeys;
import com.yworks.yfiles.view.PointerButtons;
import com.yworks.yfiles.view.PointerEventArgs;
import com.yworks.yfiles.view.PointerEventType;
import com.yworks.yfiles.view.PointerType;
import com.yworks.yfiles.view.input.ClickEventArgs;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.TreeMap;
import javax.swing.SwingUtilities;
import org.junit.Test;

public final class GraphEdgeNavigationTest {
  private static RawBasicBlock block(int address) {
    return new RawBasicBlock(
        new CAddress(1),
        "Function",
        new CAddress(address),
        new TreeMap<>(),
        ESide.PRIMARY,
        EMatchState.MATCHED);
  }

  private static void click(
      SwingGraphView view, IEdge edge, PointD location, ModifierKeys modifiers) {
    var mode = (SwingGraphInputMode) view.canvas.getInputMode();
    var button = PointerButtons.MOUSE_LEFT;
    var mouse =
        new MouseEvent(
            view.canvas, MouseEvent.MOUSE_CLICKED, 1L, 0, 0, 0, 1, false, MouseEvent.BUTTON1);
    var pointer =
        new PointerEventArgs(
            view.canvas,
            PointerEventType.CLICK,
            location,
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
        new ClickEventArgs(mode, view.canvas.getInputModeContext(), location, button, 1, pointer);
    mode.click(edge, event);
  }

  @Test
  public void navigatesToFarEndpointAndShiftTogglesOnlyTheEdge() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var source = block(2);
          var target = block(3);
          var other = block(4);
          target.setX(800);
          other.setY(400);
          var jump = new RawJump(source, target, EJumpType.UNCONDITIONAL);
          try (var view =
              SwingGraphView.side(
                  ESide.PRIMARY, List.of(source, target, other), List.of(jump), n -> "Block")) {
            view.canvas.setSize(400, 300);
            view.canvas.doLayout();
            view.canvas.zoomTo(1.25, new PointD(400, 150));
            other.setSelected(true);
            var edge = view.edge(jump);
            var sourcePort = edge.getSourcePort().getLocation().toPointD();
            var targetPort = edge.getTargetPort().getLocation().toPointD();
            var sourceCenter = edge.getSourceNode().getLayout().getCenter();
            var targetCenter = edge.getTargetNode().getLayout().getCenter();

            click(view, edge, sourcePort, ModifierKeys.NONE);
            assertEquals(targetCenter.getX(), view.canvas.getCenter().getX(), 1e-6);
            assertEquals(targetCenter.getY(), view.canvas.getCenter().getY(), 1e-6);
            assertEquals(1.25, view.canvas.getZoom(), 1e-6);
            assertTrue(other.isSelected());
            assertFalse(jump.isSelected());
            assertFalse(source.isSelected());
            assertFalse(target.isSelected());

            click(view, edge, targetPort, ModifierKeys.NONE);
            assertEquals(sourceCenter.getX(), view.canvas.getCenter().getX(), 1e-6);
            assertEquals(sourceCenter.getY(), view.canvas.getCenter().getY(), 1e-6);
            click(view, edge, targetPort, ModifierKeys.SHIFT);
            assertTrue(jump.isSelected());
            assertTrue(other.isSelected());
            click(view, edge, sourcePort, ModifierKeys.SHIFT);
            assertFalse(jump.isSelected());
            assertTrue(other.isSelected());
            assertEquals(sourceCenter.getX(), view.canvas.getCenter().getX(), 1e-6);
            assertEquals(sourceCenter.getY(), view.canvas.getCenter().getY(), 1e-6);
            assertEquals(1.25, view.canvas.getZoom(), 1e-6);
          }
        });
  }
}
