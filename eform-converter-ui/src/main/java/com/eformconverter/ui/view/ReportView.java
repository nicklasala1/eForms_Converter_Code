package com.eformconverter.ui.view;

import com.eformconverter.RunReport;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class ReportView {

    private final BorderPane root;
    private final Label totalLabel;
    private final Label processedLabel;
    private final Label succeededLabel;
    private final Label failedLabel;
    private final Label rateLabel;
    private final Label durationLabel;
    private final Label avgLabel;
    private final Button exportBtn;

    private RunReport lastReport;

    public ReportView() {
        root = new BorderPane();
        root.setPadding(new Insets(16));

        totalLabel = createStatLabel("Total Forms", "—");
        processedLabel = createStatLabel("Processed", "—");
        succeededLabel = createStatLabel("Succeeded", "—");
        failedLabel = createStatLabel("Failed", "—");
        rateLabel = createStatLabel("Success Rate", "—");
        durationLabel = createStatLabel("Total Duration", "—");
        avgLabel = createStatLabel("Avg per Form", "—");

        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(24);
        statsGrid.setVgap(16);
        statsGrid.setPadding(new Insets(16));
        statsGrid.add(totalLabel, 0, 0);
        statsGrid.add(processedLabel, 1, 0);
        statsGrid.add(succeededLabel, 2, 0);
        statsGrid.add(failedLabel, 3, 0);
        statsGrid.add(rateLabel, 0, 1);
        statsGrid.add(durationLabel, 1, 1);
        statsGrid.add(avgLabel, 2, 1);

        exportBtn = new Button("Export to CSV");
        exportBtn.setDisable(true);
        exportBtn.setOnAction(e -> exportReport());

        VBox content = new VBox(20, statsGrid, exportBtn);
        content.setAlignment(Pos.TOP_LEFT);
        root.setCenter(content);

        Label placeholder = new Label("Run a conversion to see results here.");
        placeholder.setStyle("-fx-text-fill: #888;");
        root.setBottom(placeholder);
    }

    private Label createStatLabel(String title, String value) {
        Label label = new Label(title + "\n" + value);
        label.getStyleClass().add("stat-tile");
        label.setStyle("-fx-font-size: 14; -fx-padding: 12; -fx-border-color: #ddd; -fx-border-radius: 4; -fx-background-color: #f9f9f9; -fx-background-radius: 4; -fx-min-width: 140;");
        return label;
    }

    public void updateReport(RunReport report) {
        this.lastReport = report;
        totalLabel.setText("Total Forms\n" + report.getTotalForms());
        processedLabel.setText("Processed\n" + report.getProcessed());
        succeededLabel.setText("Succeeded\n" + report.getSucceeded());
        failedLabel.setText("Failed\n" + report.getFailed());
        rateLabel.setText(String.format("Success Rate\n%.1f%%", report.getSuccessRate()));
        durationLabel.setText(String.format("Total Duration\n%d s", report.getTotalDurationMs() / 1000));
        avgLabel.setText(String.format("Avg per Form\n%d ms", report.getAverageDurationMs()));
        exportBtn.setDisable(false);
    }

    private void exportReport() {
        if (lastReport == null) return;

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Report");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        chooser.setInitialFileName("conversion-report.csv");
        File file = chooser.showSaveDialog(root.getScene().getWindow());

        if (file != null) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                pw.println("Index,Form ID,Object Store,Status,Error,Duration (ms)");
                for (var result : lastReport.getResults()) {
                    pw.printf("%d,\"%s\",\"%s\",%s,\"%s\",%d%n",
                            result.getIndex(),
                            result.getFormId(),
                            result.getObjectStore(),
                            result.getStatus(),
                            result.getErrorMessage() == null ? "" : result.getErrorMessage().replace("\"", "'"),
                            result.getDurationMs());
                }
                Alert alert = new Alert(Alert.AlertType.INFORMATION, "Report exported to " + file.getPath(), ButtonType.OK);
                alert.showAndWait();
            } catch (IOException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Failed to export: " + e.getMessage(), ButtonType.OK);
                alert.showAndWait();
            }
        }
    }

    public BorderPane getRoot() { return root; }
}
