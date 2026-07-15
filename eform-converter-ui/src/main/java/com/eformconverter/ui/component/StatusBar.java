package com.eformconverter.ui.component;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class StatusBar {

    private final HBox root;
    private final Label statusLabel;
    private final Label profileLabel;
    private final ProgressIndicator progressIndicator;

    public StatusBar() {
        root = new HBox(10);
        root.setPadding(new Insets(6, 12, 6, 12));
        root.setAlignment(Pos.CENTER_LEFT);
        root.getStyleClass().add("status-bar");

        statusLabel = new Label("Ready");
        statusLabel.getStyleClass().add("status-text");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        profileLabel = new Label("No profile loaded");
        profileLabel.getStyleClass().add("profile-label");

        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(16, 16);
        progressIndicator.setVisible(false);

        root.getChildren().addAll(progressIndicator, statusLabel, spacer, profileLabel);
    }

    public HBox getRoot() { return root; }

    public void setStatus(String text) { statusLabel.setText(text); }

    public void setProfile(String name) { profileLabel.setText("Profile: " + name); }

    public void setRunning(boolean running) {
        progressIndicator.setVisible(running);
        if (running) {
            progressIndicator.setProgress(-1);
        }
    }
}
