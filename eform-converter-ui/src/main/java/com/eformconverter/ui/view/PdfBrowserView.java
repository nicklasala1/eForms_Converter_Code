package com.eformconverter.ui.view;

import com.eformconverter.ui.service.ProfileManager;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.stream.Stream;

public class PdfBrowserView {

    private final BorderPane root;
    private final TreeView<String> fileTree;
    private final Label detailLabel;
    private final Button openBtn;
    private final Button refreshBtn;

    private Path currentRoot;

    public PdfBrowserView() {
        root = new BorderPane();
        root.setPadding(new Insets(16));

        refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction(e -> loadFileTree());
        openBtn = new Button("Open in Viewer");
        openBtn.setDisable(true);
        openBtn.setOnAction(e -> openSelectedPdf());

        HBox toolbar = new HBox(10, refreshBtn, openBtn);
        toolbar.setPadding(new Insets(0, 0, 10, 0));

        detailLabel = new Label("");
        detailLabel.setPadding(new Insets(8, 0, 0, 0));

        fileTree = new TreeView<>();
        fileTree.setShowRoot(true);
        fileTree.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null && selected.isLeaf()) {
                openBtn.setDisable(false);
                Path file = resolveTreePath(selected);
                if (file != null && Files.exists(file)) {
                    try {
                        long size = Files.size(file);
                        detailLabel.setText(String.format("File: %s | Size: %d KB | Modified: %s",
                                file.getFileName(), size / 1024,
                                Files.getLastModifiedTime(file)));
                    } catch (IOException ex) {
                        detailLabel.setText(file.toString());
                    }
                }
            } else {
                openBtn.setDisable(true);
                detailLabel.setText("");
            }
        });

        VBox bottomPane = new VBox(detailLabel);
        root.setTop(toolbar);
        root.setCenter(fileTree);
        root.setBottom(bottomPane);

        loadFileTree();
    }

    private void loadFileTree() {
        ProfileManager pm = new ProfileManager();
        try {
            var config = pm.loadActive();
            if (config == null) {
                fileTree.setRoot(new TreeItem<>("No profile loaded"));
                return;
            }
            currentRoot = Paths.get(config.getBasePath(), config.getExportTargetFolder());
            if (!Files.exists(currentRoot)) {
                fileTree.setRoot(new TreeItem<>("Output directory not found: " + currentRoot));
                return;
            }

            TreeItem<String> rootItem = new TreeItem<>(currentRoot.getFileName().toString());
            rootItem.setExpanded(true);
            buildTree(rootItem, currentRoot);
            fileTree.setRoot(rootItem);
        } catch (Exception e) {
            fileTree.setRoot(new TreeItem<>("Error: " + e.getMessage()));
        }
    }

    private void buildTree(TreeItem<String> parent, Path dir) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            stream.sorted().forEach(path -> {
                TreeItem<String> item = new TreeItem<>(path.getFileName().toString());
                if (Files.isDirectory(path)) {
                    try {
                        buildTree(item, path);
                    } catch (IOException ignored) {}
                    if (!item.getChildren().isEmpty()) {
                        parent.getChildren().add(item);
                    }
                } else if (path.toString().toLowerCase().endsWith(".pdf")) {
                    parent.getChildren().add(item);
                }
            });
        }
    }

    private Path resolveTreePath(TreeItem<String> item) {
        if (currentRoot == null || item == null) return null;
        StringBuilder sb = new StringBuilder(item.getValue());
        TreeItem<String> current = item.getParent();
        while (current != null && current.getParent() != null) {
            sb.insert(0, current.getValue() + File.separator);
            current = current.getParent();
        }
        return currentRoot.resolve(sb.toString());
    }

    private void openSelectedPdf() {
        TreeItem<String> selected = fileTree.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Path file = resolveTreePath(selected);
        if (file != null && Files.exists(file)) {
            try {
                Desktop.getDesktop().open(file.toFile());
            } catch (IOException e) {
                detailLabel.setText("Failed to open: " + e.getMessage());
            }
        }
    }

    public BorderPane getRoot() { return root; }
}
