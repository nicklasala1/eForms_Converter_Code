package SourceDocumentCollection;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import src.main.java.com.Eform_To_PDF_Converter.variables;

public class SourceDocuments {
    /*
    *This is were step 1 will go
    * The connection to the base filenet api might be seperated out if need depending on how much we get from track extract
     */
    /*
    1. we need to parse the extract and get every document with the form mimetype
    2. we also need everything with the template mime type
    3. we need to link all the metadata to the form that will be created here
    4. we need to identify what links an attachment to a form here
     */
    //We probably need something like open csv to parse a file
    String extract;

    public SourceDocuments(String extract) {
        this.extract = extract;
    }


    public static ResultSet getSourceDocuments(String extract) throws SecurityException, IOException {
    	String basePath = variables.basePath;
    	String exportTargetPath = variables.exportTargetFolder;
    	String logFolder = variables.logFolder;
    	String logFile = variables.sqlLogFile;
    	
    	final Logger logger = Logger.getLogger(SourceDocuments.class.getName());
    	FileHandler fh;

    	Connection conn = null;
		Statement statement = null;
		ResultSet rs = null;
		
		String path = extract;
		String sourceRecordColumn = variables.sourceRecordColumn;
		try {
			Path logPath = Paths.get(basePath,exportTargetPath,logFolder,logFile);
			fh = new FileHandler(logPath.toString(),true);
        	logger.addHandler(fh);
        	SimpleFormatter formatter = new SimpleFormatter();
        	fh.setFormatter(formatter);

			Class.forName(variables.jdbcDriverClass);
			
			conn =DriverManager.getConnection("jdbc:sqlite:" + path);
			statement = conn.createStatement();
			//Main sql statement
			String query = "Select " + sourceRecordColumn + " From SourceRecord Where (SourceRecordState = 'Ready' Or SourceRecordState = 'Hold') AND json_extract("+ sourceRecordColumn +", '$.MimeType') = 'application/x-filenet-formdata' Order BY SourceRecordClass," + sourceRecordColumn+" ASC";
			//Working eForms query - "Select " + sourceRecordColumn + " From SourceRecord Where json_extract("+ sourceRecordColumn +", '$.MimeType') = 'application/x-filenet-formdata' Order BY SourceRecordClass," + sourceRecordColumn+" ASC";
			//Original query - "Select " + sourceRecordColumn + " From SourceRecord Where json_extract("+ sourceRecordColumn +", '$.MimeType') = 'application/x-filenet-formdata' Order BY " + sourceRecordColumn+" ASC";

			
			//String query = "With sample AS (Select sourceRecordMetadata, SourceREcordState, SourceRecordClass,json_extract(sourceRecordMetadata, '$.ITXFormTemplate') as 'FormTemplate', SourceRecordVersionSeriesId, SourceRecordLevel, ROW_NUMBER() OVER (PARTITION BY json_extract(sourceRecordMetadata, '$.ITXFormTemplate') ORDER BY sourceRecordLevel) as rn From SourceRecord WHERE SourceRecordClass IN ('FIROverrride', 'HRIBEWSpec', 'InHouseFab', 'KitBoxRequest', 'PreTradingClearance', 'SafetyStatusReport', 'ToolChit', 'TransferofWorkPackageClosure') ORDER BY FormTemplate, SourceRecordLevel, rn) SELECT sourceRecordMetadata, sourceRecordState, SourceRecordClass, SourceRecordLevel FROM sample Where json_extract(sourceRecordMetadata, '$.MimeType') = 'application/x-filenet-formdata' AND rn <= 20 Order BY FormTemplate, rn ASC";
			
			//String query = "With sample AS (Select sourceRecordMetadata, SourceRecordClass, ROW_NUMBER() OVER (PARTITION BY json_extract(sourceRecordMetadata, '$.ITXFormTemplate') ORDER BY sourceRecordMetadata) as rn From SourceRecord ) SELECT sourceRecordMetadata FROM sample Where json_extract(sourceRecordMetadata, '$.MimeType') = 'application/x-filenet-formdata'  AND rn <= 20 Order BY " + sourceRecordColumn+" ASC";
			
			//String query = "Select sourceRecordMetadata, SourceRecordClass From SourceRecord Where json_extract(sourceRecordMetadata, '$.MimeType') = 'application/x-filenet-formdata' AND SourceRecordClass = 'SOOT' Order BY " + sourceRecordColumn+" ASC";
			
			rs = statement.executeQuery(query);
		}
		catch(SQLException e) {
			logger.log(Level.SEVERE, e.toString(),e);
		}
		catch(ClassNotFoundException e) {
			logger.log(Level.SEVERE, e.toString(),e);
		}
		catch(IOException e) {
			logger.log(Level.WARNING, e.toString(),e);
		}
		catch(SecurityException e) {
			logger.log(Level.WARNING, e.toString(),e);
		}
		return rs;
    }
    
