package com.eformconverter;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RunReportTest {

    @Test
    void getSuccessRate_mixedResults() {
        List<FormResult> results = Arrays.asList(
                new FormResult(0, "a", "s", FormResult.Status.SUCCESS, null, 100),
                new FormResult(1, "b", "s", FormResult.Status.SUCCESS, null, 200),
                new FormResult(2, "c", "s", FormResult.Status.FAILED, "err", 50)
        );

        RunReport report = new RunReport(10, 3, 2, 1, 5000, results);

        assertEquals(10, report.getTotalForms());
        assertEquals(3, report.getProcessed());
        assertEquals(2, report.getSucceeded());
        assertEquals(1, report.getFailed());
        assertEquals(66.66, report.getSuccessRate(), 0.67);
    }

    @Test
    void getSuccessRate_allSuccess() {
        List<FormResult> results = Arrays.asList(
                new FormResult(0, "a", "s", FormResult.Status.SUCCESS, null, 100),
                new FormResult(1, "b", "s", FormResult.Status.SUCCESS, null, 200)
        );

        RunReport report = new RunReport(2, 2, 2, 0, 3000, results);
        assertEquals(100.0, report.getSuccessRate(), 0.01);
    }

    @Test
    void getSuccessRate_allFailure() {
        List<FormResult> results = Arrays.asList(
                new FormResult(0, "a", "s", FormResult.Status.FAILED, "err", 100),
                new FormResult(1, "b", "s", FormResult.Status.FAILED, "err", 200)
        );

        RunReport report = new RunReport(2, 2, 0, 2, 3000, results);
        assertEquals(0.0, report.getSuccessRate(), 0.01);
    }

    @Test
    void getSuccessRate_zeroProcessed_noDivisionByZero() {
        RunReport report = new RunReport(0, 0, 0, 0, 0, Collections.emptyList());
        assertEquals(0.0, report.getSuccessRate(), 0.01);
    }

    @Test
    void getAverageDurationMs_calculatesCorrectly() {
        RunReport report = new RunReport(5, 4, 4, 0, 2000, Collections.emptyList());
        assertEquals(500, report.getAverageDurationMs());
    }

    @Test
    void getAverageDurationMs_zeroProcessed_noDivisionByZero() {
        RunReport report = new RunReport(0, 0, 0, 0, 0, Collections.emptyList());
        assertEquals(0, report.getAverageDurationMs());
    }

    @Test
    void getResults_returnsUnmodifiableList() {
        List<FormResult> results = Arrays.asList(
                new FormResult(0, "a", "s", FormResult.Status.SUCCESS, null, 100)
        );
        RunReport report = new RunReport(1, 1, 1, 0, 100, results);

        assertThrows(UnsupportedOperationException.class, () ->
                report.getResults().add(new FormResult(1, "b", "s", FormResult.Status.SUCCESS, null, 50)));
    }
}
