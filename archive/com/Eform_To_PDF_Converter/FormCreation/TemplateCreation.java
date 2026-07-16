package com.Eform_To_PDF_Converter.FormCreation;

import com.filenet.eforms.api.Template;

import src.main.java.com.Eform_To_PDF_Converter.variables;

import java.net.URLEncoder;

public class TemplateCreation {
    public void TemplateCreation(){
        String templateURI ="";

        /*
        this might be the best way to get the template since we can more easily get these 2 ids I think
         */
        //This would be the object store that has the template
        String templateObjectStoreID ="";

        //This would be the object id for the template
        String templateObjectID ="";
        /*
        we might need to get these as content elements
         */
        String templateUri = variables.p8UriPrefix + URLEncoder.encode(templateObjectStoreID) + "." + URLEncoder.encode(templateObjectID);
        Template template = new Template(templateUri);

    }
}
