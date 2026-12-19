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

package com.google.security.zynamics.bindiff.graph.searchers;

import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.graph.nodes.SuperViewNode;
import com.google.security.zynamics.bindiff.graph.sorters.AddressPairSorter;
import com.google.security.zynamics.bindiff.gui.tabpanels.viewtabpanel.GraphViewCommands.SearchOption;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import com.google.security.zynamics.zylib.general.Pair;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.function.BiFunction;
import java.util.regex.Pattern;

/** A search visits each node once, but the result table retains every occurrence. */
public final class GraphSearcher {
  private final List<SearchResult> hits = new ArrayList<>();
  private final List<SearchResult> firstHits = new ArrayList<>();
  private int index;

  public GraphSearcher(
      String query,
      EnumSet<SearchOption> options,
      Iterable<SuperViewNode> nodes,
      ESide onlySide,
      BiFunction<CombinedViewNode, ESide, String> label) {
    int flags = options.contains(SearchOption.REGEX) ? 0 : Pattern.LITERAL;
    if (!options.contains(SearchOption.CASE_SENSITIVE)) {
      flags |= Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    }
    var matcher = Pattern.compile(query, flags).matcher("");
    var matches = new HashMap<Pair<IAddress, IAddress>, List<SearchResult>>();
    var found = new ArrayList<SearchResult>();
    for (var node : nodes) {
      var pair = node.getCombinedNode();
      for (var side : ESide.values()) {
        var raw = pair.getRawNode(side);
        if (raw == null || (onlySide != null && side != onlySide)) {
          continue;
        }
        var text = label.apply(pair, side);
        if (text != null) {
          SearchResult.collect(found, pair, side, text, matcher);
        }
      }
      if (!found.isEmpty()) {
        matches.put(
            Pair.make(
                onlySide == ESide.SECONDARY ? null : pair.getAddress(ESide.PRIMARY),
                onlySide == ESide.PRIMARY ? null : pair.getAddress(ESide.SECONDARY)),
            found);
        found = new ArrayList<>();
      }
    }
    for (var key : AddressPairSorter.getSortedList(matches.keySet(), ESide.PRIMARY)) {
      var rows = matches.remove(key);
      if (rows != null) {
        firstHits.add(rows.get(0));
        hits.addAll(rows);
      }
    }
  }

  public List<SearchResult> results() {
    return Collections.unmodifiableList(hits);
  }

  public SearchResult current() {
    return firstHits.isEmpty() ? null : firstHits.get(index);
  }

  public void advance(boolean previous) {
    if (!firstHits.isEmpty()) {
      index = Math.floorMod(index + (previous ? -1 : 1), firstHits.size());
    }
  }

  public void select(SearchResult result) {
    for (int i = 0; i < firstHits.size(); i++) {
      if (firstHits.get(i).getNode() == result.getNode()) {
        index = i;
        return;
      }
    }
  }
}
