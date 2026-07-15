package com.eformconverter;

import java.util.Collections;
import java.util.List;

public class RunReport {

    private final int totalForms;
    private final int processed;
    private final int succeeded;
    private final int failed;
    private final long totalDurationMs;
    private final List<FormResult> results;

    public RunReport(int totalForms, int processed, int succeeded, int failed, long totalDurationMs, List<FormResult> results) {
        this.totalForms = totalForms;
        this.processed = processed;
        this.succeeded = succeeded;
        this.failed = failed;
        this.totalDurationMs = totalDurationMs;
        this.results = Collections.unmodifiableList(results);
    }

    public int getTotalForms() { return totalForms; }
    public int getProcessed() { return processed; }
    public int getSucceeded() { return succeeded; }
    public int getFailed() { return failed; }
    public long getTotalDurationMs() { return totalDurationMs; }
    public List<FormResult> getResults() { return results; }

    public double getSuccessRate() {
        return processed == 0 ? 0.0 : (double) succeeded / processed * 100.0;
    }

    public long getAverageDurationMs() {
        return processed == 0 ? 0 : totalDurationMs / processed;
    }
}
