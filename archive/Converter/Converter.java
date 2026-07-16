package Converter;

import SourceDocumentCollection.SourceDocuments;
import src.main.java.com.Eform_To_PDF_Converter.variables;

import com.Eform_To_PDF_Converter.FormCreation.FormCreator;
import com.filenet.api.core.Connection;
import com.filenet.api.core.Domain;
import com.filenet.api.core.Factory;
import com.filenet.api.util.UserContext;
import com.filenet.eforms.api.*;
import com.filenet.wcm.api.ObjectFactory;
import com.filenet.wcm.api.Session;
import com.filenet.wcm.toolkit.server.base.ConfigurableController;
import com.filenet.wcm.toolkit.server.util.WcmDataStore;

import Renderer.PdfRenderer;

import javax.security.auth.Subject;
import javax.servlet.http.HttpServletRequest;

import org.apache.commons.io.output.TeeOutputStream;

import java.util.logging.*;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.URLEncoder;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.nio.file.*;

import sun.awt.image.*;
public class Converter {
    /*
     *TODO
     * Step 1: We need to get the target documents
     * I think this will be using the regular filenet API to get a list of documents from the trax extract that have the Form data parent class
     * I think we need to get the Form template during this step too, the unique identifier + template is what will get passed to the form creation step
     * Alternatively the eform mimetype
     * Also the parent class might be included with the extract
     */
    /*
     *TODO
     * Step 5: once all form objects are created and populated with data we can begin renderering them.
     * Calling the pdf renderer. The pdf renderer class will also save the pdfs were ever needed
     */
    /*
     *TODO
     * Step ?: we might need to make sure there is additional handling done for metadata and attachments but this cannot be determined till will render and save a pdf first
     */
	private static final String Checkpoint = variables.getCheckpointPath();
    public static void main(String[] args) throws IOException,ImageFormatException{//NOTE: NICK V - 06/26 had to add a throws SQLException after commenting out the try/catch/finally

    	String basePath = variables.basePath;
    	String configPath = variables.configFolder;
    	String inputPath = variables.inputFolder;
    	String inputFile = variables.sqliteDbFile;
    	String exportTargetPath = variables.exportTargetFolder;
    	String logFolder = variables.logFolder;
    	String logFile = variables.converterLogFile;
    	String wcmFile = variables.wcmConfigFile;
    	
    	final Logger logger = Logger.getLogger(Converter.class.getName());
    	
    	FileHandler fh;
    	
       
    	/*
        String uri = "https://lxpfnt002.web.spiritaero.com:8443/wsi/FNCEWS40MTOM";
        String username = "";
        */
        /*
        * Need a way to keep this password hidden in some config file
        * ideally all these properties will be changed in a config file
        * along with the paths
         */
    	String uri = variables.fileNetCeUri;
        String username = variables.username;
        String password = variables.password;
        Connection conn = Factory.Connection.getConnection(uri);
        Subject subject = UserContext.createSubject(conn, username, password, null);
        UserContext.get().pushSubject(subject);
        
        //String integration = "C:\\Users\\p9060662\\Desktop\\config";
        
        Path integration = Paths.get(basePath, configPath);
        /*
         * Path for extract is built here
         */
        Path extractPath = Paths.get(basePath, inputPath,inputFile);
        
    	//String extract = "C:\\Users\\p9060662\\Desktop\\trax_db.sqlite";
        Configuration.initialize(integration.toString());
        int loop =0;
        try(BufferedReader reader = new BufferedReader(new FileReader(Checkpoint))){
        	String line = reader.readLine();
        	if(line != null && !line.isEmpty()) {
        		loop = Integer.parseInt(line);
        	}
        }catch(IOException | NumberFormatException e) {
        	loop = 0;
        }
        
        try{
        	Path logPath = Paths.get(basePath,exportTargetPath,logFolder,logFile);
        	fh = new FileHandler(logPath.toString(),true);
        	logger.addHandler(fh);
        	SimpleFormatter formatter = new SimpleFormatter();
        	fh.setFormatter(formatter);
            SourceDocuments sourceDocuments = new SourceDocuments(extractPath.toString());
            ResultSet documents = sourceDocuments.getSourceDocuments(extractPath.toString());
            ArrayList<String[]> formGuids = sourceDocuments.getFormGuids(documents);
            
        	Domain domain = Factory.Domain.fetchInstance(conn, variables.domainName, null);
        	Hashtable context = Context.initialize();
            Session session = ObjectFactory.getSession(variables.sessionName, null, variables.username, variables.getPassword());
            Path wcmPath = Paths.get(basePath, configPath,wcmFile);
            File file = new File(wcmPath.toString());
            FileInputStream wcmApi = new FileInputStream(file);
            session.setConfiguration(wcmApi);
            session.setRemoteServerUrl(variables.fileNetCeUri);
            session.setRemoteServerUploadUrl(variables.fileNetCeUri);
            session.setRemoteServerDownloadUrl(variables.fileNetCeUri);
            
            context.put("locale", Locale.getDefault());
            context.put("timeZone", TimeZone.getDefault());
            context.put("username" , variables.username);
            context.put("session", session);
            context.put("password", variables.password);
            
	        Platform current = Platform.get(variables.platformId);
            Platform.setCurrent(current);
            System.out.println("size: " +formGuids.size() );
            Path outputPath = Paths.get(basePath,exportTargetPath,logFolder,variables.outputFile);
	        PrintStream out = new PrintStream(
	        		new FileOutputStream(outputPath.toString(),true));
	        System.setErr(out);
	        System.setOut(out);
            
            for(int i = loop; i < formGuids.size();i++) {
            	//System.out.println(i);
            	String[] formData = formGuids.get(i);
            	final String fileName = formData[3];
            	try {
            	Form form = FormCreator.getForm(formData);
            	
            	
                
                PdfRenderer.render(form,fileName, formData[4]);
                try(BufferedWriter writer = new BufferedWriter(new FileWriter(Checkpoint))){
                	writer.write(String.valueOf(i));
                }catch(IOException e) {
                	logger.log(Level.ALL, e.getMessage());//Log level ALL
                }
            	
            	
            	}
            	catch(Exception e) {
            		logger.log(Level.ALL, e.getMessage());
            		logger.log(Level.WARNING, "Form with No Data: {"+formData[2]+"}");
            	}
            	
                
                
    	        //
    	        System.out.println("Object store: " +formData[0] + " template: "+ formData[1] + " form data: " + formData[2] );
    	        //TeeOutputStream teeErr = new TeeOutputStream(System.err, out);
    	        
    	        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
    				
    				@Override
    				public void uncaughtException(Thread t, Throwable e) {
    					logger.log(Level.WARNING,"uncaught exception form: "+ fileName + ": "+ t.getName(),e);
    					
    				}
    			});
            	
            	
            }
        }
        catch(Exception e){ 
        	logger.log(Level.WARNING, e.toString(),e);
        }
        
        finally {
        	Context.release();
        }

    }
    
}
