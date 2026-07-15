package com.eformconverter.source;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SourceDocumentsTest {

    @Test
    void hexToGuid_convertsWithCorrectByteSwap() {
        // 32-char hex representing a GUID in little-endian byte order
        String hex = "0123456789abcdef0123456789abcdef";
        String result = SourceDocuments.hexToGuid(hex);

        // Byte-swap groups: bytes 0-3 reversed, 4-5 reversed, 6-7 reversed, rest as-is
        assertEquals("{67452301-ab89-efcd-0123-456789abcdef}", result);
    }

    @Test
    void hexToGuidNoBraces_sameLogicWithoutBraces() {
        String hex = "0123456789abcdef0123456789abcdef";
        String result = SourceDocuments.hexToGuidNoBraces(hex);

        assertEquals("67452301-ab89-efcd-0123-456789abcdef", result);
    }

    @Test
    void hexToGuid_realWorldExample() {
        // A realistic FileNet-style hex ID
        String hex = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6";
        String result = SourceDocuments.hexToGuid(hex);

        // First 4 bytes reversed: a1b2c3d4 -> d4c3b2a1
        // Next 2 bytes reversed: e5f6 -> f6e5
        // Next 2 bytes reversed: a7b8 -> b8a7
        // Remaining unchanged: c9d0-e1f2a3b4c5d6
        assertEquals("{d4c3b2a1-f6e5-b8a7-c9d0-e1f2a3b4c5d6}", result);
    }

    @Test
    void getJsonProperty_extractsExistingProperty() {
        String json = "{\"Id\":\"doc123\",\"MimeType\":\"application/pdf\"}";
        assertEquals("doc123", SourceDocuments.getJsonProperty(json, "Id"));
        assertEquals("application/pdf", SourceDocuments.getJsonProperty(json, "MimeType"));
    }

    @Test
    void getJsonProperty_returnsNullForMissingProperty() {
        String json = "{\"Id\":\"doc123\"}";
        assertNull(SourceDocuments.getJsonProperty(json, "NonExistent"));
    }

    @Test
    void getJsonProperty_returnsNullForMalformedJson() {
        assertNull(SourceDocuments.getJsonProperty("not json at all", "Id"));
    }

    @Test
    void getJsonProperty_returnsNullForNullInput() {
        assertNull(SourceDocuments.getJsonProperty(null, "Id"));
    }

    @Test
    void getJsonProperty_handlesNestedValues() {
        String json = "{\"ObjectStore\":\"MyStore\",\"ITXFormTemplate\":\"template0x00112233445566778899aabbccddeeff\"}";
        assertEquals("MyStore", SourceDocuments.getJsonProperty(json, "ObjectStore"));
        assertEquals("template0x00112233445566778899aabbccddeeff",
                SourceDocuments.getJsonProperty(json, "ITXFormTemplate"));
    }
}
