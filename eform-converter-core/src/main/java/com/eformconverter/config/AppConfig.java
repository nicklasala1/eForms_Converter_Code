package com.eformconverter.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class AppConfig {

    private final Properties props;
    private final Map<String, String> objectStoreGuids;

    private AppConfig(Properties props) {
        this.props = props;
        this.objectStoreGuids = buildObjectStoreMap(props);
    }

    public static AppConfig load(String path) throws IOException {
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(path)) {
            props.load(in);
        }
        return new AppConfig(props);
    }

    public static AppConfig loadFromClasspath() throws IOException {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IOException("application.properties not found on classpath");
            }
            props.load(in);
        }
        return new AppConfig(props);
    }

    public static AppConfig fromProperties(Properties props) {
        return new AppConfig(props);
    }

    private static Map<String, String> buildObjectStoreMap(Properties props) {
        Map<String, String> map = new HashMap<>();
        String prefix = "object.store.guid.";
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith(prefix)) {
                String storeName = key.substring(prefix.length());
                map.put(storeName, props.getProperty(key));
            }
        }
        return Collections.unmodifiableMap(map);
    }

    // --- File Paths ---

    public String getBasePath() {
        return get("base.path");
    }

    public String getConfigFolder() {
        return get("config.folder");
    }

    public String getInputFolder() {
        return get("input.folder");
    }

    public String getExportTargetFolder() {
        return get("export.target.folder");
    }

    public String getLogFolder() {
        return get("log.folder");
    }

    // --- File Names ---

    public String getSqliteDbFile() {
        return get("sqlite.db.file");
    }

    public String getConverterLogFile() {
        return getOrDefault("converter.log.file", "converter.log");
    }

    public String getSqlLogFile() {
        return getOrDefault("sql.log.file", "sql.log");
    }

    public String getOutputFile() {
        return getOrDefault("output.file", "output.log");
    }

    public String getWcmConfigFile() {
        return get("wcm.config.file");
    }

    public String getCheckpointFile() {
        return getOrDefault("checkpoint.file", "checkpoint.txt");
    }

    public String getPdfExtension() {
        return getOrDefault("pdf.extension", ".pdf");
    }

    // --- FileNet Connection ---

    public String getFileNetCeUri() {
        return get("filenet.ce.uri");
    }

    public String getWorkplaceUrl() {
        return get("workplace.url");
    }

    public String getWorkplaceBrowseUrl() {
        return get("workplace.browse.url");
    }

    // --- Credentials ---

    public String getUsername() {
        return get("filenet.username");
    }

    public String getPassword() {
        return get("filenet.password");
    }

    // --- FileNet Configuration ---

    public String getDomainName() {
        return get("filenet.domain.name");
    }

    public String getSessionName() {
        return get("filenet.session.name");
    }

    public String getPlatformId() {
        return getOrDefault("filenet.platform.id", "filenet");
    }

    public String getP8UriPrefix() {
        return getOrDefault("p8.uri.prefix", "p8:");
    }

    // --- Database ---

    public String getSourceRecordColumn() {
        return getOrDefault("source.record.column", "sourceRecordMetadata");
    }

    public String getJdbcDriverClass() {
        return getOrDefault("jdbc.driver.class", "org.sqlite.JDBC");
    }

    // --- Object Stores ---

    public Map<String, String> getObjectStoreGuids() {
        return objectStoreGuids;
    }

    public String getObjectStoreGuid(String storeName) {
        return objectStoreGuids.getOrDefault(storeName, "");
    }

    // --- Derived Paths ---

    public Path getCheckpointPath() {
        return Paths.get(getBasePath(), getExportTargetFolder(), getCheckpointFile());
    }

    public Path getExtractPath() {
        return Paths.get(getBasePath(), getInputFolder(), getSqliteDbFile());
    }

    public Path getIntegrationPath() {
        return Paths.get(getBasePath(), getConfigFolder());
    }

    public Path getConverterLogPath() {
        return Paths.get(getBasePath(), getExportTargetFolder(), getLogFolder(), getConverterLogFile());
    }

    public Path getSqlLogPath() {
        return Paths.get(getBasePath(), getExportTargetFolder(), getLogFolder(), getSqlLogFile());
    }

    public Path getOutputPath() {
        return Paths.get(getBasePath(), getExportTargetFolder(), getLogFolder(), getOutputFile());
    }

    public Path getWcmConfigPath() {
        return Paths.get(getBasePath(), getConfigFolder(), getWcmConfigFile());
    }

    // --- Persistence ---

    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        try (OutputStream out = Files.newOutputStream(path)) {
            props.store(out, "eForms Converter Configuration - " + LocalDateTime.now());
        }
    }

    public Properties toProperties() {
        Properties copy = new Properties();
        copy.putAll(props);
        return copy;
    }

    public void setProperty(String key, String value) {
        props.setProperty(key, value);
        if (key.startsWith("object.store.guid.")) {
            // Rebuild the object store map when an entry changes
            java.lang.reflect.Field f;
            try {
                f = AppConfig.class.getDeclaredField("objectStoreGuids");
                f.setAccessible(true);
                f.set(this, buildObjectStoreMap(props));
            } catch (Exception ignored) {}
        }
    }

    // --- Helpers ---

    private String get(String key) {
        return props.getProperty(key, "");
    }

    private String getOrDefault(String key, String defaultValue) {
        return props.getProperty(key, defaultValue);
    }
}
