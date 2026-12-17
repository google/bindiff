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

package com.google.security.zynamics.bindiff.gui.dialogs;

import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.flogger.FluentLogger;
import com.google.security.zynamics.bindiff.config.BinDiffConfig;
import com.google.security.zynamics.bindiff.enums.ESide;
import com.google.security.zynamics.bindiff.gui.components.MessageBox;
import com.google.security.zynamics.bindiff.gui.components.TextComponentUtils;
import com.google.security.zynamics.bindiff.gui.tabpanels.TabPanelManager;
import com.google.security.zynamics.bindiff.gui.tabpanels.projecttabpanel.WorkspaceTabPanel;
import com.google.security.zynamics.bindiff.gui.window.MainWindow;
import com.google.security.zynamics.bindiff.project.Workspace;
import com.google.security.zynamics.bindiff.project.WorkspaceLoader;
import com.google.security.zynamics.bindiff.project.diff.Diff;
import com.google.security.zynamics.bindiff.project.matches.DiffMetadata;
import com.google.security.zynamics.bindiff.resources.Constants;
import com.google.security.zynamics.bindiff.utils.BinDiffFileUtils;
import com.google.security.zynamics.zylib.gui.CFilenameFormatter;
import com.google.security.zynamics.zylib.gui.GuiHelper;
import com.google.security.zynamics.zylib.io.FileUtils;
import com.google.security.zynamics.zylib.system.SystemHelpers;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

/** Save dialog for function diff views. */
public class SaveFunctionDiffViewDialog extends BaseDialog {
  private static final FluentLogger logger = FluentLogger.forEnclosingClass();

  private static final int DIALOG_WIDTH = 650;
  private static final int DIALOG_HEIGHT = 190;

  private static final String FUNCTION_DIFF_VIEWS_DIRECTORY_NAME = "Function Diff Views";

  private final JFormattedTextField diffDatabaseFileName =
      TextComponentUtils.addDefaultEditorActions(
          new JFormattedTextField(
              new CFilenameFormatter(new File(SystemHelpers.getApplicationDataDirectory()))));
  private final JFormattedTextField primaryExportFileName =
      TextComponentUtils.addDefaultEditorActions(
          new JFormattedTextField(
              new CFilenameFormatter(new File(SystemHelpers.getApplicationDataDirectory()))));
  private final JFormattedTextField secondaryExportFileName =
      TextComponentUtils.addDefaultEditorActions(
          new JFormattedTextField(
              new CFilenameFormatter(new File(SystemHelpers.getApplicationDataDirectory()))));
  private final JButton okButton = new JButton("Save");
  private final JButton cancelButton = new JButton("Cancel");
  private final MainWindow window;
  private final Workspace workspace;
  private final Diff diff;
  private File destinationDir;
  private boolean okPressed;

  public SaveFunctionDiffViewDialog(
      MainWindow window, Workspace workspace, Diff diff, String name) {
    super(checkNotNull(window), "Save Function Diff View As");
    this.window = window;
    this.workspace = checkNotNull(workspace);
    this.diff = checkNotNull(diff);
    setDefaultText(diffDatabaseFileName, name);
    setDefaultText(primaryExportFileName, exportName(ESide.PRIMARY));
    setDefaultText(secondaryExportFileName, exportName(ESide.SECONDARY));
    init();
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    okButton.addActionListener(
        event -> {
          if (diffDatabaseFileName.getText().isBlank()
              || primaryExportFileName.getText().isBlank()
              || secondaryExportFileName.getText().isBlank()) {
            MessageBox.showError(this, "Enter all three file names.");
            return;
          }
          if (!createSingleViewsDirectory() || !createDestinationDirectory()) {
            MessageBox.showError(this, "Could not create the function view folder.");
            return;
          }
          if (getMatchesDatabaseTargetFile().exists()) {
            MessageBox.showError(this, "A view with this name already exists. Choose a new name.");
            return;
          }
          if (getExportBinaryTargetFile(ESide.PRIMARY)
              .equals(getExportBinaryTargetFile(ESide.SECONDARY))) {
            MessageBox.showError(this, "Choose different names for the two exports.");
            return;
          }
          okPressed = true;
          dispose();
        });
    cancelButton.addActionListener(event -> dispose());
  }

