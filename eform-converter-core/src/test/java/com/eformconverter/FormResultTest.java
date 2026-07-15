package com.eformconverter;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FormResultTest {

    @Test
    void constructor_setsAllFields() {
        FormResult result = new FormResult(5, "{FORM-GUID}", "MyStore",
                FormResult.Status.SUCCESS, null, 1234);

        assertEquals(5, result.getIndex());
        assertEquals("{FORM-GUID}", result.getFormId());
        assertEquals("MyStore", result.getObjectStore());
        assertEquals(FormResult.Status.SUCCESS, result.getStatus());
        assertNull(result.getErrorMessage());
        assertEquals(1234, result.getDurationMs());
    }

    @Test
    void isSuccess_trueOnlyForSuccessStatus() {
        FormResult success = new FormResult(0, "id", "store", FormResult.Status.SUCCESS, null, 100);
        FormResult failed = new FormResult(0, "id", "store", FormResult.Status.FAILED, "error", 100);
        FormResult skipped = new FormResult(0, "id", "store", FormResult.Status.SKIPPED, null, 0);

        assertTrue(success.isSuccess());
        assertFalse(failed.isSuccess());
        assertFalse(skipped.isSuccess());
    }

    @Test
    void isFailed_trueOnlyForFailedStatus() {
        FormResult success = new FormResult(0, "id", "store", FormResult.Status.SUCCESS, null, 100);
        FormResult failed = new FormResult(0, "id", "store", FormResult.Status.FAILED, "something broke", 50);

        assertFalse(success.isFailed());
        assertTrue(failed.isFailed());
    }

    @Test
    void failedResult_preservesErrorMessage() {
        FormResult result = new FormResult(3, "form-123", "ObjectStore1",
                FormResult.Status.FAILED, "NullPointerException at line 42", 500);

        assertEquals("NullPointerException at line 42", result.getErrorMessage());
    }
}
