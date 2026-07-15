package com.eformconverter.ui.view;

import com.eformconverter.FormResult;
import com.eformconverter.RunReport;
import com.eformconverter.ui.service.ConversionService;
import com.eformconverter.ui.service.ProfileManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

public class ConversionRunView {

    private final BorderPane root;
    private final ProgressBar progressBar;
    private final Label progressLabel;
    private final Label summaryLabel;
    private final Button startBtn;
    private final Button pauseBtn;
    private final Button cancelBtn;
    private final TableView<FormResult> resultTable;
    private final ObservableList<FormResult> results = FXCollections.observableArrayList();

    private ConversionService conversionService;

    public ConversionRunView() {
        root = new BorderPane();
        root.setPadding(new Insets(16));

        startBtn = new Button("Start Conversion");
        startBtn.getStyleClass().add("primary-button");
        pauseBtn = new Button("Pause");
        pauseBtn.setDisable(true);
        cancelBtn = new Button("Cancel");
        cancelBtn.setDisable(true);

        HBox controls = new HBox(10, startBtn, pauseBtn, cancelBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        progressBar = new ProgressBar(0);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(progressBar, Priority.ALWAYS);

        progressLabel = new Label("Ready to convert");
        summaryLabel = new Label("");

        VBox topSection = new VBox(10, controls, progressBar, progressLabel, summaryLabel);
        topSection.setPadding(new Insets(0, 0, 16, 0));

        resultTable = createResultTable();

        root.setTop(topSection);
        root.setCenter(resultTable);

        setupActions();
    }

    @SuppressWarnings("unchecked")
    private TableView<FormResult> createResultTable() {
        TableView<FormResult> table = new TableView<>(results);

        TableColumn<FormResult, Integer> indexCol = new TableColumn<>("Index");
        indexCol.setCellValueFactory(new PropertyValueFactory<>("index"));
        indexCol.setPrefWidth(60);

        TableColumn<FormResult, String> formIdCol = new TableColumn<>("Form ID");
        formIdCol.setCellValueFactory(new PropertyValueFactory<>("formId"));
        formIdCol.setPrefWidth(280);

        TableColumn<FormResult, String> storeCol = new TableColumn<>("Object Store");
        storeCol.setCellValueFactory(new PropertyValueFactory<>("objectStore"));
        storeCol.setPrefWidth(150);

        TableColumn<FormResult, FormResult.Status> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(80);

        TableColumn<FormResult, Long> durationCol = new TableColumn<>("Duration (ms)");
        durationCol.setCellValueFactory(new PropertyValueFactory<>("durationMs"));
        durationCol.setPrefWidth(100);

        TableColumn<FormResult, String> errorCol = new TableColumn<>("Error");
        errorCol.setCellValueFactory(new PropertyValueFactory<>("errorMessage"));
        errorCol.setPrefWidth(300);

        table.getColumns().addAll(indexCol, formIdCol, storeCol, statusCol, durationCol, errorCol);
        table.setPlaceholder(new Label("No conversion results yet. Click 'Start Conversion' to begin."));
        return table;
    }

    private void setupActions() {
        startBtn.setOnAction(e -> startConversion());
        pauseBtn.setOnAction(e -> togglePause());
        cancelBtn.setOnAction(e -> cancelConversion());
    }

    private void startConversion() {
        results.clear();
        ProfileManager pm = new ProfileManager();
        try {
            var config = pm.loadActive();
            if (config == null) {
                showError("No active profile. Please configure a profile first.");
                return;
            }

            conversionService = new ConversionService(config);
            conversionService.setOnFormResult(result -> Platform.runLater(() -> {
                results.add(result);
                resultTable.scrollTo(result);
            }));

            progressBar.progressProperty().bind(conversionService.progressProperty());
            progressLabel.textProperty().bind(conversionService.messageProperty());

            conversionService.setOnSucceeded(event -> {
                RunReport report = conversionService.getValue();
                summaryLabel.setText(String.format("Complete — %d processed, %d succeeded, %d failed (%.1f%%)",
                        report.getProcessed(), report.getSucceeded(), report.getFailed(), report.getSuccessRate()));
                setRunningState(false);
            });

            conversionService.setOnFailed(event -> {
                summaryLabel.setText("Conversion failed: " + conversionService.getException().getMessage());
                setRunningState(false);
            });

            conversionService.setOnCancelled(event -> {
                summaryLabel.setText("Conversion cancelled.");
                setRunningState(false);
            });

            conversionService.start();
            setRunningState(true);
        } catch (Exception ex) {
            showError("Failed to start: " + ex.getMessage());
        }
    }

    private void togglePause() {
        if (conversionService == null) return;
        if (conversionService.isPaused()) {
            conversionService.resumeConversion();
            pauseBtn.setText("Pause");
        } else {
            conversionService.pauseConversion();
            pauseBtn.setText("Resume");
        }
    }

    private void cancelConversion() {
        if (conversionService != null) {
            conversionService.cancel();
        }
    }

    private void setRunningState(boolean running) {
        startBtn.setDisable(running);
        pauseBtn.setDisable(!running);
        cancelBtn.setDisable(!running);
        if (!running) {
            progressBar.progressProperty().unbind();
            progressLabel.textProperty().unbind();
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.showAndWait();
    }

    public BorderPane getRoot() { return root; }
}