  private String exportName(ESide side) {
    return BinDiffFileUtils.forceFilenameEndsNotWithExtension(
        diff.getExportFile(side).getName(), Constants.BINDIFF_BINEXPORT_EXTENSION);
  }

  private JPanel createButtonPanel() {
    final JPanel panel = new JPanel(new BorderLayout());
    panel.setBorder(new EmptyBorder(7, 5, 5, 10));

    final JPanel innerPanel = new JPanel(new GridLayout(1, 2, 5, 5));
    innerPanel.add(okButton);
    innerPanel.add(cancelButton);

    panel.add(innerPanel, BorderLayout.EAST);

    return panel;
  }

  private boolean createDestinationDirectory() {
    final DiffMetadata metaData = diff.getMetadata();

    String imagePart =
        String.format(
            "%s vs %s",
            metaData.getImageName(ESide.PRIMARY), metaData.getImageName(ESide.SECONDARY));
    final String separator = " - ";
    final String hashPart =
        String.format(
            "%s-%s", metaData.getImageHash(ESide.PRIMARY), metaData.getImageHash(ESide.SECONDARY));

    int maxImageLength = 254 - separator.length() - hashPart.length();
    if (maxImageLength <= 0) {
      return false;
    }
    if (imagePart.length() > maxImageLength) {
      imagePart = imagePart.substring(0, maxImageLength);
    }
    String folder = imagePart + separator + hashPart;
    if (folder.contains("/") || folder.contains("\\")) {
      return false;
    }
    destinationDir = new File(destinationDir, folder);

    if (!destinationDir.exists()) {
      return destinationDir.mkdir();
    }

    return destinationDir.isDirectory();
  }

  private JPanel createFilenameLinePanel(
      final String description, final JFormattedTextField textField, final String extension) {
    final JPanel panel = new JPanel(new BorderLayout());

    final JPanel leftSide = new JPanel(new BorderLayout());
    final JLabel descriptionLabel = new JLabel(description);
    descriptionLabel.setPreferredSize(new Dimension(150, 25));
    descriptionLabel.setMaximumSize(new Dimension(150, 25));
    leftSide.add(descriptionLabel, BorderLayout.WEST);
    textField.setPreferredSize(new Dimension(250, 25));
    leftSide.add(textField, BorderLayout.CENTER);

    final JPanel rightSide = new JPanel(new BorderLayout());
    final JLabel extensionLabel = new JLabel(extension);
    extensionLabel.setPreferredSize(new Dimension(65, 25));
    extensionLabel.setMaximumSize(new Dimension(65, 25));
    rightSide.add(extensionLabel, BorderLayout.WEST);

    leftSide.add(rightSide, BorderLayout.EAST);
    panel.add(leftSide, BorderLayout.NORTH);

    return panel;
  }

  private JPanel createFilenamePanel() {
    final JPanel panel = new JPanel(new BorderLayout());
    panel.setBorder(
        BorderFactory.createCompoundBorder(new EmptyBorder(5, 5, 5, 5), new TitledBorder("")));

    final JPanel gridPanel = new JPanel(new GridLayout(3, 1, 5, 5));
    gridPanel.add(
        createFilenameLinePanel(
            "Diff Name:", diffDatabaseFileName, "." + Constants.BINDIFF_MATCHES_DB_EXTENSION));
    gridPanel.add(
        createFilenameLinePanel(
            "Primary Export Name:",
            primaryExportFileName,
            "." + Constants.BINDIFF_BINEXPORT_EXTENSION));
    gridPanel.add(
        createFilenameLinePanel(
            "Secondary Export Name:",
            secondaryExportFileName,
            "." + Constants.BINDIFF_BINEXPORT_EXTENSION));

    panel.add(gridPanel, BorderLayout.NORTH);

    return panel;
  }

  private boolean createSingleViewsDirectory() {
    String functionDiffViewsPath = workspace.getWorkspaceFile().getParentFile().getPath();
    functionDiffViewsPath = FileUtils.ensureTrailingSlash(functionDiffViewsPath);
    functionDiffViewsPath += FUNCTION_DIFF_VIEWS_DIRECTORY_NAME;

    destinationDir = new File(functionDiffViewsPath);
    if (!destinationDir.exists()) {
      return destinationDir.mkdir();
    }

    return destinationDir.isDirectory();
  }

