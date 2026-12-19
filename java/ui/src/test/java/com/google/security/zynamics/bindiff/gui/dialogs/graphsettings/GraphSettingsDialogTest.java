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

package com.google.security.zynamics.bindiff.gui.dialogs.graphsettings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.security.zynamics.bindiff.config.BinDiffConfig;
import com.google.security.zynamics.bindiff.graph.settings.GraphDisplaySettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettings;
import com.google.security.zynamics.bindiff.graph.settings.GraphSettingsChangedListenerAdapter;
import com.google.security.zynamics.bindiff.gui.components.SliderPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.MiscPanel;
import com.google.security.zynamics.bindiff.gui.dialogs.graphsettings.panels.ProximityBrowsingPanel;
import com.google.security.zynamics.zylib.gui.sliders.DoubleLabeledSlider;
import com.google.security.zynamics.zylib.gui.zygraph.settings.CProximitySettingsAdapter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.JSlider;

public final class GraphSettingsDialogTest {
  private GraphSettingsDialogTest() {}

  private static Component field(GraphSettingsDialog.Options tabs, int tab, int row) {
    var panel = (Container) tabs.getComponentAt(tab);
    var rows = (Container) panel.getComponent(0);
    var line = (JPanel) rows.getComponent(row);
    return ((BorderLayout) line.getLayout()).getLayoutComponent(BorderLayout.CENTER);
  }

  private static JSlider animationSlider(GraphSettingsDialog.Options options) {
    var speed = (DoubleLabeledSlider) field(options, options.indexOfTab("Miscellaneous"), 1);
    return (JSlider) speed.getComponent(1);
  }

  private static JCheckBox animationCheckbox(GraphSettingsDialog.Options options) {
    return (JCheckBox) field(options, options.indexOfTab("Miscellaneous"), 0);
  }

  private static void checkAnimationSettings(GraphSettings settings) {
    var display = settings.getDisplaySettings();
    int original = display.getAnimationSpeed();
    var changes = new ArrayList<Integer>();
    var listener =
        new GraphSettingsChangedListenerAdapter() {
          @Override
          public void animationSpeedChanged(GraphDisplaySettings changed) {
            changes.add(changed.getAnimationSpeed());
          }
        };
    settings.addListener(listener);
    try {
      for (int speed = 1; speed <= 10; speed++) {
        display.setAnimationSpeed(speed);
        changes.clear();
        var options = new GraphSettingsDialog.Options(settings);
        var slider = animationSlider(options);
        assertTrue(animationCheckbox(options).isSelected());
        assertTrue(slider.isEnabled());
        assertTrue(slider.getInverted());
        assertEquals(1, slider.getMinimum());
        assertEquals(10, slider.getMaximum());
        assertEquals(speed, slider.getValue());
        assertTrue(options.applySettings());
        assertEquals(speed, display.getAnimationSpeed());
        assertTrue(changes.isEmpty());
      }

      var options = new GraphSettingsDialog.Options(settings);
      animationCheckbox(options).doClick(0);
      assertFalse(animationSlider(options).isEnabled());
      assertTrue(options.applySettings());
      assertEquals(0, display.getAnimationSpeed());
      assertEquals(List.of(0), changes);
      changes.clear();
      var reopened = new GraphSettingsDialog.Options(settings);
      assertFalse(animationCheckbox(reopened).isSelected());
      assertFalse(animationSlider(reopened).isEnabled());
      assertTrue(reopened.applySettings());
      assertTrue(changes.isEmpty());
      animationCheckbox(reopened).doClick(0);
      assertTrue(animationSlider(reopened).isEnabled());
      assertEquals(5, animationSlider(reopened).getValue());
      animationSlider(reopened).setValue(3);
      var layer = (JFormattedTextField) field(reopened, 0, 2);
      String layerValue = layer.getText();
      layer.setText("");
      assertFalse(reopened.applySettings());
      assertEquals(0, display.getAnimationSpeed());
      assertTrue(changes.isEmpty());
      layer.setText(layerValue);
      assertTrue(reopened.applySettings());
      assertEquals(List.of(3), changes);
      assertEquals(3, display.getAnimationSpeed());
      changes.clear();
      assertEquals(3, animationSlider(new GraphSettingsDialog.Options(settings)).getValue());

      for (int invalid : new int[] {-1, 11}) {
        display.setAnimationSpeed(invalid);
        changes.clear();
        var invalidOptions = new GraphSettingsDialog.Options(settings);
        boolean bends = settings.getDrawBends();
        ((JCheckBox) field(invalidOptions, invalidOptions.indexOfTab("Edges"), 0)).doClick(0);
        assertFalse(invalidOptions.applySettings());
        assertEquals(invalid, display.getAnimationSpeed());
        assertEquals(bends, settings.getDrawBends());
        assertTrue(changes.isEmpty());
        animationCheckbox(invalidOptions).doClick(0);
        assertTrue(invalidOptions.applySettings());
        assertEquals(invalid > 0 ? 0 : 5, display.getAnimationSpeed());
      }

      var config = BinDiffConfig.getInstance();
      for (var type :
          List.of(
              ESettingsDialogType.INITIAL_CALL_GRAPH_SETTING,
              ESettingsDialogType.INITIAL_FLOW_GRAPH_SETTINGS)) {
        var panel = new MiscPanel("Miscellaneous", type);
        int expected =
            type == ESettingsDialogType.INITIAL_CALL_GRAPH_SETTING
                ? config.getInitialCallGraphSettings().getAnimationSpeed()
                : config.getInitialFlowGraphSettings().getAnimationSpeed();
        assertEquals(expected, panel.getAnimationSpeed());
      }
    } finally {
      settings.removeListener(listener);
      display.setAnimationSpeed(original);
    }
  }

