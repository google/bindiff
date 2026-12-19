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
import java.util.List;
import java.util.regex.Matcher;

/** One occurrence in a displayed label. An address alone cannot identify an unmatched node. */
public final class SearchResult {
  private final CombinedViewNode node;
  private final ESide side;
  private final int line;
  private final int position;
  private final int length;
  private final String text;

  private SearchResult(
      CombinedViewNode node, ESide side, int line, int position, int length, String text) {
    this.node = node;
    this.side = side;
    this.line = line;
    this.position = position;
    this.length = length;
    this.text = text;
  }

  public static void collect(
      List<SearchResult> hits, CombinedViewNode node, ESide side, String label, Matcher matcher) {
    matcher.reset(label);
    int line = 0;
    for (int start = 0; start < label.length(); ) {
      int end = label.indexOf('\n', start);
      if (end < 0) {
        end = label.length();
      }
      matcher.region(start, end);
      String text = null;
      while (matcher.find()) {
        if (matcher.start() == matcher.end()) {
          continue;
        }
        if (text == null) {
          text = label.substring(start, end);
        }
        hits.add(
            new SearchResult(
                node, side, line, matcher.start() - start, matcher.end() - matcher.start(), text));
      }
      start = end + 1;
      line++;
    }
  }

  public CombinedViewNode getNode() {
    return node;
  }

  public ESide getSide() {
    return side;
  }

  public int getLine() {
    return line;
  }

  public int getPosition() {
    return position;
  }

  public int getLength() {
    return length;
  }

  public String getText() {
    return text;
  }
}