  private void loadWorkspace() {
    if (!workspace.isLoaded()) {
      final String defaultWorkspace =
          BinDiffConfig.getInstance().getMainSettings().getDefaultWorkspace();

      boolean noOption = false;
      if (new File(defaultWorkspace).exists()) {
        final int answer =
            MessageBox.showYesNoCancelQuestion(
                getParent(),
                "A workspace has to be loaded to save a function diff view. Load the default "
                    + "workspace?");

        if (answer == JOptionPane.YES_OPTION) {
          final File workspaceFile = new File(defaultWorkspace);

          final WorkspaceLoader loader = new WorkspaceLoader(workspaceFile, workspace);
          try {
            ProgressDialog.show(
                (Window) getParent(),
                String.format("Loading Workspace '%s'", workspaceFile.getName()),
                loader);
          } catch (final Exception e) {
            logger.atSevere().withCause(e).log(
                "Load default workspace failed: '%s'", workspaceFile.getPath());
            MessageBox.showError(
                getParent(),
                String.format(
                    "Failed to load the current default workspace.\n'%s'",
                    workspaceFile.getPath()));
          }
        } else if (answer == JOptionPane.NO_OPTION) {
          noOption = true;
        }
      }

      if (noOption || !new File(defaultWorkspace).exists()) {
        if (!new File(defaultWorkspace).exists()) {
          final int answer =
              MessageBox.showYesNoQuestion(
                  window,
                  "A workspace has to be loaded to save a function diff view. Load workspace?");
          if (answer == JOptionPane.NO_OPTION) {
            return;
          }
        }

        try {
          final TabPanelManager tabPanelManager = window.getController().getTabPanelManager();
          final WorkspaceTabPanel workspaceTabPanel = tabPanelManager.getWorkspaceTabPanel();
          workspaceTabPanel.getController().loadWorkspace();
        } catch (final Exception e) {
          logger.atSevere().withCause(e).log("Load workspace failed");
          MessageBox.showError(window, "Load workspace failed.");
        }
      }
    }
  }

  private void setDefaultText(final JFormattedTextField textField, final String defaultName) {
    String lastValid = "";
    for (int i = 0; i < defaultName.length(); ++i) {
      String current = textField.getText();

      if (current.equals("")) {
        current = lastValid + defaultName.charAt(i);
      } else {
        current += defaultName.charAt(i);
      }

      textField.setText(current);
      if (!textField.getText().equals("")) {
        lastValid = current;
      }
    }
  }

  private void init() {
    final JPanel panel = new JPanel(new BorderLayout());
    panel.setBorder(new EmptyBorder(5, 5, 5, 5));

    panel.add(createFilenamePanel(), BorderLayout.NORTH);
    panel.add(createButtonPanel(), BorderLayout.SOUTH);

    add(panel, BorderLayout.CENTER);

    pack();

    setPreferredSize(new Dimension(DIALOG_WIDTH, DIALOG_HEIGHT));
    setMinimumSize(new Dimension(DIALOG_WIDTH, DIALOG_HEIGHT));

    GuiHelper.centerChildToParent(getParent(), this, true);
  }

  public File getExportBinaryTargetFile(final ESide side) {
    String exportBinaryPath = FileUtils.ensureTrailingSlash(destinationDir.getPath());
    exportBinaryPath +=
        side == ESide.PRIMARY ? primaryExportFileName.getText() : secondaryExportFileName.getText();
    exportBinaryPath =
        BinDiffFileUtils.forceFilenameEndsWithExtension(
            exportBinaryPath, Constants.BINDIFF_BINEXPORT_EXTENSION);

    return new File(exportBinaryPath);
  }

  public File getMatchesDatabaseTargetFile() {
    String matchesDbPath = FileUtils.ensureTrailingSlash(destinationDir.getPath());
    matchesDbPath += diffDatabaseFileName.getText();
    matchesDbPath =
        BinDiffFileUtils.forceFilenameEndsWithExtension(
            matchesDbPath, Constants.BINDIFF_MATCHES_DB_EXTENSION);

    return new File(matchesDbPath);
  }

  public boolean isOkPressed() {
    return okPressed;
  }

  @Override
  public void setVisible(boolean visible) {
    if (visible) {
      okPressed = false;
      loadWorkspace();
      if (!workspace.isLoaded()) {
        dispose();
        return;
      }
    }
    super.setVisible(visible);
  }
}
