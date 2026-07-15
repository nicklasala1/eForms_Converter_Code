package com.eformconverter.ui.service;

import com.eformconverter.*;
import com.eformconverter.config.AppConfig;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class ConversionService extends Service<RunReport> {

    private final AppConfig config;
    private Consumer<FormResult> onFormResult;
    private volatile boolean paused;
    private volatile CountDownLatch pauseLatch = new CountDownLatch(1);

    public ConversionService(AppConfig config) {
        this.config = config;
    }

    public void setOnFormResult(Consumer<FormResult> callback) {
        this.onFormResult = callback;
    }

    @Override
    protected Task<RunReport> createTask() {
        return new Task<>() {
            @Override
            protected RunReport call() {
                Task<RunReport> self = this;
                ConversionListener listener = new ConversionListener() {
                    @Override
                    public void onStart(int totalForms, int startIndex) {
                        updateMessage("Starting... " + totalForms + " forms to process");
                        updateProgress(startIndex, totalForms);
                    }

                    @Override
                    public void onFormSuccess(int index, String formId, String objectStore, long durationMs) {
                        updateProgress(index + 1, -1);
                        updateMessage("Processed " + (index + 1) + " — " + formId);
                        if (onFormResult != null) {
                            onFormResult.accept(new FormResult(index, formId, objectStore,
                                    FormResult.Status.SUCCESS, null, durationMs));
                        }
                    }

                    @Override
                    public void onFormFailure(int index, String formId, String objectStore, String errorMessage) {
                        updateMessage("Failed " + (index + 1) + " — " + formId);
                        if (onFormResult != null) {
                            onFormResult.accept(new FormResult(index, formId, objectStore,
                                    FormResult.Status.FAILED, errorMessage, 0));
                        }
                    }

                    @Override
                    public void onComplete(RunReport report) {
                        updateMessage("Complete — " + report.getSucceeded() + " succeeded, " + report.getFailed() + " failed");
                        updateProgress(report.getProcessed(), report.getProcessed());
                    }
                };

                ConversionControl control = new ConversionControl() {
                    @Override
                    public boolean isCancelled() {
                        return self.isCancelled();
                    }

                    @Override
                    public void checkPause() throws InterruptedException {
                        while (paused && !self.isCancelled()) {
                            updateMessage("Paused");
                            pauseLatch.await(200, TimeUnit.MILLISECONDS);
                        }
                    }
                };

                Converter converter = new Converter();
                return converter.run(config, listener, control);
            }
        };
    }

    public void pauseConversion() {
        paused = true;
        pauseLatch = new CountDownLatch(1);
    }

    public void resumeConversion() {
        paused = false;
        pauseLatch.countDown();
    }

    public boolean isPaused() {
        return paused;
    }
}
