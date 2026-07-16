package SourceDocumentCollection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import com.almworks.sqlite4java.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import src.main.java.com.Eform_To_PDF_Converter.variables;

public class SQLiteTraxParser {
	public static void main(String[] args) throws SQLException {
		Connection conn = null;
		Statement statement = null;
		ResultSet rs = null;
		
		String path = variables.basePath + variables.inputFolder + "\\" + variables.sqliteDbFile;
		String sourceRecordColumn = variables.sourceRecordColumn;
		try {
			Class.forName(variables.jdbcDriverClass);
			
			conn =DriverManager.getConnection("jdbc:sqlite:" + path);
			statement = conn.createStatement();
			
			String query = "With sample AS (Select sourceRecordMetadata, SourceRecordClass, ROW_NUMBER() OVER (PARTITION BY SourceRecordClass ORDER BY SourceRecordId) as rn From SourceRecord ) SELECT sourceRecordMetadata, SourceRecordClass FROM sample Where json_extract(sourceRecordMetadata, '$.MimeType') = 'application/x-filenet-formdata'  AND rn <=20 Order BY " + sourceRecordColumn+" ASC";
			rs = statement.executeQuery(query);
			while (rs.next()) {
				String value = rs.getString(sourceRecordColumn);
				String id = getJsonObject(value);
				
				System.out.println(id);
			}
		}
		catch(SQLException e) {
			System.out.println(e.getMessage());
		}
		catch(ClassNotFoundException e) {
			System.out.println(e.getMessage());
		}
	}
	public static String getJsonObject(String json) {
		try {
			ObjectMapper map = new ObjectMapper();
			JsonNode node = map.readTree(json);
			JsonNode id = node.get("Id");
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
}
