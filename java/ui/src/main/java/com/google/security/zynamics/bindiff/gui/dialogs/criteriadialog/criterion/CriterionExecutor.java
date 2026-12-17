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

package com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.criterion;

import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.ConditionCriterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressionmodel.CriterionTree;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.expressionmodel.ICriterionTreeNode;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import java.util.function.Predicate;

public final class CriterionExecutor {
  private CriterionExecutor() {}

  /** Snapshot every condition before applying any selection or short-circuiting an operator. */
  public static Predicate<IViewNode<?>> compile(CriterionTree tree) {
    var roots = tree.getRoot().getChildren();
    if (roots.size() != 1) {
      throw new IllegalArgumentException("Expected one top-level expression.");
    }
    return compile(roots.get(0));
  }

  private static Predicate<IViewNode<?>> compile(ICriterionTreeNode node) {
    var children = node.getChildren();
    var criterion = node.getCriterion();
    switch (criterion.getType()) {
      case CONDITION:
        if (!children.isEmpty()) {
          throw new IllegalArgumentException("Conditions cannot have children.");
        }
        return ((ConditionCriterion) criterion).predicate();
      case NOT:
        if (children.size() != 1) {
          throw new IllegalArgumentException("NOT requires exactly one condition.");
        }
        return compile(children.get(0)).negate();
      case AND:
      case OR:
        if (children.size() < 2) {
          throw new IllegalArgumentException("AND and OR require at least two conditions.");
        }
        var result = compile(children.get(0));
        for (int i = 1; i < children.size(); i++) {
          var next = compile(children.get(i));
          result = criterion.getType() == CriterionType.AND ? result.and(next) : result.or(next);
        }
        return result;
      default:
        throw new IllegalStateException("Unknown criterion.");
    }
  }
}
