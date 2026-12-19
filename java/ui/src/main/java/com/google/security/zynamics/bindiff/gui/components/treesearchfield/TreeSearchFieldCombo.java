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

package com.google.security.zynamics.bindiff.gui.components.treesearchfield;

import com.google.security.zynamics.bindiff.gui.components.TextComponentUtils;
import com.google.security.zynamics.zylib.general.ListenerProvider;
import com.google.security.zynamics.zylib.gui.comboboxes.memorybox.JMemoryBox;
import java.awt.event.ActionListener;
import javax.swing.JTextField;

public class TreeSearchFieldCombo extends JMemoryBox {
  private static final int SEARCH_STRING_HISTORY_MAX = 25;

  private final ListenerProvider<ITreeSearchFieldListener> listeners = new ListenerProvider<>();

  private final ActionListener listener = event -> applySearch();
  private boolean adding;

  private String lastSearchString = "";

  public TreeSearchFieldCombo() {
    super(SEARCH_STRING_HISTORY_MAX);

    final JTextField textField = (JTextField) getEditor().getEditorComponent();
    TextComponentUtils.addDefaultEditorActions(textField);
    textField.getAccessibleContext().setAccessibleName("Filter nodes by name or address");
    textField.setToolTipText("Filter nodes by name or address");
    setPrototypeDisplayValue("00000000");
    addActionListener(listener);
  }

  private String getText() {
    return ((JTextField) getEditor().getEditorComponent()).getText();
  }

  public void addListener(final ITreeSearchFieldListener listener) {
    listeners.addListener(listener);
  }

  public void clear() {
    setSelectedItem("");
  }

  public void dispose() {
    removeActionListener(listener);
  }

  public void removeListener(final ITreeSearchFieldListener listener) {
    listeners.removeListener(listener);
  }

  private void applySearch() {
    String text = getText();
    if (adding || text.equals(lastSearchString)) {
      return;
    }
    if (!text.isEmpty()) {
      adding = true;
      try {
        add(text);
      } finally {
        adding = false;
      }
    }
    lastSearchString = text;
    for (var listener : listeners) {
      listener.searchChanged(text);
    }
  }
}
