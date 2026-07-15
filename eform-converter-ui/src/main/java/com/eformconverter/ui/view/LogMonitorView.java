package com.eformconverter.ui.view;

import com.eformconverter.ui.service.LogTailService;
import com.eformconverter.ui.service.ProfileManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.nio.file.Path;

public class LogMonitorView {

    private final BorderPane root;
    private final ListView<String> logList;
    private final ObservableList<String> logLines = FXCollections.observableArrayList();
    private final FilteredList<String> filteredLines;
    private final CheckBox showInfo;
    private final CheckBox showWarning;
    private final CheckBox showSevere;
    private final TextField searchField;
    private final CheckBox autoScroll;

    private LogTailService tailService;

    public LogMonitorView() {
        root = new BorderPane();
        root.setPadding(new Insets(16));

        showInfo = new CheckBox("INFO");
        showInfo.setSelected(true);
        showWarning = new CheckBox("WARNING");
        showWarning.setSelected(true);
        showSevere = new CheckBox("SEVERE");
        showSevere.setSelected(true);
        autoScroll = new CheckBox("Auto-scroll");
        autoScroll.setSelected(true);

        searchField = new TextField();
        searchField.setPromptText("Search logs...");
        searchField.setPrefWidth(200);

        Button startBtn = new Button("Start Monitoring");
        startBtn.setOnAction(e -> startTailing());
        Button clearBtn = new Button("Clear");
        clearBtn.setOnAction(e -> logLines.clear());

        HBox toolbar = new HBox(10, showInfo, showWarning, showSevere,
                new Separator(), searchField, new Separator(), autoScroll, startBtn, clearBtn);
        toolbar.setPadding(new Insets(0, 0, 10, 0));

        filteredLines = new FilteredList<>(logLines, this::matchesFilter);
        showInfo.setOnAction(e -> filteredLines.setPredicate(this::matchesFilter));
        showWarning.setOnAction(e -> filteredLines.setPredicate(this::matchesFilter));
        showSevere.setOnAction(e -> filteredLines.setPredicate(this::matchesFilter));
        searchField.textProperty().addListener((obs, o, n) -> filteredLines.setPredicate(this::matchesFilter));

        logList = new ListView<>(filteredLines);
        logList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                getStyleClass().removeAll("log-severe", "log-warning", "log-info");
                if (item != null) {
                    if (item.contains("SEVERE")) getStyleClass().add("log-severe");
                    else if (item.contains("WARNING")) getStyleClass().add("log-warning");
                    else getStyleClass().add("log-info");
                }
            }
        });

        root.setTop(toolbar);
        root.setCenter(logList);
    }

    private boolean matchesFilter(String line) {
        if (line.contains("SEVERE") && !showSevere.isSelected()) return false;
        if (line.contains("WARNING") && !showWarning.isSelected()) return false;
        if (line.contains("INFO") && !showInfo.isSelected()) return false;

        String search = searchField.getText();
        if (search != null && !search.isEmpty()) {
            return line.toLowerCase().contains(search.toLowerCase());
        }
        return true;
    }

    private void startTailing() {
        if (tailService != null) {
            tailService.cancel();
        }

        ProfileManager pm = new ProfileManager();
        try {
            var config = pm.loadActive();
            if (config == null) return;
            Path logPath = config.getConverterLogPath();

            tailService = new LogTailService(logPath);
            tailService.setOnNewLines(lines -> {
                logLines.addAll(lines);
                if (autoScroll.isSelected() && !logLines.isEmpty()) {
                    logList.scrollTo(logLines.size() - 1);
                }
            });
            tailService.start();
        } catch (Exception e) {
            logLines.add("ERROR: Failed to start log monitoring: " + e.getMessage());
        }
    }

    public BorderPane getRoot() { return root; }
}