  public static void checkLiveSettings(GraphSettings settings) {
    var layout = settings.getLayoutSettings();
    var options = new GraphSettingsDialog.Options(settings);
    assertEquals(7, options.getTabCount());
    assertTrue(options.indexOfTab("Browsing") >= 0);
    boolean initialBends = settings.getDrawBends();
    var bends = (JCheckBox) field(options, options.indexOfTab("Edges"), 0);
    assertEquals(initialBends, bends.isSelected());
    bends.doClick(0);
    var layer = (JFormattedTextField) field(options, 0, 2);
    var node = (JFormattedTextField) field(options, 0, 3);
    var grid = (JFormattedTextField) field(options, 1, 2);
    var spacing = (JFormattedTextField) field(options, 2, 1);
    var scrollbars = (JComboBox<?>) field(options, 3, 0);
    var wheel = (JComboBox<?>) field(options, 3, 1);
    assertEquals("73", layer.getText());
    assertEquals("29", node.getText());
    layer.setText("63");
    node.setText("31");
    grid.setText("19");
    scrollbars.setSelectedIndex(0);
    wheel.setSelectedIndex(1);
    for (String invalid : new String[] {"", "0"}) {
      spacing.setText(invalid);
      assertFalse(options.applySettings());
      assertEquals(73, layout.getMinimumHierarchicLayerDistance());
      assertEquals(29, layout.getMinimumHierarchicNodeDistance());
      assertEquals(24, layout.getMinimumOrthogonalNodeDistance());
      assertFalse(settings.getShowScrollbars());
      assertEquals(initialBends, settings.getDrawBends());
    }
    spacing.setText("17");
    assertTrue(options.applySettings());
    assertEquals(63, layout.getMinimumHierarchicLayerDistance());
    assertEquals(31, layout.getMinimumHierarchicNodeDistance());
    assertEquals(19, layout.getMinimumOrthogonalNodeDistance());
    assertEquals(17, layout.getMinimumCircularNodeDistance());
    assertTrue(settings.getShowScrollbars());
    assertEquals(!initialBends, settings.getDrawBends());
    var reopened = new GraphSettingsDialog.Options(settings);
    assertEquals(
        !initialBends, ((JCheckBox) field(reopened, reopened.indexOfTab("Edges"), 0)).isSelected());
    assertEquals("63", ((JFormattedTextField) field(reopened, 0, 2)).getText());
    assertEquals("31", ((JFormattedTextField) field(reopened, 0, 3)).getText());
    checkAnimationSettings(settings);
  }

