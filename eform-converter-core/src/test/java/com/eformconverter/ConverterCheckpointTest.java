package com.eformconverter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConverterCheckpointTest {

    private final Converter converter = new Converter();

    @Test
    void readCheckpoint_nonExistentFile_returnsZero(@TempDir Path tempDir) {
        Path nonExistent = tempDir.resolve("no-such-file.txt");
        assertEquals(0, converter.readCheckpoint(nonExistent));
    }

    @Test
    void readCheckpoint_validInteger_returnsValue(@TempDir Path tempDir) throws IOException {
        Path checkpoint = tempDir.resolve("checkpoint.txt");
        Files.writeString(checkpoint, "42");
        assertEquals(42, converter.readCheckpoint(checkpoint));
    }

    @Test
    void readCheckpoint_integerWithWhitespace_trimsParsesCorrectly(@TempDir Path tempDir) throws IOException {
        Path checkpoint = tempDir.resolve("checkpoint.txt");
        Files.writeString(checkpoint, "  99  \n");
        assertEquals(99, converter.readCheckpoint(checkpoint));
    }

    @Test
    void readCheckpoint_garbageContent_returnsZero(@TempDir Path tempDir) throws IOException {
        Path checkpoint = tempDir.resolve("checkpoint.txt");
        Files.writeString(checkpoint, "not a number");
        assertEquals(0, converter.readCheckpoint(checkpoint));
    }

    @Test
    void readCheckpoint_emptyFile_returnsZero(@TempDir Path tempDir) throws IOException {
        Path checkpoint = tempDir.resolve("checkpoint.txt");
        Files.writeString(checkpoint, "");
        assertEquals(0, converter.readCheckpoint(checkpoint));
    }

    @Test
    void writeCheckpoint_createsFileWithValue(@TempDir Path tempDir) {
        Path checkpoint = tempDir.resolve("subdir").resolve("checkpoint.txt");
        converter.writeCheckpoint(checkpoint, 157);

        assertTrue(Files.exists(checkpoint));
        try {
            assertEquals("157", Files.readString(checkpoint).trim());
        } catch (IOException e) {
            fail("Failed to read checkpoint file: " + e.getMessage());
        }
    }

    @Test
    void writeAndReadCheckpoint_roundTrips(@TempDir Path tempDir) {
        Path checkpoint = tempDir.resolve("checkpoint.txt");

        converter.writeCheckpoint(checkpoint, 500);
        assertEquals(500, converter.readCheckpoint(checkpoint));

        converter.writeCheckpoint(checkpoint, 1023);
        assertEquals(1023, converter.readCheckpoint(checkpoint));
    }

    @Test
    void writeCheckpoint_createsParentDirectories(@TempDir Path tempDir) {
        Path deepPath = tempDir.resolve("a").resolve("b").resolve("c").resolve("checkpoint.txt");
        converter.writeCheckpoint(deepPath, 7);

        assertTrue(Files.exists(deepPath));
        assertEquals(7, converter.readCheckpoint(deepPath));
    }
}
