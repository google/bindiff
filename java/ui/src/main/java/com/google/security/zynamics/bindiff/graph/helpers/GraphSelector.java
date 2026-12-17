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

package com.google.security.zynamics.bindiff.graph.helpers;

import com.google.common.graph.Traverser;
import com.google.security.zynamics.zylib.types.graphs.IGraphNode;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;

/** Selection commands operate on the model topology, not the filtered display graph. */
public enum GraphSelector {
  ANCESTORS,
  SUCCESSORS,
  PARENTS,
  CHILDREN,
  NEIGHBOURS,
  DESELECT_ROOTS,
  DESELECT_LEAVES,
  DESELECT_PERIPHERY,
  INVERT;

  /** Compute membership from one snapshot before either renderer starts sending change events. */
  public <N extends IGraphNode<N>> Set<N> select(
      Collection<N> nodes, Predicate<N> isSelected, Predicate<N> canChange) {
    Set<N> selected = new LinkedHashSet<>();
    for (N node : nodes) {
      if (isSelected.test(node)) {
        selected.add(node);
      }
    }
    Set<N> result = new LinkedHashSet<>(selected);
    switch (this) {
      case ANCESTORS:
      case SUCCESSORS:
        Traverser<N> traversal =
            Traverser.forGraph(n -> this == ANCESTORS ? n.getParents() : n.getChildren());
        for (N node : traversal.breadthFirst(selected)) {
          result.add(node);
        }
        break;
      case PARENTS:
      case CHILDREN:
      case NEIGHBOURS:
        for (N node : selected) {
          if (this != CHILDREN) {
            result.addAll(node.getParents());
          }
          if (this != PARENTS) {
            result.addAll(node.getChildren());
          }
        }
        break;
      case DESELECT_ROOTS:
      case DESELECT_LEAVES:
      case DESELECT_PERIPHERY:
        for (N node : selected) {
          if ((this != DESELECT_LEAVES && node.getParents().stream().noneMatch(selected::contains))
              || (this != DESELECT_ROOTS
                  && node.getChildren().stream().noneMatch(selected::contains))) {
            result.remove(node);
          }
        }
        break;
      case INVERT:
        result.clear();
        result.addAll(nodes);
        result.removeAll(selected);
        break;
    }
    // Frozen proximity blocks changes to hidden nodes, not traversal through them.
    for (N node : nodes) {
      if (!canChange.test(node)) {
        if (selected.contains(node)) {
          result.add(node);
        } else {
          result.remove(node);
        }
      }
    }
    return result;
  }
}
