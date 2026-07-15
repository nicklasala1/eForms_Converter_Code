package com.eformconverter.ui.service;

import javafx.application.Platform;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.util.Duration;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class LogTailService extends ScheduledService<List<String>> {

    private final Path logFile;
    private long lastPosition = 0;
    private Consumer<List<String>> onNewLines;

    public LogTailService(Path logFile) {
        this.logFile = logFile;
        setPeriod(Duration.millis(500));
    }

    public void setOnNewLines(Consumer<List<String>> callback) {
        this.onNewLines = callback;
    }

    @Override
    protected Task<List<String>> createTask() {
        return new Task<>() {
            @Override
            protected List<String> call() {
                List<String> newLines = new ArrayList<>();
                if (!Files.exists(logFile)) return newLines;

                try (RandomAccessFile raf = new RandomAccessFile(logFile.toFile(), "r")) {
                    if (raf.length() < lastPosition) {
                        lastPosition = 0;
                    }
                    raf.seek(lastPosition);
                    String line;
                    while ((line = raf.readLine()) != null) {
                        newLines.add(line);
                    }
                    lastPosition = raf.getFilePointer();
                } catch (IOException ignored) {}

                if (!newLines.isEmpty() && onNewLines != null) {
                    List<String> lines = new ArrayList<>(newLines);
                    Platform.runLater(() -> onNewLines.accept(lines));
                }
                return newLines;
            }
        };
    }
}
