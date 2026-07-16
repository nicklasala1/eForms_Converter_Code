package Renderer;

import com.filenet.eforms.api.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import src.main.java.com.Eform_To_PDF_Converter.variables;

public class PdfRenderer {
    /*
    * step 5 is done here, if more steps are need the will probably happen after the pdf object is created but befor it is saved
     */
    public static void render(Form form,String fileName, String objectStore) throws IOException {
    	String basePath = variables.basePath;
    	String exportTargetPath = variables.exportTargetFolder;

    	PdfImageRenderer newPDF = new PdfImageRenderer(form);
    	Path targetPath = Paths.get(basePath,exportTargetPath,objectStore);

        File myPDFFile = new File(targetPath.toFile()+ "\\"+fileName+variables.pdfExtension);
        FileOutputStream myOutputStream = new FileOutputStream(myPDFFile);
        newPDF.render(myOutputStream);
        myOutputStream.close();

    }

}
