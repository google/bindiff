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

package com.google.security.zynamics.bindiff.project.userview;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.enums.EViewType;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCallGraph;
import com.google.security.zynamics.bindiff.project.rawcallgraph.RawCombinedCallGraph;
import com.google.security.zynamics.zylib.disassembly.IAddress;

/** Stores metadata for call graph views. */
public class CallGraphViewData extends ViewData {
  private final RawCallGraph primaryRawGraph;
  private final RawCallGraph secondaryRawGraph;

  private final String priImageName;
  private final String secImageName;

  private final RawCombinedCallGraph combinedGraph;

  public CallGraphViewData(Diff diff, RawCombinedCallGraph graph) {
    super(diff, getViewName(diff, null, null), EViewType.FUNCTION_DIFF_VIEW);
    primaryRawGraph = checkNotNull(diff.getCallGraph(ESide.PRIMARY));
    secondaryRawGraph = diff.getCallGraph(ESide.SECONDARY);
    priImageName = diff.getMetadata().getDisplayName(ESide.PRIMARY);
    secImageName = diff.getMetadata().getDisplayName(ESide.SECONDARY);
    combinedGraph = checkNotNull(graph);
  }

  public RawCombinedCallGraph getCombinedRawGraph() {
    return combinedGraph;
  }

  @Override
  public IAddress getAddress(final ESide side) {
    return null;
  }

  public String getImageName(final ESide side) {
    return side == ESide.PRIMARY ? priImageName : secImageName;
  }

  @Override
  public RawCallGraph getRawGraph(final ESide side) {
    return side == ESide.PRIMARY ? primaryRawGraph : secondaryRawGraph;
  }

  @Override
  public boolean isCallGraphView() {
    return true;
  }

  @Override
  public boolean isFlowGraphView() {
    return false;
  }
}
