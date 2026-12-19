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

package com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.conditions.text;

import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.criterion.Criterion;
import com.google.security.zynamics.bindiff.gui.dialogs.criteriadialog.criterion.CriterionCreator;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import java.util.function.Function;

public class TextCriterionCreator implements CriterionCreator {
  private final Function<IViewNode<?>, String> label;

  public TextCriterionCreator(Function<IViewNode<?>, String> label) {
    this.label = label;
  }

  @Override
  public Criterion createCriterion() {
    return new TextCriterion(label);
  }

  @Override
  public String getCriterionDescription() {
    return "Select Nodes by Text";
  }
}
