package com.eformconverter;

public class FormResult {

    public enum Status { SUCCESS, FAILED, SKIPPED }

    private final int index;
    private final String formId;
    private final String objectStore;
    private final Status status;
    private final String errorMessage;
    private final long durationMs;

    public FormResult(int index, String formId, String objectStore, Status status, String errorMessage, long durationMs) {
        this.index = index;
        this.formId = formId;
        this.objectStore = objectStore;
        this.status = status;
        this.errorMessage = errorMessage;
        this.durationMs = durationMs;
    }

    public int getIndex() { return index; }
    public String getFormId() { return formId; }
    public String getObjectStore() { return objectStore; }
    public Status getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public long getDurationMs() { return durationMs; }

    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isFailed() { return status == Status.FAILED; }
}
