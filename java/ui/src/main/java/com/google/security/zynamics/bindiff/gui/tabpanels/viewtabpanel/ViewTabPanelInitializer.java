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

import com.google.common.util.concurrent.Uninterruptibles;
import com.google.security.zynamics.bindiff.exceptions.GraphCreationException;
import com.google.security.zynamics.zylib.disassembly.IAddress;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;

/** Opens the graph panes in the order required by their layout and viewport sizes. */
public final class ViewTabPanelInitializer {
  private ViewTabPanelInitializer() {}

  /** A loader must not finish (even if interrupted) while its tab is still being installed. */
  public static <T> T onEdt(Supplier<T> operation) throws GraphCreationException {
    var task = new FutureTask<>(operation::get);
    if (SwingUtilities.isEventDispatchThread()) {
      task.run();
    } else {
      SwingUtilities.invokeLater(task);
    }
    try {
      return Uninterruptibles.getUninterruptibly(task);
    } catch (ExecutionException e) {
      Throwable cause = e.getCause();
      if (cause instanceof Error) {
        throw (Error) cause;
      }
      throw new GraphCreationException(
          cause instanceof Exception ? (Exception) cause : e,
          "An error occurred while initializing the graph.");
    }
  }

  public static void onEdt(Runnable operation) throws GraphCreationException {
    onEdt(
        () -> {
          operation.run();
          return null;
        });
  }

  private static void add(
      GraphViewTab tab, Consumer<GraphViewTab> addTab, Consumer<GraphViewTab> removeTab) {
    addTab.accept(tab);
    tab.registerView(removeTab);
  }

  /** A call graph must be selected before its requested function can be centered. */
  public static void openCallGraph(
      GraphViewTab tab,
      IAddress primaryAddress,
      Consumer<String> progress,
      Consumer<GraphViewTab> addTab,
      Consumer<GraphViewTab> removeTab,
      Consumer<GraphViewTab> selectTab)
      throws GraphCreationException {
    open(
        tab,
        progress,
        addTab,
        removeTab,
        () -> {
          selectTab.accept(tab);
          tab.getController().focusCallGraph(primaryAddress);
        });
  }

  /** Call views need a parent during layout. Flow views need their final size for the first fit. */
  public static void open(
      GraphViewTab tab,
      Consumer<String> progress,
      Consumer<GraphViewTab> addTab,
      Consumer<GraphViewTab> removeTab,
      Runnable selectTab)
      throws GraphCreationException {
    try {
      var commands =
          onEdt(
              () -> {
                if (tab.getView().isCallGraphView()) {
                  add(tab, addTab, removeTab);
                  progress.accept("Creating view...");
                }
                progress.accept("Configuring view...");
                var controller = tab.getController();
                controller.configureViews();
                progress.accept("Laying out graphs...");
                return controller;
              });
      commands.applyInitialLayout();
      onEdt(
          () -> {
            if (tab.getView() == null) {
              // The user closed the call tab while its layout was running.
              return;
            }
            if (tab.getView().isFlowGraphView()) {
              add(tab, addTab, removeTab);
            }
            // Workspace call graphs have no requested function. Fit before any explicit focus.
            commands.centerInitialGraphs();
            selectTab.run();
          });
    } catch (GraphCreationException | RuntimeException | Error failure) {
      try {
        onEdt(() -> tab.detach(removeTab));
      } catch (GraphCreationException | RuntimeException | Error cleanup) {
        if (cleanup != failure) {
          failure.addSuppressed(cleanup);
        }
      }
      if (failure instanceof RuntimeException) {
        throw new GraphCreationException(
            (RuntimeException) failure, "An error occurred while initializing the graph.");
      }
      throw failure;
    }
  }
}
