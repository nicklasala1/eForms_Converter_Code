package src.main.java.com.Eform_To_PDF_Converter;
import com.filenet.api.collection.ObjectStoreSet;
import com.filenet.api.core.*;
import com.filenet.api.util.UserContext;
import com.filenet.eforms.api.*;
import com.filenet.wcm.api.ObjectFactory;
import com.filenet.wcm.api.Session;
import com.filenet.wcm.toolkit.server.base.ConfigurableController;
import com.filenet.wcm.toolkit.server.base.WcmDpModuleInterface;
import com.filenet.wcm.toolkit.server.util.ConfigurationUtil;
import com.filenet.wcm.toolkit.server.util.WcmDataStore;

import javax.security.auth.Subject;
import javax.servlet.ServletContext;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.TimeZone;
import java.util.*;
import sun.misc.BASE64Decoder;

public class API_test {
    public static void main(String[] args) throws IOException {

        // Set connection parameters; substitute for the placeholders.
    	/*
    	 * TODO switch to decrytped
    	 */
        String uri = variables.fileNetCeUri;
        //https://lxpfnt002.web.spiritaero.com:8443/wsi/FNCEWS40MTOM/
        //9u/duyRBxZNUB24e/wbvvF9X/QYT9VL5TpUlwFewRIIYudOcqciMPNpNEmzaLIKfCQBZwzvzk+jpgOS2QFl6IL8YarZIKfRvVLjzKzP/Bt4=
      //X4IIXC+KQ6Unz+0VEVMIbebnzBxwjth1qM2HNjp79Dcd8yk7ouft5oPj1xFU2lglZxc4+cjPl3NS1BS56k/KSkdmcXYiQEx/1kEoYEo5Ps8lSMLn4VRM7PCfi9c0e6BlkyVcAgN+H+e13389uGyqp4H6S/1cGJJVX0CLT4Omdul8YCYQ2G/B/ZyC24NTx6FBvikjgt3cX1JNkXglMhLVJhVrUQi01N90ojF7ehSs/aHA9QgkDj3S4qEQ0NKKvul/i6orvb4DV0stuD8NcAF5Nw==
        //need to figure out cert
        String username = variables.username;
        //KWYJ8ppqB/UBFwXMmL0zdXMN158pXcnWTKCrWj/OmC0=
        String password = variables.password;
        //bwJLRjkLx3+sC3OY5JGrWrh4+/K7/w56w6pvNN2xMq8=
        
        // Make connection.
        
        Connection conn = Factory.Connection.getConnection(uri);
        Subject subject = UserContext.createSubject(conn, username, password, null);
        UserContext.get().pushSubject(subject);
        
        /*
        *TODO
        * This will need to be path to eforms-integration.xml
        * Also need web.xml path maybe
        * path to both might be something like this
        * P:\IBM\WebSphere\AppServer\profiles\<profile>\config\cells\<cell>\applications\Workplace.ear\deployments\Workplace\app_engine.war\WEB-INF
        */
        //ConfigurationUtil.getConfigurationDirPath();
        ServletContext ctx = null;
        //InputStream configStream = ctx.getResourceAsStream("/WEB-INF/config.properties");
        String url = variables.workplaceBrowseUrl;
        String path = null;
        try {
            path = new URL(url).getPath();
        } catch (MalformedURLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        String integration = variables.testConfigDir;
        Configuration.initialize(integration);
        //ConfigurableController controller = new ConfigurableController();
        //controller.setControllerConfigName("C:\\Users\\p9060662\\Desktop\\config\\p8controller.xml");
        //controller.getSessionId();
        

        try {
            // Get default domain.
            
            Domain domain = Factory.Domain.fetchInstance(conn, variables.domainName, null);
             
            System.out.println("Domain: " + domain.get_Name());

            // Get object stores for domain.
            ObjectStoreSet osSet = domain.get_ObjectStores();
            ObjectStore store;
            Iterator osIter = osSet.iterator();
            

            while (osIter.hasNext()) {
                store = (ObjectStore) osIter.next();
                System.out.println("Object store: " + store.get_Name());
                /*
                *TODO
                * we might need to revisit it
                * I think this is enough for the eforms context?
                */
                /*
                ConfigurableController controller = new ConfigurableController();
                WcmDpModuleInterface module = null;
                controller.addDataProvider(module);
                controller.configureDataProviders();
                WcmDataStore dataStore = controller.getDataStore();
                */
                Hashtable context = Context.initialize();
                Session session = ObjectFactory.getSession(variables.sessionName, null, variables.username, variables.getPassword());
                File file = new File(variables.testWcmConfigPath);
                FileInputStream wcmApi = new FileInputStream(file);
                session.setConfiguration(wcmApi);
                session.setRemoteServerUrl(variables.fileNetCeUri);
                session.setRemoteServerUploadUrl(variables.fileNetCeUri);
                session.setRemoteServerDownloadUrl(variables.fileNetCeUri);
                
                //ResourceBundle request = null;
                context.put("locale", Locale.getDefault());
                context.put("timeZone", TimeZone.getDefault());
                context.put("username" , variables.username);
                context.put("session", session);
                context.put("password", variables.password);
                
                String templateObjectStoreID = variables.testTemplateStoreGuid;
                String templateObjectID = variables.testTemplateObjectGuid;
                
                String templateUri = variables.p8UriPrefix + URLEncoder.encode(templateObjectStoreID) + "." + URLEncoder.encode(templateObjectID);
                //Template template = new Template(templateUri);
                Platform current = Platform.get(variables.platformId);
                Platform.setCurrent(current);
                Template template = new Template(variables.testTemplatePath);

                Form eForm = new Form(template);
                
                String dataObjectStoreID = variables.testDataStoreGuid;
                String dataObjectID = variables.testDataObjectGuid;
                String dataUri = variables.p8UriPrefix + URLEncoder.encode(dataObjectStoreID) + "." + URLEncoder.encode(dataObjectID);
                //Data data = new Data(dataUri);
                Data data = new Data(dataUri);
                
                eForm.merge(data, false);
                
                PdfImageRenderer newPDF = new PdfImageRenderer(eForm);

                File myPDFFile = new File(variables.testOutputPath);
                FileOutputStream myOutputStream = new FileOutputStream(myPDFFile);
                newPDF.render(myOutputStream);
                myOutputStream.close();


            }
            System.out.println("Connection to Content Platform Engine successful");
        }
        /*
        catch(ImageFormatException e){
        	System.out.print(e.getMessage());
        }
        */
        finally {
            UserContext.get().popSubject();
            //context.release();
        }
    }
}
