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

import com.google.security.zynamics.bindiff.enums.EMatchState;
import com.google.security.zynamics.bindiff.graph.nodes.CombinedViewNode;
import com.google.security.zynamics.bindiff.graph.searchers.SearchResult;
import com.google.security.zynamics.bindiff.resources.Colors;
import com.google.security.zynamics.bindiff.resources.Fonts;
import com.google.security.zynamics.zylib.gui.zygraph.nodes.IViewNode;
import com.google.security.zynamics.zylib.gui.zygraph.realizers.ZyLineContent;
import com.yworks.yfiles.geometry.RectD;
import com.yworks.yfiles.geometry.SizeD;
import com.yworks.yfiles.graph.ILabel;
import com.yworks.yfiles.graph.INode;
import com.yworks.yfiles.graph.styles.AbstractLabelStyle;
import com.yworks.yfiles.view.ICanvasContext;
import com.yworks.yfiles.view.IRenderContext;
import com.yworks.yfiles.view.IVisual;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/** Preformatted node text and optional search highlights share one set of world-space metrics. */
final class SearchLabelStyle extends AbstractLabelStyle<IVisual> {
  static final SearchLabelStyle PLAIN = new SearchLabelStyle(List.of());
  private static final FontRenderContext METRICS = new FontRenderContext(null, true, true);
  private static final LineMetrics LINE = Fonts.NORMAL_FONT.getLineMetrics("M", METRICS);
  private static final int LINE_HEIGHT = (int) Math.ceil(LINE.getHeight());
  private final List<SearchResult> hits;

  SearchLabelStyle(List<SearchResult> hits) {
    super(IVisual.class);
    this.hits = List.copyOf(hits);
  }

  // The selection overlay is positioned in world units, even on a scaled canvas.
  static int caretAt(String text, double x, double y) {
    int start = 0;
    for (int row = (int) (y / LINE_HEIGHT); row > 0; row--) {
      int end = text.indexOf('\n', start);
      if (end < 0) {
        break;
      }
      start = end + 1;
    }
    int end = text.indexOf('\n', start);
    var line = text.substring(start, end < 0 ? text.length() : end);
    return line.isEmpty()
        ? start
        : start
            + new TextLayout(line, Fonts.NORMAL_FONT, METRICS)
                .hitTestChar((float) x, 0)
                .getInsertionIndex();
  }

  /** Shared by the single and combined labels, without retaining the editor's model objects. */
  static final class CodeLabel {
    private final List<AttributedString> rows = new ArrayList<>();
    private final StringJoiner text = new StringJoiner("\n");

    void add(ZyLineContent line) {
      // Keep search offsets and styled rows aligned, including embedded CR, LF and CRLF.
      String row = line.getText();
      var style = line.getStyledText();
      int start = 0;
      for (int i = 0; i < row.length(); i++) {
        char c = row.charAt(i);
        if (c == '\r' || c == '\n') {
          text.add(row.substring(start, i));
          rows.add(new AttributedString(style, start, i));
          if (c == '\r' && i + 1 < row.length() && row.charAt(i + 1) == '\n') {
            i++;
          }
          start = i + 1;
        }
      }
      if (start < row.length() || row.isEmpty()) {
        text.add(row.substring(start));
        rows.add(new AttributedString(style, start, row.length()));
      }
    }

    String text() {
      return text.toString();
    }

    AttributedString[] withHighlights(List<SearchResult> hits, boolean selected) {
      var styled = rows.toArray(AttributedString[]::new);
      if (selected) {
        for (int i = 0; i < styled.length; i++) {
          var row = styled[i].getIterator();
          for (int start = row.getBeginIndex(); start < row.getEndIndex(); ) {
            row.setIndex(start);
            int end = row.getRunLimit(TextAttribute.BACKGROUND);
            var color = row.getAttribute(TextAttribute.BACKGROUND);
            if (Colors.PRIMARY_BASE.equals(color) || Colors.SECONDARY_BASE.equals(color)) {
              if (styled[i] == rows.get(i)) {
                styled[i] = new AttributedString(row);
              }
              styled[i].addAttribute(
                  TextAttribute.BACKGROUND, ((Color) color).darker(), start, end);
            }
            start = end;
          }
        }
      }
      for (var hit : hits) {
        int line = hit.getLine();
        if (styled[line] == rows.get(line)) {
          styled[line] = new AttributedString(styled[line].getIterator());
        }
        styled[line].addAttribute(
            TextAttribute.BACKGROUND,
            Colors.SEARCH_HIGHLIGHT_COLOR,
            hit.getPosition(),
            hit.getPosition() + hit.getLength());
      }
      return styled;
    }
  }

