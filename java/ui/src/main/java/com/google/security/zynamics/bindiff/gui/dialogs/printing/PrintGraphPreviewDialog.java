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

package com.google.security.zynamics.bindiff.gui.dialogs.printing;

import com.google.security.zynamics.bindiff.gui.dialogs.BaseDialog;
import com.google.security.zynamics.zylib.yfileswrap.gui.zygraph.GraphImage;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Pageable;
import java.awt.print.Printable;
import java.awt.print.PrinterAbortException;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;

public class PrintGraphPreviewDialog extends BaseDialog {
  private final GraphImage graph;
  private final GraphImage viewport;
  private final PrinterJob job = PrinterJob.getPrinterJob();
  private PageFormat format = job.defaultPage();
  private GraphPrintOptions options = GraphPrintOptions.DEFAULT;
  private int page;
  private double zoom = 0.75;
  private final JButton previous = new JButton("Previous");
  private final JButton next = new JButton("Next");
  private final JLabel pageLabel = new JLabel();
  private final Preview preview = new Preview();

  public PrintGraphPreviewDialog(JFrame parent, GraphImage graph, GraphImage viewport) {
    super(parent, "Print View");
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    this.graph = java.util.Objects.requireNonNull(graph);
    this.viewport = viewport;
    JButton setup = new JButton("Page Setup");
    JButton settings = new JButton("Options");
    JButton print = new JButton("Print");
    JButton cancel = new JButton("Cancel");
    JComboBox<String> zoomBox =
        new JComboBox<>(new String[] {"50%", "75%", "100%", "150%", "200%"});
    zoomBox.setSelectedItem("75%");
    zoomBox.addActionListener(
        e -> {
          String value = (String) zoomBox.getSelectedItem();
          zoom = Integer.parseInt(value.substring(0, value.length() - 1)) / 100.0;
          refresh();
        });
    previous.addActionListener(
        e -> {
          page--;
          refresh();
        });
    next.addActionListener(
        e -> {
          page++;
          refresh();
        });
    setup.addActionListener(
        e -> {
          format = job.pageDialog(format);
          refresh();
        });
    settings.addActionListener(
        e -> {
          PrintGraphOptionsDialog dialog =
              new PrintGraphOptionsDialog(this, options, viewport != null);
          dialog.setVisible(true);
          if (dialog.result() != null) {
            options = dialog.result();
            page = 0;
            refresh();
          }
        });
    print.addActionListener(e -> print());
    cancel.addActionListener(e -> dispose());
    JPanel controls = new JPanel();
    controls.add(previous);
    controls.add(pageLabel);
    controls.add(next);
    controls.add(zoomBox);
    controls.add(settings);
    JPanel actions = new JPanel();
    actions.add(setup);
    actions.add(print);
    actions.add(cancel);
    JPanel panel = new JPanel(new BorderLayout(6, 6));
    panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
    panel.add(controls, BorderLayout.NORTH);
    panel.add(new JScrollPane(preview), BorderLayout.CENTER);
    panel.add(actions, BorderLayout.SOUTH);
    add(panel);
    refresh();
    setSize(720, 600);
    setLocationRelativeTo(parent);
    setVisible(true);
  }

  private void refresh() {
    page = Math.max(0, Math.min(page, options.pageCount() - 1));
    previous.setEnabled(page > 0);
    next.setEnabled(page < options.pageCount() - 1);
    pageLabel.setText((page + 1) + " / " + options.pageCount());
    preview.revalidate();
    preview.repaint();
  }

  private void print() {
    GraphPrintable printable = printable();
    PageFormat selectedFormat = (PageFormat) format.clone();
    int count = options.pageCount();
    job.setPageable(
        new Pageable() {
          private void check(int index) {
            if (index < 0 || index >= count) {
              throw new IndexOutOfBoundsException();
            }
          }

          @Override
          public int getNumberOfPages() {
            return count;
          }

          @Override
          public PageFormat getPageFormat(int index) {
            check(index);
            return (PageFormat) selectedFormat.clone();
          }

          @Override
          public Printable getPrintable(int index) {
            check(index);
            return printable;
          }
        });
    if (!job.printDialog()) {
      return;
    }
    // Keep the live graph available while printer callbacks use the EDT.
    JDialog progress = new JDialog(this, "Printing", true);
    progress.setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
    JButton cancel = new JButton("Cancel");
    cancel.addActionListener(
        e -> {
          cancel.setEnabled(false);
          job.cancel();
        });
    JPanel panel = new JPanel();
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    panel.add(new JLabel("Printing graph..."));
    panel.add(cancel);
    progress.add(panel);
    progress.pack();
    progress.setLocationRelativeTo(this);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() throws PrinterException {
        job.print();
        return null;
      }

      @Override
      protected void done() {
        progress.dispose();
        try {
          get();
          PrintGraphPreviewDialog.this.dispose();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException e) {
          if (!(e.getCause() instanceof PrinterAbortException)) {
            JOptionPane.showMessageDialog(
                PrintGraphPreviewDialog.this,
                e.getCause().getMessage(),
                "Printing failed",
                JOptionPane.ERROR_MESSAGE);
          }
        }
      }
    }.execute();
    progress.setVisible(true);
  }

  private GraphPrintable printable() {
    return new GraphPrintable(graph, viewport == null ? graph : viewport, options);
  }

  private final class Preview extends JPanel {
    Preview() {
      setBackground(Color.DARK_GRAY);
    }

    @Override
    public Dimension getPreferredSize() {
      return new Dimension(
          (int) Math.ceil(format.getWidth() * zoom) + 20,
          (int) Math.ceil(format.getHeight() * zoom) + 20);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      super.paintComponent(graphics);
      Graphics2D g = (Graphics2D) graphics.create();
      try {
        g.translate(10, 10);
        g.scale(zoom, zoom);
        g.setColor(Color.WHITE);
        g.fill(new java.awt.geom.Rectangle2D.Double(0, 0, format.getWidth(), format.getHeight()));
        printable().print(g, format, page);
      } catch (PrinterException e) {
        g.setColor(Color.RED);
        g.drawString(e.getMessage(), 10, 20);
      } finally {
        g.dispose();
      }
    }
  }
}
