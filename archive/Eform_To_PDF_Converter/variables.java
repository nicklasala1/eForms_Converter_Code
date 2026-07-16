package src.main.java.com.Eform_To_PDF_Converter;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Central configuration for the eForms-to-PDF Converter.
 * Fill in values below for your target environment.
 * See variables_spirit.java for a complete Spirit AeroSystems example.
 */
public class variables {

    // ========== FILE PATHS ==========

    // Root drive or directory where all project folders reside (e.g. "E:\\" or "C:\\Data\\")
    public static String basePath = "";

    // Folder name containing WCM API config and other configuration files
    public static String configFolder = "";

    // Folder name containing the TRAX SQLite database extract
    public static String inputFolder = "";

    // Folder name where converted PDF output and logs are written
    public static String exportTargetFolder = "";

    // Subfolder name within exportTargetFolder for log files
    public static String logFolder = "";

    // ========== FILE NAMES ==========

    // Filename of the TRAX SQLite database extract
    public static String sqliteDbFile = "";

    // Filename for the main converter log
    public static String converterLogFile = "";

    // Filename for the SQL/database operations log
    public static String sqlLogFile = "";

    // Filename for redirected standard output
    public static String outputFile = "";

    // Filename of the WCM API properties configuration file
    public static String wcmConfigFile = "";

    // Filename used to track conversion progress (stores last processed index)
    public static String checkpointFile = "";

    // File extension appended to rendered PDF output files
    public static String pdfExtension = ".pdf";

    // ========== CONNECTION / SERVER ==========

    // Full URL of the FileNet Content Engine Web Services endpoint (FNCEWS40MTOM)
    public static String fileNetCeUri = "";

    // Base URL for the IBM Workplace application (used by eForm data commands)
    public static String workplaceUrl = "";

    // URL for the Workplace browse interface
    public static String workplaceBrowseUrl = "";

    // ========== CREDENTIALS ==========

    // FileNet service account username
    public static String username = "";

    // FileNet service account password
    public static String password = "";

    // ========== FILENET CONFIGURATION ==========

    // FileNet P8 domain name to connect to
    public static String domainName = "";

    // Session identifier string passed to WCM ObjectFactory.getSession()
    public static String sessionName = "";

    // Platform identifier used with Platform.get() — typically "filenet"
    public static String platformId = "filenet";

    // URI scheme prefix for constructing P8 content URIs — typically "p8:"
    public static String p8UriPrefix = "p8:";

    // ========== DATABASE ==========

    // Column name in the SourceRecord table that holds JSON metadata
    public static String sourceRecordColumn = "sourceRecordMetadata";

    // Fully qualified JDBC driver class name for SQLite
    public static String jdbcDriverClass = "org.sqlite.JDBC";

    // ========== HTTP COMMANDS ==========

    // Command type string for eForm HTTP data requests
    public static String xmlDataCommand = "XMLData";

    // ========== TEST-SPECIFIC PATHS ==========

    // Local directory containing eforms-integration config files for testing
    public static String testConfigDir = "";

    // Full path to the WCM API properties file for testing
    public static String testWcmConfigPath = "";

    // File URI path to a sample .itx template for testing
    public static String testTemplatePath = "";

    // Local file path for test PDF output
    public static String testOutputPath = "";

    // ========== TEST-SPECIFIC GUIDS ==========

    // Object store GUID for the template used in testing
    public static String testTemplateStoreGuid = "";

    // Template object GUID used in testing
    public static String testTemplateObjectGuid = "";

    // Object store GUID for the form data used in testing
    public static String testDataStoreGuid = "";

    // Form data object GUID used in testing
    public static String testDataObjectGuid = "";

    // ========== OBJECT STORE GUID MAP ==========
    // Maps object store display names to their GUIDs.
    // Add one entry per object store in your environment.
    public static final Map<String, String> objectStoreGuids;
    static {
        Map<String, String> map = new HashMap<>();
        // map.put("StoreName", "{GUID-HERE}");
        objectStoreGuids = Collections.unmodifiableMap(map);
    }

    // ========== CONVENIENCE METHODS ==========

    // Returns the full path to the checkpoint file (basePath + exportTargetFolder + checkpointFile)
    public static String getCheckpointPath() {
        return basePath + exportTargetFolder + "\\" + checkpointFile;
    }

    // Returns the password value
    public static String getPassword() {
        return password;
    }
}
