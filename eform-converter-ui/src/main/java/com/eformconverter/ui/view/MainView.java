package com.eformconverter.ui.view;

import com.eformconverter.ui.component.StatusBar;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class MainView {

    private final BorderPane root;
    private final StackPane contentArea;
    private final StatusBar statusBar;

    private final ConfigEditorView configEditorView;
    private final ConversionRunView conversionRunView;
    private final LogMonitorView logMonitorView;
    private final PdfBrowserView pdfBrowserView;
    private final RetryView retryView;
    private final ReportView reportView;

    public MainView() {
        root = new BorderPane();
        contentArea = new StackPane();
        statusBar = new StatusBar();

        configEditorView = new ConfigEditorView();
        conversionRunView = new ConversionRunView();
        logMonitorView = new LogMonitorView();
        pdfBrowserView = new PdfBrowserView();
        retryView = new RetryView();
        reportView = new ReportView();

        root.setLeft(createSidebar());
        root.setCenter(contentArea);
        root.setBottom(statusBar.getRoot());

        showView(configEditorView.getRoot());
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.setPadding(new Insets(10));
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(180);

        Label title = new Label("eForms");
        title.getStyleClass().add("sidebar-title");
        title.setPadding(new Insets(0, 0, 16, 0));

        ToggleGroup navGroup = new ToggleGroup();

        ToggleButton configBtn = createNavButton("⚙  Configuration", navGroup, configEditorView.getRoot());
        ToggleButton runBtn = createNavButton("▶  Run", navGroup, conversionRunView.getRoot());
        ToggleButton logsBtn = createNavButton("≣  Logs", navGroup, logMonitorView.getRoot());
        ToggleButton pdfsBtn = createNavButton("📁  PDFs", navGroup, pdfBrowserView.getRoot());
        ToggleButton retryBtn = createNavButton("↻  Retry", navGroup, retryView.getRoot());
        ToggleButton reportsBtn = createNavButton("📊  Reports", navGroup, reportView.getRoot());

        configBtn.setSelected(true);

        sidebar.getChildren().addAll(title, configBtn, runBtn, logsBtn, pdfsBtn, retryBtn, reportsBtn);
        return sidebar;
    }

    private ToggleButton createNavButton(String text, ToggleGroup group, Node targetView) {
        ToggleButton btn = new ToggleButton(text);
        btn.setToggleGroup(group);
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            if (btn.isSelected()) {
                showView(targetView);
            } else {
                btn.setSelected(true);
            }
        });
        return btn;
    }

    private void showView(Node view) {
        contentArea.getChildren().setAll(view);
    }

    public BorderPane getRoot() {
        return root;
    }

    public StatusBar getStatusBar() {
        return statusBar;
    }
}
