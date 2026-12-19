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

package com.google.security.zynamics.bindiff.io;

import com.google.security.zynamics.bindiff.database.CommentsDatabase;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.rawflowgraph.RawFlowGraph;
import com.google.security.zynamics.bindiff.project.userview.FlowGraphViewData;
import com.google.security.zynamics.bindiff.project.userview.ViewData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class CommentsWriter {
  private CommentsWriter() {}

  private static void writeComments(
      CommentsDatabase database, String image, RawFlowGraph graph, List<Runnable> saved)
      throws SQLException {
    if (graph == null) {
      return;
    }
    for (var block : graph) {
      if (block.isChangedComment()) {
        database.writeBasicblockComment(
            image, block.getFunctionAddr(), block.getAddress(), block.getComment());
        saved.add(block::markCommentSaved);
      }
      for (var instruction : block) {
        for (var comment : instruction.getComments()) {
          if (comment.isModified()) {
            database.writeInstructionComment(
                image,
                block.getFunctionAddr(),
                instruction.getAddress(),
                comment.getPlacement(),
                comment.getText(),
                comment.overridesOriginal());
            saved.add(comment::markSaved);
          }
        }
      }
    }
  }

  public static void writeComments(
      Workspace workspace, String primaryMd5, String secondaryMd5, ViewData viewData)
      throws SQLException {
    if (!viewData.isFlowGraphView()) {
      return;
    }
    var flow = (FlowGraphViewData) viewData;
    List<Runnable> saved = new ArrayList<>();
    CommentsDatabase.writeComments(
        workspace.getWorkspaceFile(),
        database -> {
          writeComments(database, primaryMd5, flow.getRawGraph(ESide.PRIMARY), saved);
          writeComments(database, secondaryMd5, flow.getRawGraph(ESide.SECONDARY), saved);
        });
    saved.forEach(Runnable::run);
  }
}
