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

package com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel;

import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.helpers.MatchesGetter;
import com.google.security.zynamics.bindiff.project.matches.FunctionMatchData;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.utils.ResourceUtils;
import javax.swing.Icon;
import javax.swing.ImageIcon;

public final class FunctionDiffIcon {
  private static final ImageIcon FUNCTIONDIFF_IDENTICAL_MATCHED_ICON =
      ResourceUtils.getImageIcon("data/tabicons/functiondiff-flowgraphs-identical-matched-tab.png");
  private static final ImageIcon FUNCTIONDIFF_INSTRUCTION_CHANGED_ONLY_ICON =
      ResourceUtils.getImageIcon(
          "data/tabicons/functiondiff-flowgraphs-changed-instructions-only-tab.png");
  private static final ImageIcon FUNCTIONDIFF_STRUCTURAL_CHANGED_ICON =
      ResourceUtils.getImageIcon(
          "data/tabicons/functiondiff-flowgraphs_structural-changed-tab.png");
  private static final ImageIcon SAVED_FUNCTIONDIFF_IDENTICAL_MATCHED_ICON =
      ResourceUtils.getImageIcon(
          "data/tabicons/savedfunctiondiff-flowgraphs-identical-matched-tab.png");
  private static final ImageIcon SAVED_FUNCTIONDIFF_INSTRUCTION_CHANGED_ONLY_ICON =
      ResourceUtils.getImageIcon(
          "data/tabicons/savedfunctiondiffflowgraphs-changed-instructions-only-tab.png");
  private static final ImageIcon SAVED_FUNCTIONDIFF_STRUCTURAL_CHANGED_ICON =
      ResourceUtils.getImageIcon(
          "data/tabicons/savedfunctiondiffflowgraphs_structural-changed-tab.png");

  private FunctionDiffIcon() {}

  public static Icon get(Workspace workspace, FlowGraphViewData view, FunctionMatchData match) {
    var folder = view.getDiff().getMatchesDatabase().getAbsoluteFile().getParentFile();
    boolean saved =
        workspace.isLoaded()
            && folder != null
            && folder.getParentFile() != null
            && workspace.getWorkspaceDir().equals(folder.getParentFile().getParentFile());
    switch (MatchesGetter.getFlowGraphsMatchType(view, match)) {
      case IDENTICAL:
        return saved
            ? SAVED_FUNCTIONDIFF_IDENTICAL_MATCHED_ICON
            : FUNCTIONDIFF_IDENTICAL_MATCHED_ICON;
      case INSTRUCTIONS_CHANGED:
        return saved
            ? SAVED_FUNCTIONDIFF_INSTRUCTION_CHANGED_ONLY_ICON
            : FUNCTIONDIFF_INSTRUCTION_CHANGED_ONLY_ICON;
      case STRUCTURAL_CHANGED:
        return saved
            ? SAVED_FUNCTIONDIFF_STRUCTURAL_CHANGED_ICON
            : FUNCTIONDIFF_STRUCTURAL_CHANGED_ICON;
      default:
        return null;
    }
  }
}
