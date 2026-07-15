package com.eformconverter.ui.view;

import com.eformconverter.config.AppConfig;
import com.eformconverter.ui.service.ProfileManager;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ConfigEditorView {

    private final BorderPane root;
    private final ComboBox<String> profileCombo;
    private final Map<String, TextField> fields = new LinkedHashMap<>();
    private final ProfileManager profileManager = new ProfileManager();

    public ConfigEditorView() {
        root = new BorderPane();
        root.setPadding(new Insets(16));

        profileCombo = new ComboBox<>();
        profileCombo.setPromptText("Select profile...");
        profileCombo.setOnAction(e -> loadSelectedProfile());

        Button saveBtn = new Button("Save");
        saveBtn.setOnAction(e -> saveCurrentProfile());
        Button saveAsBtn = new Button("Save As...");
        saveAsBtn.setOnAction(e -> saveAsNewProfile());
        Button deleteBtn = new Button("Delete");
        deleteBtn.setOnAction(e -> deleteCurrentProfile());

        HBox toolbar = new HBox(10, new Label("Profile:"), profileCombo, saveBtn, saveAsBtn, deleteBtn);
        toolbar.setPadding(new Insets(0, 0, 16, 0));

        ScrollPane scrollPane = new ScrollPane(createForm());
        scrollPane.setFitToWidth(true);

        root.setTop(toolbar);
        root.setCenter(scrollPane);

        refreshProfileList();
    }

    private VBox createForm() {
        VBox form = new VBox(20);
        form.setPadding(new Insets(8));

        form.getChildren().addAll(
                createSection("File Paths", new String[][]{
                        {"base.path", "Base Path"},
                        {"config.folder", "Config Folder"},
                        {"input.folder", "Input Folder"},
                        {"export.target.folder", "Export Target Folder"},
                        {"log.folder", "Log Folder"}
                }),
                createSection("File Names", new String[][]{
                        {"sqlite.db.file", "SQLite DB File"},
                        {"converter.log.file", "Converter Log File"},
                        {"sql.log.file", "SQL Log File"},
                        {"output.file", "Output File"},
                        {"wcm.config.file", "WCM Config File"},
                        {"checkpoint.file", "Checkpoint File"},
                        {"pdf.extension", "PDF Extension"}
                }),
                createSection("FileNet Connection", new String[][]{
                        {"filenet.ce.uri", "Content Engine URI"},
                        {"workplace.url", "Workplace URL"},
                        {"workplace.browse.url", "Workplace Browse URL"}
                }),
                createSection("Credentials", new String[][]{
                        {"filenet.username", "Username"},
                        {"filenet.password", "Password"}
                }),
                createSection("FileNet Configuration", new String[][]{
                        {"filenet.domain.name", "Domain Name"},
                        {"filenet.session.name", "Session Name"},
                        {"filenet.platform.id", "Platform ID"},
                        {"p8.uri.prefix", "P8 URI Prefix"}
                }),
                createSection("Database", new String[][]{
                        {"source.record.column", "Source Record Column"},
                        {"jdbc.driver.class", "JDBC Driver Class"}
                })
        );

        return form;
    }

    private TitledPane createSection(String title, String[][] fieldDefs) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));

        ColumnConstraints labelCol = new ColumnConstraints(160);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labelCol, fieldCol);

        for (int i = 0; i < fieldDefs.length; i++) {
            String key = fieldDefs[i][0];
            String label = fieldDefs[i][1];

            Label lbl = new Label(label + ":");
            TextField tf = key.equals("filenet.password") ? new PasswordField() : new TextField();
            tf.setPromptText(key);
            fields.put(key, tf);

            grid.add(lbl, 0, i);
            grid.add(tf, 1, i);
        }

        TitledPane pane = new TitledPane(title, grid);
        pane.setExpanded(true);
        return pane;
    }

    private void refreshProfileList() {
        profileCombo.setItems(FXCollections.observableArrayList(profileManager.listProfiles()));
        String active = profileManager.getActiveProfileName();
        if (active != null && !active.isEmpty()) {
            profileCombo.setValue(active);
            loadSelectedProfile();
        }
    }

    private void loadSelectedProfile() {
        String name = profileCombo.getValue();
        if (name == null) return;
        try {
            AppConfig config = profileManager.loadProfile(name);
            populateFields(config);
            profileManager.setActiveProfile(name);
        } catch (IOException e) {
            showError("Failed to load profile: " + e.getMessage());
        }
    }

    private void populateFields(AppConfig config) {
        java.util.Properties props = config.toProperties();
        for (Map.Entry<String, TextField> entry : fields.entrySet()) {
            String value = props.getProperty(entry.getKey(), "");
            entry.getValue().setText(value);
        }
    }

    private AppConfig buildConfigFromFields() throws IOException {
        java.util.Properties props = new java.util.Properties();
        for (Map.Entry<String, TextField> entry : fields.entrySet()) {
            props.setProperty(entry.getKey(), entry.getValue().getText());
        }
        return AppConfig.fromProperties(props);
    }

    private void saveCurrentProfile() {
        String name = profileCombo.getValue();
        if (name == null || name.isEmpty()) {
            saveAsNewProfile();
            return;
        }
        try {
            AppConfig config = buildConfigFromFields();
            profileManager.saveProfile(name, config);
            profileManager.setActiveProfile(name);
        } catch (IOException e) {
            showError("Failed to save profile: " + e.getMessage());
        }
    }

    private void saveAsNewProfile() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Save Profile As");
        dialog.setHeaderText("Enter a name for this profile:");
        dialog.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) {
                try {
                    AppConfig config = buildConfigFromFields();
                    profileManager.saveProfile(name, config);
                    profileManager.setActiveProfile(name);
                    refreshProfileList();
                    profileCombo.setValue(name);
                } catch (IOException e) {
                    showError("Failed to save profile: " + e.getMessage());
                }
            }
        });
    }

    private void deleteCurrentProfile() {
        String name = profileCombo.getValue();
        if (name == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete profile '" + name + "'?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    profileManager.deleteProfile(name);
                    refreshProfileList();
                } catch (IOException e) {
                    showError("Failed to delete profile: " + e.getMessage());
                }
            }
        });
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.showAndWait();
    }

    public BorderPane getRoot() { return root; }
}
