package com.eformconverter.source;

import com.eformconverter.config.AppConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.Properties;
import java.util.logging.LogManager;

import static org.junit.jupiter.api.Assertions.*;

class SourceDocumentsIntegrationTest {

    @TempDir(cleanup = CleanupMode.NEVER)
    static Path tempDir;

    private static Connection conn;
    private static Path dbFile;

    @BeforeAll
    static void setUp() throws Exception {
        dbFile = tempDir.resolve("test.sqlite");
        conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile);
        createSchema();
        insertTestData();
        Files.createDirectories(tempDir.resolve("logs"));
    }

    @AfterAll
    static void tearDown() throws Exception {
        if (conn != null) conn.close();
        LogManager.getLogManager().reset();
    }

    private static void createSchema() throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE SourceRecord (
                    SourceRecordId INTEGER PRIMARY KEY,
                    sourceRecordMetadata TEXT,
                    SourceRecordState TEXT,
                    SourceRecordClass TEXT,
                    SourceRecordLevel INTEGER
                )
            """);
        }
    }

    private static void insertTestData() throws SQLException {
        String insertSql = "INSERT INTO SourceRecord (sourceRecordMetadata, SourceRecordState, SourceRecordClass) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
            ps.setString(1, "{\"Id\":\"aabbccdd11223344556677889900aabb.aabbccdd11223344556677889900ccdd\","
                    + "\"ITXFormTemplate\":\"template0xaabbccdd11223344556677889900eeff\","
                    + "\"ObjectStore\":\"TestStore\","
                    + "\"MimeType\":\"application/x-filenet-formdata\"}");
            ps.setString(2, "Ready");
            ps.setString(3, "FormClassA");
            ps.executeUpdate();

            ps.setString(1, "{\"Id\":\"11223344556677889900aabbccddeeff.11223344556677889900aabbccddeeff\","
                    + "\"ITXFormTemplate\":\"template0x11223344556677889900aabbccddeeff\","
                    + "\"ObjectStore\":\"TestStore\","
                    + "\"MimeType\":\"application/x-filenet-formdata\"}");
            ps.setString(2, "Hold");
            ps.setString(3, "FormClassB");
            ps.executeUpdate();

            ps.setString(1, "{\"Id\":\"xyz\",\"MimeType\":\"application/pdf\",\"ObjectStore\":\"TestStore\"}");
            ps.setString(2, "Ready");
            ps.setString(3, "DocClass");
            ps.executeUpdate();

            ps.setString(1, "{\"Id\":\"excluded\",\"MimeType\":\"application/x-filenet-formdata\",\"ObjectStore\":\"TestStore\"}");
            ps.setString(2, "Completed");
            ps.setString(3, "FormClassC");
            ps.executeUpdate();
        }
    }

    @Test
    void getSourceDocuments_filtersCorrectly() throws Exception {
        Properties props = new Properties();
        props.setProperty("base.path", tempDir.toString());
        props.setProperty("input.folder", "");
        props.setProperty("sqlite.db.file", dbFile.getFileName().toString());
        props.setProperty("export.target.folder", "");
        props.setProperty("log.folder", "logs");
        props.setProperty("sql.log.file", "sql.log");
        props.setProperty("source.record.column", "sourceRecordMetadata");
        props.setProperty("jdbc.driver.class", "org.sqlite.JDBC");

        AppConfig config = AppConfig.fromProperties(props);
        SourceDocuments sourceDocs = new SourceDocuments(config);
        ResultSet rs = sourceDocs.getSourceDocuments();

        int count = 0;
        while (rs.next()) {
            String metadata = rs.getString("sourceRecordMetadata");
            assertTrue(metadata.contains("application/x-filenet-formdata"));
            count++;
        }

        assertEquals(2, count, "Should only return Ready/Hold eForm records");
    }

    @Test
    void getFormGuids_parsesMetadataCorrectly() throws Exception {
        Properties props = new Properties();
        props.setProperty("source.record.column", "sourceRecordMetadata");
        props.setProperty("object.store.guid.TestStore", "{TEST-STORE-GUID}");
        AppConfig config = AppConfig.fromProperties(props);

        SourceDocuments sourceDocs = new SourceDocuments(config);

        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(
                "SELECT sourceRecordMetadata FROM SourceRecord " +
                "WHERE json_extract(sourceRecordMetadata, '$.MimeType') = 'application/x-filenet-formdata' " +
                "AND (SourceRecordState = 'Ready' OR SourceRecordState = 'Hold')");

        ArrayList<String[]> guids = sourceDocs.getFormGuids(rs);

        assertEquals(2, guids.size(), "Should parse 2 valid form records");

        String[] first = guids.get(0);
        assertEquals("{TEST-STORE-GUID}", first[0], "Object store GUID from map");
        assertNotNull(first[1], "Template GUID should be parsed");
        assertNotNull(first[2], "Form data GUID should be parsed");
        assertNotNull(first[3], "File name should be derived");
        assertEquals("TestStore", first[4], "Object store name preserved");
    }
}
