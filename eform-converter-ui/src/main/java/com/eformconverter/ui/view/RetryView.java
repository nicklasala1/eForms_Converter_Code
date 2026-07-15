package com.eformconverter.ui.view;

import com.eformconverter.Converter;
import com.eformconverter.FormResult;
import com.eformconverter.ui.service.ProfileManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

public class RetryView {

    private final BorderPane root;
    private final TableView<FormResult> failureTable;
    private final ObservableList<FormResult> failures = FXCollections.observableArrayList();
    private final Label statusLabel;

    public RetryView() {
        root = new BorderPane();
        root.setPadding(new Insets(16));

        Button retryAllBtn = new Button("Retry All Failed");
        retryAllBtn.setOnAction(e -> retryAll());
        Button clearBtn = new Button("Clear");
        clearBtn.setOnAction(e -> failures.clear());

        statusLabel = new Label("");

        HBox toolbar = new HBox(10, retryAllBtn, clearBtn, statusLabel);
        toolbar.setPadding(new Insets(0, 0, 10, 0));

        failureTable = createTable();

        root.setTop(toolbar);
        root.setCenter(failureTable);
    }

    @SuppressWarnings("unchecked")
    private TableView<FormResult> createTable() {
        TableView<FormResult> table = new TableView<>(failures);

        TableColumn<FormResult, Integer> indexCol = new TableColumn<>("Index");
        indexCol.setCellValueFactory(new PropertyValueFactory<>("index"));
        indexCol.setPrefWidth(60);

        TableColumn<FormResult, String> formIdCol = new TableColumn<>("Form ID");
        formIdCol.setCellValueFactory(new PropertyValueFactory<>("formId"));
        formIdCol.setPrefWidth(280);

        TableColumn<FormResult, String> storeCol = new TableColumn<>("Object Store");
        storeCol.setCellValueFactory(new PropertyValueFactory<>("objectStore"));
        storeCol.setPrefWidth(150);

        TableColumn<FormResult, String> errorCol = new TableColumn<>("Error");
        errorCol.setCellValueFactory(new PropertyValueFactory<>("errorMessage"));
        errorCol.setPrefWidth(300);

        TableColumn<FormResult, Void> actionCol = new TableColumn<>("Action");
        actionCol.setPrefWidth(80);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button retryBtn = new Button("Retry");
            {
                retryBtn.setOnAction(e -> retryRow(getTableRow().getItem()));
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : retryBtn);
            }
        });

        table.getColumns().addAll(indexCol, formIdCol, storeCol, errorCol, actionCol);
        table.setPlaceholder(new Label("No failed forms to retry."));
        return table;
    }

    public void addFailures(java.util.List<FormResult> results) {
        for (FormResult r : results) {
            if (r.isFailed()) {
                failures.add(r);
            }
        }
    }

    private void retryRow(FormResult failed) {
        if (failed == null) return;
        new Thread(() -> {
            ProfileManager pm = new ProfileManager();
            try {
                var config = pm.loadActive();
                if (config == null) return;
                String[] formData = {failed.getFormId(), "", failed.getFormId(), "", failed.getObjectStore()};
                Converter converter = new Converter();
                FormResult result = converter.runSingle(config, formData);
                Platform.runLater(() -> {
                    if (result.isSuccess()) {
                        failures.remove(failed);
                        statusLabel.setText("Retry succeeded: " + failed.getFormId());
                    } else {
                        statusLabel.setText("Retry failed: " + result.getErrorMessage());
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Retry error: " + e.getMessage()));
            }
        }).start();
    }

    private void retryAll() {
        statusLabel.setText("Retrying " + failures.size() + " forms...");
        var toRetry = new java.util.ArrayList<>(failures);
        new Thread(() -> {
            ProfileManager pm = new ProfileManager();
            try {
                var config = pm.loadActive();
                if (config == null) return;
                Converter converter = new Converter();
                int retried = 0;
                for (FormResult failed : toRetry) {
                    String[] formData = {failed.getFormId(), "", failed.getFormId(), "", failed.getObjectStore()};
                    FormResult result = converter.runSingle(config, formData);
                    if (result.isSuccess()) {
                        Platform.runLater(() -> failures.remove(failed));
                    }
                    retried++;
                    int count = retried;
                    Platform.runLater(() -> statusLabel.setText("Retried " + count + "/" + toRetry.size()));
                }
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Retry error: " + e.getMessage()));
            }
        }).start();
    }

    public BorderPane getRoot() { return root; }
}
