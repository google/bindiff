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

package com.google.security.zynamics.bindiff.gui.components;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import javax.swing.SwingUtilities;
import javax.swing.undo.UndoManager;
import org.junit.Test;

public final class TextComponentUtilsTest {
  @Test
  public void pasteRecoversAfterBusyClipboard() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          var actions = new TextComponentUtils.EditorActions(new UndoManager());
          var popup = new TextComponentUtils.DefaultEditorPopupMenu(actions);
          var clipboard = new Clipboard("local");
          popup.updatePaste(clipboard);
          assertFalse(actions.getPaste().isEnabled());
          clipboard.setContents(new StringSelection("text"), null);
          popup.updatePaste(clipboard);
          assertTrue(actions.getPaste().isEnabled());
          popup.updatePaste(
              new Clipboard("busy") {
                @Override
                public boolean isDataFlavorAvailable(DataFlavor flavor) {
                  throw new IllegalStateException("busy");
                }
              });
          assertFalse(actions.getPaste().isEnabled());
          popup.updatePaste(clipboard);
          assertTrue(actions.getPaste().isEnabled());
        });
  }
}
