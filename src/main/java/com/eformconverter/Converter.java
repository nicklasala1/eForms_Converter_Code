package com.eformconverter;

import com.eformconverter.config.AppConfig;
import com.eformconverter.form.FormCreator;
import com.eformconverter.render.PdfRenderer;
import com.eformconverter.source.SourceDocuments;

import com.filenet.api.core.Connection;
import com.filenet.api.core.Domain;
import com.filenet.api.core.Factory;
import com.filenet.api.util.UserContext;
import com.filenet.eforms.api.Configuration;
import com.filenet.eforms.api.Context;
import com.filenet.eforms.api.Form;
import com.filenet.eforms.api.Platform;
import com.filenet.wcm.api.ObjectFactory;
import com.filenet.wcm.api.Session;

import javax.security.auth.Subject;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.Locale;
import java.util.TimeZone;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class Converter {

    private static final Logger logger = Logger.getLogger(Converter.class.getName());

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java -jar eform-to-pdf-converter.jar <config-file>");
            System.out.println("  <config-file>  Path to your application.properties file");
            System.exit(1);
        }

        try {
            AppConfig config = AppConfig.load(args[0]);
            new Converter().run(config);
        } catch (IOException e) {
            System.err.println("Failed to load configuration: " + e.getMessage());
            System.exit(1);
        }
    }

    public void run(AppConfig config) {
        Path checkpointPath = config.getCheckpointPath();
        int startIndex = readCheckpoint(checkpointPath);

        Connection conn = Factory.Connection.getConnection(config.getFileNetCeUri());
        Subject subject = UserContext.createSubject(conn, config.getUsername(), config.getPassword(), null);
        UserContext.get().pushSubject(subject);

        Configuration.initialize(config.getIntegrationPath().toString());

        try {
            FileHandler fh = new FileHandler(config.getConverterLogPath().toString(), true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);

            SourceDocuments sourceDocuments = new SourceDocuments(config);
            ResultSet documents = sourceDocuments.getSourceDocuments();
            ArrayList<String[]> formGuids = sourceDocuments.getFormGuids(documents);

            Domain domain = Factory.Domain.fetchInstance(conn, config.getDomainName(), null);
            Hashtable context = Context.initialize();
            Session session = ObjectFactory.getSession(
                    config.getSessionName(), null, config.getUsername(), config.getPassword());

            File wcmFile = config.getWcmConfigPath().toFile();
            try (FileInputStream wcmApi = new FileInputStream(wcmFile)) {
                session.setConfiguration(wcmApi);
            }
            session.setRemoteServerUrl(config.getFileNetCeUri());
            session.setRemoteServerUploadUrl(config.getFileNetCeUri());
            session.setRemoteServerDownloadUrl(config.getFileNetCeUri());

            context.put("locale", Locale.getDefault());
            context.put("timeZone", TimeZone.getDefault());
            context.put("username", config.getUsername());
            context.put("session", session);
            context.put("password", config.getPassword());

            Platform current = Platform.get(config.getPlatformId());
            Platform.setCurrent(current);

            PrintStream out = new PrintStream(
                    new FileOutputStream(config.getOutputPath().toString(), true));
            System.setErr(out);
            System.setOut(out);

            FormCreator formCreator = new FormCreator(config);
            PdfRenderer pdfRenderer = new PdfRenderer(config);

            logger.info("Starting conversion. Total forms: " + formGuids.size()
                    + ", resuming from index: " + startIndex);

            for (int i = startIndex; i < formGuids.size(); i++) {
                String[] formData = formGuids.get(i);
                String fileName = formData[3];

                try {
                    Form form = formCreator.createForm(formData);
                    pdfRenderer.render(form, fileName, formData[4]);
                    writeCheckpoint(checkpointPath, i);
                } catch (Exception e) {
                    logger.log(Level.WARNING, "Failed to convert form {" + formData[2] + "}: " + e.getMessage(), e);
                }

                setupUncaughtExceptionHandler(fileName);
            }

            logger.info("Conversion complete. Processed " + (formGuids.size() - startIndex) + " forms.");

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Converter failed: " + e.toString(), e);
        } finally {
            Context.release();
            UserContext.get().popSubject();
        }
    }

    private int readCheckpoint(Path checkpointPath) {
        try (BufferedReader reader = new BufferedReader(new FileReader(checkpointPath.toFile()))) {
            String line = reader.readLine();
            if (line != null && !line.isEmpty()) {
                return Integer.parseInt(line.trim());
            }
        } catch (IOException | NumberFormatException e) {
            // No checkpoint or invalid — start from beginning
        }
        return 0;
    }

    private void writeCheckpoint(Path checkpointPath, int index) {
        try {
            Files.createDirectories(checkpointPath.getParent());
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(checkpointPath.toFile()))) {
                writer.write(String.valueOf(index));
            }
        } catch (IOException e) {
            logger.log(Level.WARNING, "Failed to write checkpoint", e);
        }
    }

    private void setupUncaughtExceptionHandler(String fileName) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) ->
                logger.log(Level.WARNING, "Uncaught exception processing form: " + fileName + " in thread " + t.getName(), e));
    }
}
