// Copyright 2011-2024 Google LLC
//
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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.bindiff.enums.EFunctionType;
import com.google.security.zynamics.bindiff.enums.EJumpType;
import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.nodes.SingleViewNode;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCall;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawFunction;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawBasicBlock;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawJump;
import com.google.security.zynamics.zylib.disassembly.CAddress;
import com.yworks.yfiles.graph.ILabel;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import javax.swing.SwingUtilities;
import org.junit.Test;

public final class SwingGraphTooltipTest {
  private static RawFunction function(int address, String name) {
    return new RawFunction(new CAddress(address), name, EFunctionType.NORMAL, ESide.PRIMARY);
  }

  private static RawBasicBlock block(int address) {
    return new RawBasicBlock(
        new CAddress(1),
        "Function",
        new CAddress(address),
        new TreeMap<>(),
        ESide.PRIMARY,
        EMatchState.MATCHED);
  }

  private static ILabel countLabel(SwingGraphView view, SingleViewNode node, String direction) {
    for (var label : view.node(node).getLabels()) {
      if (SwingGraphView.isExpansionCount(label)
          && view.queryToolTip(label, 1).contains(direction)) {
        return label;
      }
    }
    throw new AssertionError("Missing " + direction + " count");
  }

  @Test
  public void proximityShowsOnlyHiddenFunctionNamesAndCounts() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var center = function(1, "center");
          var parent = function(2, "parent<&>");
          var child = function(3, "child");
          var shown = function(4, "visible");
          var edges =
              List.of(
                  new RawCall(parent, center, new CAddress(10), ESide.PRIMARY),
                  new RawCall(parent, center, new CAddress(11), ESide.PRIMARY),
                  new RawCall(center, child, new CAddress(12), ESide.PRIMARY),
                  new RawCall(center, shown, new CAddress(13), ESide.PRIMARY));
          parent.setVisible(false);
          child.setVisible(false);
          try (var view =
              SwingGraphView.side(
                  ESide.PRIMARY, List.of(center, parent, child, shown), edges, n -> "label")) {
            view.showExpansionCounts(true);
            var parents = view.queryToolTip(countLabel(view, center, "predecessors"), 1);
            var children = view.queryToolTip(countLabel(view, center, "successors"), 1);
            assertTrue(parents.contains("1 hidden predecessors"));
            assertTrue(parents.contains("F: parent&lt;&amp;&gt;"));
            assertFalse(parents.contains("child"));
            assertTrue(children.contains("1 hidden successors"));
            assertTrue(children.contains("F: child"));
            assertFalse(children.contains("visible"));
          }
        });
  }

  @Test
  public void proximityUsesBlockAddressesAndNotHiddenComments() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var center = block(1);
          var hidden = block(0x123);
          hidden.setComment("private comment");
          var edge = new RawJump(center, hidden, EJumpType.UNCONDITIONAL);
          hidden.setVisible(false);
          try (var view =
              SwingGraphView.side(
                  ESide.PRIMARY, List.of(center, hidden), List.of(edge), n -> "node label")) {
            view.showExpansionCounts(true);
            var tip = view.queryToolTip(countLabel(view, center, "successors"), .1);
            assertTrue(tip.contains("B: " + hidden.getAddress().toHexString()));
            assertFalse(tip.contains("private comment"));
            assertFalse(tip.contains("node label"));
          }
        });
  }

  @Test
  public void limitsProximityTitlesAndPreservesOrdinaryZoomBehavior() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var center = function(1, "center");
          var nodes = new ArrayList<SingleViewNode>();
          var edges = new ArrayList<RawCall>();
          nodes.add(center);
          for (int i = 0; i < 26; i++) {
            var child = function(i + 2, "child" + i);
            child.setVisible(false);
            nodes.add(child);
            edges.add(new RawCall(center, child, new CAddress(i + 10), ESide.PRIMARY));
          }
          var visible = function(100, "visible");
          nodes.add(visible);
          var edge = new RawCall(center, visible, new CAddress(100), ESide.PRIMARY);
          edges.add(edge);
          try (var view =
              SwingGraphView.side(ESide.PRIMARY, nodes, edges, n -> ((RawFunction) n).getName())) {
            view.showExpansionCounts(true);
            var tip = view.queryToolTip(countLabel(view, center, "successors"), 1);
            assertTrue(tip.contains("26 hidden successors"));
            assertTrue(tip.contains("<br>..."));
            var node = view.node(center);
            assertNotNull(view.queryToolTip(node, .25));
            assertNull(view.queryToolTip(node, .3));
            var projectedEdge = view.edge(edge);
            var edgeTip = view.queryToolTip(projectedEdge, .1);
            assertNotNull(edgeTip);
            assertTrue(edgeTip.contains("center"));
            assertTrue(edgeTip.contains("visible"));
            assertEquals(edgeTip, view.queryToolTip(projectedEdge, 1));
          }
        });
  }
}