  public static void checkBrowsing(GraphSettings settings) {
    var config = BinDiffConfig.getInstance();
    for (var type :
        List.of(
            ESettingsDialogType.INITIAL_CALL_GRAPH_SETTING,
            ESettingsDialogType.INITIAL_FLOW_GRAPH_SETTINGS)) {
      var panel = new ProximityBrowsingPanel("Browsing", type);
      try {
        var initial =
            type == ESettingsDialogType.INITIAL_CALL_GRAPH_SETTING
                ? config.getInitialCallGraphSettings()
                : config.getInitialFlowGraphSettings();
        panel.setCurrentValues();
        assertEquals(
            initial.getProximityBrowsingParentDepth(), panel.getProximityBrowsingParentDepth());
        assertEquals(
            initial.getProximityBrowsingChildDepth(), panel.getProximityBrowsingChildDepth());
        assertEquals(
            initial.getVisibilityWarningThreshold(), panel.getVisibilityWarningThreshold());
      } finally {
        panel.dispose();
      }
    }
    var proximity = settings.getProximitySettings();
    var layout = settings.getLayoutSettings();
    proximity.setProximityBrowsingParents(10);
    proximity.setProximityBrowsingChildren(0);
    proximity.setAutoProximityBrowsingActivationThreshold(512);
    layout.setVisibilityWarningThreshold(250);
    var changes = new ArrayList<String>();
    var listener =
        new CProximitySettingsAdapter() {
          @Override
          public void changedProximityBrowsingDepth(int children, int parents) {
            changes.add(parents + "/" + children);
          }
        };
    proximity.addListener(listener);
    try {
      var options = new GraphSettingsDialog.Options(settings);
      int tab = options.indexOfTab("Browsing");
      assertTrue(tab >= 0);
      var parents = (SliderPanel) field(options, tab, 0);
      var children = (SliderPanel) field(options, tab, 1);
      var warn = (JFormattedTextField) field(options, tab, 2);
      assertEquals(10, parents.getValue());
      assertEquals(0, children.getValue());
      assertEquals("250", warn.getText());
      assertTrue(options.applySettings());
      assertTrue(changes.isEmpty());
      assertEquals(10, proximity.getProximityBrowsingParents());
      parents.setValue(0);
      children.setValue(11);
      var distance = (JFormattedTextField) field(options, options.indexOfTab("Hierarchical"), 2);
      long oldDistance = layout.getMinimumHierarchicLayerDistance();
      distance.setText("91");
      warn.setText("");
      assertFalse(options.applySettings());
      assertEquals(oldDistance, layout.getMinimumHierarchicLayerDistance());
      assertEquals(250, layout.getVisibilityWarningThreshold());
      assertTrue(changes.isEmpty());
      warn.setText("0");
      assertTrue(options.applySettings());
      assertEquals(91, layout.getMinimumHierarchicLayerDistance());
      assertEquals(List.of("0/-1"), changes);
      assertEquals(0, layout.getVisibilityWarningThreshold());
      assertEquals(512, proximity.getAutoProximityBrowsingActivationThreshold());
      var reopened = new GraphSettingsDialog.Options(settings);
      assertEquals(11, ((SliderPanel) field(reopened, tab, 1)).getValue());
      assertTrue(reopened.applySettings());
      assertEquals(List.of("0/-1"), changes);
    } finally {
      proximity.removeListener(listener);
    }
    proximity.setProximityBrowsingDepths(42, -1);
    var custom = new GraphSettingsDialog.Options(settings);
    assertTrue(custom.applySettings());
    assertEquals(42, proximity.getProximityBrowsingParents());
    assertEquals(-1, proximity.getProximityBrowsingChildren());
    int tab = custom.indexOfTab("Browsing");
    var parents = (SliderPanel) field(custom, tab, 0);
    parents.setValue(12);
    assertTrue(custom.applySettings());
    assertEquals(-1, proximity.getProximityBrowsingParents());
    parents.setValue(11);
    assertTrue(custom.applySettings());
    assertEquals(42, proximity.getProximityBrowsingParents());
  }
}
