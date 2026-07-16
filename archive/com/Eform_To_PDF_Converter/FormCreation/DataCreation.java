package com.Eform_To_PDF_Converter.FormCreation;

import com.filenet.api.collection.ObjectStoreSet;
import com.filenet.api.core.Document;
import com.filenet.api.core.Factory;
import com.filenet.api.core.ObjectStore;
import com.filenet.eforms.api.Data;
import com.filenet.eforms.api.HttpCommand;

import src.main.java.com.Eform_To_PDF_Converter.variables;

import java.net.URLEncoder;

public class DataCreation {
    /*
    *@params objectstore, document id
     */
    public void DataCreation(){
        /*
        We might be able to use this as a way of the getting the file
        investing if there a way to get the contents of the eform as a content element using the normal filenet api
         */
        HttpCommand newDataCmd = new HttpCommand(variables.xmlDataCommand);
        /*
        * They have a workplace url but the data seems to be in the form of ifx file so we will have to see if this works all if this is the right format
        * we might need to modify the eforms integration file to contain sources for all of the object stores
        * Configuration.initialize(application.getRealPath("/WEB-INF"));
         */
        newDataCmd.setUrl(variables.workplaceUrl);

                String documentId ="";
        /*
         *This is a concept code for getting the content elements
         */
        //ObjectStoreSet osSet = domain.get_ObjectStores();
        ObjectStore store;

        //Document form = Factory.Document.fetchInstance(store,documentId,null);
        //form.get_ContentElements();
        //Data data = new Data("file:///C:/test/SampleData.ifx");

        /*
        If not it would be forming a request here
         */

        //String dataUri = "p8:" + URLEncoder.encode(ObjectStoreID) + "." + URLEncoder.encode(dataObjectID);
        //Data data = new Data(dataUri);



    }
}
