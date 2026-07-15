package com.eformconverter;

public interface ConversionListener {

    void onStart(int totalForms, int startIndex);

    void onFormSuccess(int index, String formId, String objectStore, long durationMs);

    void onFormFailure(int index, String formId, String objectStore, String errorMessage);

    void onComplete(RunReport report);
}
