package com.eformconverter.source;

import com.eformconverter.config.AppConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class SourceDocuments {

    private static final Logger logger = Logger.getLogger(SourceDocuments.class.getName());
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final AppConfig config;

    public SourceDocuments(AppConfig config) {
        this.config = config;
    }

    public ResultSet getSourceDocuments() throws IOException {
        FileHandler fh = new FileHandler(config.getSqlLogPath().toString(), true);
        fh.setFormatter(new SimpleFormatter());
        logger.addHandler(fh);

        String path = config.getExtractPath().toString();
        String sourceRecordColumn = config.getSourceRecordColumn();

        try {
            Class.forName(config.getJdbcDriverClass());
            Connection conn = DriverManager.getConnection("jdbc:sqlite:" + path);
            Statement statement = conn.createStatement();

            String query = "SELECT " + sourceRecordColumn
                    + " FROM SourceRecord"
                    + " WHERE (SourceRecordState = 'Ready' OR SourceRecordState = 'Hold')"
                    + " AND json_extract(" + sourceRecordColumn + ", '$.MimeType') = 'application/x-filenet-formdata'"
                    + " ORDER BY SourceRecordClass, " + sourceRecordColumn + " ASC";

            return statement.executeQuery(query);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, e.toString(), e);
            throw new IOException("Failed to query source documents", e);
        } catch (ClassNotFoundException e) {
            logger.log(Level.SEVERE, e.toString(), e);
            throw new IOException("SQLite JDBC driver not found", e);
        }
    }

    public ArrayList<String[]> getFormGuids(ResultSet rs) throws SQLException {
        ArrayList<String[]> guidSet = new ArrayList<>();
        String sourceRecordColumn = config.getSourceRecordColumn();

        while (rs.next()) {
            String value = rs.getString(sourceRecordColumn);
            String formId = getJsonProperty(value, "Id");
            String templateId = getJsonProperty(value, "ITXFormTemplate");
            String objectStoreName = getJsonProperty(value, "ObjectStore");

            if (formId == null || templateId == null || objectStoreName == null) {
                logger.log(Level.WARNING, "Skipping record with missing fields: " + value);
                continue;
            }

            String[] form = new String[5];
            form[0] = config.getObjectStoreGuid(objectStoreName);
            form[1] = hexToGuid(templateId.substring(templateId.lastIndexOf("x") + 1));
            form[2] = hexToGuid(formId.substring(formId.lastIndexOf(".") + 1));
            form[3] = hexToGuidNoBraces(formId.substring(0, formId.lastIndexOf(".")))
                    + "." + hexToGuidNoBraces(formId.substring(formId.lastIndexOf(".") + 1));
            form[4] = objectStoreName;
            guidSet.add(form);
        }

        return guidSet;
    }

    public static String hexToGuid(String hex) {
        return "{" + hex.substring(6, 8) + hex.substring(4, 6) + hex.substring(2, 4) + hex.substring(0, 2) + "-"
                + hex.substring(10, 12) + hex.substring(8, 10) + "-"
                + hex.substring(14, 16) + hex.substring(12, 14) + "-"
                + hex.substring(16, 18) + hex.substring(18, 20) + "-"
                + hex.substring(20, 22) + hex.substring(22, 24) + hex.substring(24, 26)
                + hex.substring(26, 28) + hex.substring(28, 30) + hex.substring(30, 32) + "}";
    }

    public static String hexToGuidNoBraces(String hex) {
        return hex.substring(6, 8) + hex.substring(4, 6) + hex.substring(2, 4) + hex.substring(0, 2) + "-"
                + hex.substring(10, 12) + hex.substring(8, 10) + "-"
                + hex.substring(14, 16) + hex.substring(12, 14) + "-"
                + hex.substring(16, 18) + hex.substring(18, 20) + "-"
                + hex.substring(20, 22) + hex.substring(22, 24) + hex.substring(24, 26)
                + hex.substring(26, 28) + hex.substring(28, 30) + hex.substring(30, 32);
    }

    public static String getJsonProperty(String json, String property) {
        try {
            JsonNode node = objectMapper.readTree(json);
            JsonNode value = node.get(property);
            return (value != null) ? value.asText() : null;
        } catch (Exception e) {
            logger.log(Level.WARNING, "Failed to parse JSON property '" + property + "'", e);
            return null;
        }
    }
}