  // Graph text uses unwrapped, left-aligned lines. Measure in world coordinates, not screen pixels.
  private static Shape marks(List<SearchResult> hits) {
    var path = new Path2D.Float();
    TextLayout layout = null;
    int line = -1;
    var offset = new AffineTransform();
    for (var hit : hits) {
      if (line != hit.getLine()) {
        line = hit.getLine();
        layout = new TextLayout(hit.getText(), Fonts.NORMAL_FONT, METRICS);
        offset.setToTranslation(0, line * LINE_HEIGHT + LINE.getAscent());
      }
      var range =
          layout.getLogicalHighlightShape(hit.getPosition(), hit.getPosition() + hit.getLength());
      path.append(range.getPathIterator(offset), false);
    }
    return path;
  }

  private static boolean isCombinedSecondary(ILabel label) {
    if (!(label.getOwner() instanceof INode)) {
      return false;
    }
    var node = (INode) label.getOwner();
    return node.getTag() instanceof CombinedViewNode
        && node.getLabels().size() >= 2
        && node.getLabels().getItem(1) == label
        && ((CombinedViewNode) node.getTag()).getMatchState() == EMatchState.MATCHED;
  }

  // Include the divider for clipping, without changing the label's text or hit geometry.
  @Override
  protected RectD getBounds(ICanvasContext context, ILabel label) {
    return isCombinedSecondary(label)
        ? ((INode) label.getOwner()).getLayout().toRectD()
        : super.getBounds(context, label);
  }

  @Override
  protected SizeD getPreferredSize(ILabel label) {
    if (label.getTag() instanceof CodeLabel) {
      var rows = ((CodeLabel) label.getTag()).rows;
      double width = 0;
      for (var row : rows) {
        var text = row.getIterator();
        if (text.getEndIndex() != 0) {
          width = Math.max(width, new TextLayout(text, METRICS).getAdvance());
        }
      }
      return new SizeD(Math.ceil(width), Math.max(1, rows.size()) * LINE_HEIGHT);
    }
    var widths =
        label
            .getText()
            .lines()
            .mapToDouble(line -> Fonts.NORMAL_FONT.getStringBounds(line, METRICS).getWidth())
            .summaryStatistics();
    return new SizeD(
        Math.ceil(Math.max(0, widths.getMax())), Math.max(1, widths.getCount()) * LINE_HEIGHT);
  }

  @Override
  protected boolean isVisible(ICanvasContext context, RectD clip, ILabel label) {
    return context.getZoom() >= .3 && super.isVisible(context, clip, label);
  }

  @Override
  protected IVisual createVisual(IRenderContext context, ILabel label) {
    var raw = ((INode) label.getOwner()).getTag();
    var styled =
        label.getTag() instanceof CodeLabel
            ? ((CodeLabel) label.getTag())
                .withHighlights(hits, raw instanceof IViewNode && ((IViewNode<?>) raw).isSelected())
            : null;
    String[] lines = styled == null ? label.getText().lines().toArray(String[]::new) : null;
    var marks = styled == null && !hits.isEmpty() ? marks(hits) : null;
    var layouts = new TextLayout[styled == null ? lines.length : styled.length];
    var transform = createLayoutTransform(context, label.getLayout(), true);
    boolean separator = isCombinedSecondary(label);
    return (renderContext, graphics) -> {
      var g = (Graphics2D) graphics.create();
      try {
        if (separator) {
          var box = ((INode) label.getOwner()).getLayout();
          g.setColor(Color.BLACK);
          g.fill(
              new Rectangle2D.Double(
                  box.getCenter().getX() - 2, box.getY() + 1, 2, box.getHeight() - 2));
        }
        g.transform(transform);
        if (marks != null) {
          g.setPaint(Colors.SEARCH_HIGHLIGHT_COLOR);
          g.fill(marks);
        }
        g.setFont(Fonts.NORMAL_FONT);
        g.setColor(Color.BLACK);
        g.setRenderingHint(
            RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(
            RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // Transformed device metrics can round the glyph advances differently at each zoom.
        // Untransformed contexts (including SVG) retain actual text rather than glyph outlines.
        boolean transformed = g.getFontRenderContext().isTransformed();
        for (int i = 0; i < layouts.length; i++) {
          var row = styled == null ? null : styled[i].getIterator();
          if (row == null ? lines[i].isEmpty() : row.getEndIndex() == 0) {
            continue;
          }
          float baseline = i * LINE_HEIGHT + LINE.getAscent();
          if (transformed) {
            if (layouts[i] == null) {
              layouts[i] =
                  row == null
                      ? new TextLayout(lines[i], Fonts.NORMAL_FONT, METRICS)
                      : new TextLayout(row, METRICS);
            }
            layouts[i].draw(g, 0, baseline);
          } else if (row != null) {
            g.drawString(row, 0, baseline);
          } else {
            g.drawString(lines[i], 0, baseline);
          }
        }
      } finally {
        g.dispose();
      }
    };
  }
}