    public static ArrayList<String[]> getFormGuids(ResultSet rs) throws SQLException {
    	/*
    	 * The String []s contained in the arraylist will be length of 3 containing the objectstore guid, template guid and form data guid in that order
    	 * 
    	 * 
    	 */
    	ArrayList<String[]> guidSet = new ArrayList();
    	String sourceRecordColumn = variables.sourceRecordColumn;
    	/*
    	 *TODO
    	 * add version series id  first half of document id
    	 */
    	try {
    		while(rs.next()) {
				String value = rs.getString(sourceRecordColumn);
				String formId = getJsonObject(value,"Id");
				String templateId = getJsonObject(value,"ITXFormTemplate");
				String objectStoreName = getJsonObject(value,"ObjectStore");
				String[] form = new String[5];
				form[0] = objectStoreMap(objectStoreName);
				form[1] = guidConverter(templateId.substring(templateId.lastIndexOf("x")+1));
				form[2] = guidConverter(formId.substring(formId.lastIndexOf(".")+1));
				form[3] = guidConverterNoBraces(formId.substring(0,formId.lastIndexOf(".")))+"."+guidConverterNoBraces(formId.substring(formId.lastIndexOf(".")+1));
				form[4] = objectStoreName;
				guidSet.add(form);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return guidSet;
    	
    }
    
    public static String guidConverter(String hex) {
    	return "{" + hex.substring(6, 8) + hex.substring(4, 6) + hex.substring(2, 4) + hex.substring(0, 2) + "-"
                + hex.substring(10, 12) + hex.substring(8, 10) + "-" + hex.substring(14, 16) + hex.substring(12, 14)
                + "-" + hex.substring(16, 18) + hex.substring(18, 20) + "-" + hex.substring(20, 22)
                + hex.substring(22, 24) + hex.substring(24, 26) + hex.substring(26, 28) + hex.substring(28, 30)
                + hex.substring(30, 32) + "}";
    }
    public static String guidConverterNoBraces(String hex) {
    	return hex.substring(6, 8) + hex.substring(4, 6) + hex.substring(2, 4) + hex.substring(0, 2) + "-"
                + hex.substring(10, 12) + hex.substring(8, 10) + "-" + hex.substring(14, 16) + hex.substring(12, 14)
                + "-" + hex.substring(16, 18) + hex.substring(18, 20) + "-" + hex.substring(20, 22)
                + hex.substring(22, 24) + hex.substring(24, 26) + hex.substring(26, 28) + hex.substring(28, 30)
                + hex.substring(30, 32);
    }
    
    public static String getJsonObject(String json, String property) {
		try {
			ObjectMapper map = new ObjectMapper();
			JsonNode node = map.readTree(json);
			JsonNode id = node.get(property);
			if(id != null) {
				return id.asText();
			}
			else {
				return null;
			}
		}
		catch(Exception e) {
			e.printStackTrace();
			return null;
		}
	}
    public static String objectStoreMap(String osName) {
    	return variables.objectStoreGuids.getOrDefault(osName, "");
    }

}
