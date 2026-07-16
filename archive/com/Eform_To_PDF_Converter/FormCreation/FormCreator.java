package com.Eform_To_PDF_Converter.FormCreation;

import java.net.URLEncoder;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.filenet.eforms.api.Data;
import com.filenet.eforms.api.Form;
import com.filenet.eforms.api.Template;

import Converter.Converter;
import src.main.java.com.Eform_To_PDF_Converter.variables;
import sun.awt.image.ImageFormatException;

public class FormCreator {
	String[] formInfo;
    FormCreator(String[] formInfo){
    	this.formInfo = formInfo;
    	
    }
    
    public static Form getForm(String[] formData) {
//    	final Logger loggerCreator = Logger.getLogger(FormCreator.class.getName());    	
//    	FileHandler fhCreator;
//    	
//    	String basePath = "E:\\";
//    	String exportTargetPath ="CONVERTED_eForm_PDF_TARGET";
//    	String logFolder = "Logs";
//    	String logFile ="FormCreatorLog.log";
    	
//    	try //NOTE: NICK V - wrapping FormCreator in a try/catch
//    	{
//    		Path logPath = Paths.get(basePath,exportTargetPath,logFolder,logFile);
//        	fhCreator = new FileHandler(logPath.toString(),true);
//        	loggerCreator.addHandler(fhCreator);
//    	}
//    	catch(Exception e){
//    		loggerCreator.log(Level.FINER,"In the FormCreator, fh issue: "+e.getMessage());
//    	}
    		
	    	String objectStoreID = formData[0];
	        String templateID = formData[1];
	        String formObjectID = formData[2];
	        
	        String templateUri = variables.p8UriPrefix + URLEncoder.encode(objectStoreID) + "." + URLEncoder.encode(templateID);
	        Template template = new Template(templateUri);
	        Form form = new Form(template);
	        String dataUri = variables.p8UriPrefix + URLEncoder.encode(objectStoreID) + "." + URLEncoder.encode(formObjectID);
	        //Data data = new Data(dataUri);
	        //boolean formDataSetProperly = false;
	        //try {//NICK V - adding another try/catch to not set the form data/catch the exception
	        	Data data = new Data(dataUri);
	        	form.merge(data, false);
//	        	formDataSetProperly = true;
//	        }
//	        catch(Exception e) {
//	        	loggerCreator.log(Level.FINE,"In the FormCreator, NOT merging form data: "+e.getMessage());
//	        	loggerCreator.log(Level.WARNING, "Form with No Data: {"+formObjectID+"}");
//	        	formDataSetProperly = false;
//	        }
	        return form;
	        
    	
    	
    	
    }
}
