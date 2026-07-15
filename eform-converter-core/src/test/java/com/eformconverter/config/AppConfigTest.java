package com.eformconverter.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    @Test
    void fromProperties_setsAllGettersCorrectly() {
        Properties props = new Properties();
        props.setProperty("base.path", "C:\\Data");
        props.setProperty("config.folder", "config");
        props.setProperty("input.folder", "input");
        props.setProperty("export.target.folder", "output");
        props.setProperty("log.folder", "logs");
        props.setProperty("filenet.ce.uri", "https://filenet.example.com/wsi");
        props.setProperty("filenet.username", "admin");
        props.setProperty("filenet.password", "secret");
        props.setProperty("filenet.domain.name", "P8Domain");

        AppConfig config = AppConfig.fromProperties(props);

        assertEquals("C:\\Data", config.getBasePath());
        assertEquals("config", config.getConfigFolder());
        assertEquals("input", config.getInputFolder());
        assertEquals("output", config.getExportTargetFolder());
        assertEquals("logs", config.getLogFolder());
        assertEquals("https://filenet.example.com/wsi", config.getFileNetCeUri());
        assertEquals("admin", config.getUsername());
        assertEquals("secret", config.getPassword());
        assertEquals("P8Domain", config.getDomainName());
    }

    @Test
    void fromProperties_defaultValues() {
        Properties props = new Properties();
        AppConfig config = AppConfig.fromProperties(props);

        assertEquals("filenet", config.getPlatformId());
        assertEquals("p8:", config.getP8UriPrefix());
        assertEquals("sourceRecordMetadata", config.getSourceRecordColumn());
        assertEquals("org.sqlite.JDBC", config.getJdbcDriverClass());
        assertEquals("checkpoint.txt", config.getCheckpointFile());
        assertEquals(".pdf", config.getPdfExtension());
    }

    @Test
    void derivedPaths_composeCorrectly() {
        Properties props = new Properties();
        props.setProperty("base.path", "E:\\");
        props.setProperty("config.folder", "config");
        props.setProperty("input.folder", "input");
        props.setProperty("export.target.folder", "output");
        props.setProperty("log.folder", "logs");
        props.setProperty("sqlite.db.file", "trax.sqlite");
        props.setProperty("converter.log.file", "converter.log");
        props.setProperty("wcm.config.file", "wcm.properties");

        AppConfig config = AppConfig.fromProperties(props);

        assertTrue(config.getExtractPath().toString().contains("input"));
        assertTrue(config.getExtractPath().toString().contains("trax.sqlite"));
        assertTrue(config.getIntegrationPath().toString().contains("config"));
        assertTrue(config.getConverterLogPath().toString().contains("converter.log"));
        assertTrue(config.getWcmConfigPath().toString().contains("wcm.properties"));
    }

    @Test
    void objectStoreGuidMap_buildsFromPrefixedKeys() {
        Properties props = new Properties();
        props.setProperty("object.store.guid.StoreA", "{AAA}");
        props.setProperty("object.store.guid.StoreB", "{BBB}");
        props.setProperty("unrelated.key", "ignored");

        AppConfig config = AppConfig.fromProperties(props);

        assertEquals("{AAA}", config.getObjectStoreGuid("StoreA"));
        assertEquals("{BBB}", config.getObjectStoreGuid("StoreB"));
        assertEquals("", config.getObjectStoreGuid("NonExistent"));
        assertEquals(2, config.getObjectStoreGuids().size());
    }

    @Test
    void saveAndReload_roundTrips(@TempDir Path tempDir) throws IOException {
        Properties props = new Properties();
        props.setProperty("base.path", "C:\\Test");
        props.setProperty("filenet.username", "testuser");
        props.setProperty("object.store.guid.MyStore", "{12345}");

        AppConfig original = AppConfig.fromProperties(props);
        Path file = tempDir.resolve("test.properties");
        original.save(file);

        assertTrue(Files.exists(file));

        AppConfig reloaded = AppConfig.load(file.toString());
        assertEquals("C:\\Test", reloaded.getBasePath());
        assertEquals("testuser", reloaded.getUsername());
        assertEquals("{12345}", reloaded.getObjectStoreGuid("MyStore"));
    }

    @Test
    void setProperty_updatesValue() {
        Properties props = new Properties();
        props.setProperty("filenet.username", "old");
        AppConfig config = AppConfig.fromProperties(props);

        config.setProperty("filenet.username", "new");
        assertEquals("new", config.getUsername());
    }

    @Test
    void setProperty_rebuildsObjectStoreMap() {
        Properties props = new Properties();
        AppConfig config = AppConfig.fromProperties(props);

        assertEquals("", config.getObjectStoreGuid("NewStore"));

        config.setProperty("object.store.guid.NewStore", "{NEW-GUID}");
        assertEquals("{NEW-GUID}", config.getObjectStoreGuid("NewStore"));
    }

    @Test
    void toProperties_returnsAllValues() {
        Properties props = new Properties();
        props.setProperty("base.path", "X:\\");
        props.setProperty("filenet.username", "user1");

        AppConfig config = AppConfig.fromProperties(props);
        Properties exported = config.toProperties();

        assertEquals("X:\\", exported.getProperty("base.path"));
        assertEquals("user1", exported.getProperty("filenet.username"));
    }
}
