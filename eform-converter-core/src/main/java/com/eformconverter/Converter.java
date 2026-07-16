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
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Main orchestrator for eForms-to-PDF conversion.
 *
 * High-level flow:
 * 1. Authenticate to FileNet CE and initialize the eForms integration platform.
 * 2. Query source documents from the database to obtain form GUIDs.
 * 3. For each form GUID, create a Form object via the eForms API, then render it to PDF.
 * 4. Track progress via a checkpoint file so runs can resume after interruption.
 * 5. Report results (success/failure per form) back to the caller or UI listener.
 */
public class Converter {

    private static final Logger logger = Logger.getLogger(Converter.class.getName());

    /**
     * CLI entry point. Expects a single argument: the path to application.properties.
     * Loads configuration, runs the full batch conversion, and prints a summary.
     */
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java -jar eform-converter-core.jar <config-file>");
            System.out.println("  <config-file>  Path to your application.properties file");
            System.exit(1);
        }

        try {
            AppConfig config = AppConfig.load(args[0]);
            RunReport report = new Converter().run(config);
            System.out.println("Conversion complete. Processed: " + report.getProcessed()
                    + ", Succeeded: " + report.getSucceeded()
                    + ", Failed: " + report.getFailed());
        } catch (IOException e) {
            System.err.println("Failed to load configuration: " + e.getMessage());
            System.exit(1);
        }
    }

    /** Runs the full batch conversion with no UI callbacks (headless/CLI mode). */
    public RunReport run(AppConfig config) {
        return run(config, new NoOpListener(), new NoOpControl());
    }

    /**
     * Runs the full batch conversion pipeline:
     *   1. Connects to FileNet CE and authenticates the user subject.
     *   2. Initializes the eForms integration platform and WCM session.
     *   3. Queries source documents from the configured database to build a list of form GUIDs.
     *   4. Iterates over each form (resuming from the last checkpoint if one exists):
     *      a. Creates a Form object from the GUID via FormCreator.
     *      b. Renders the form to PDF via PdfRenderer.
     *      c. Writes the checkpoint index so progress survives crashes.
     *   5. Reports per-form results to the listener and returns an aggregate RunReport.
     *
     * Supports pause/cancel via the ConversionControl interface (used by the desktop UI).
     */
    public RunReport run(AppConfig config, ConversionListener listener, ConversionControl control) {
        Path checkpointPath = config.getCheckpointPath();
        int startIndex = readCheckpoint(checkpointPath);
        List<FormResult> results = new ArrayList<>();
        long startTime = System.currentTimeMillis();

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

            FormCreator formCreator = new FormCreator(config);
            PdfRenderer pdfRenderer = new PdfRenderer(config);

            listener.onStart(formGuids.size(), startIndex);
            logger.info("Starting conversion. Total forms: " + formGuids.size()
                    + ", resuming from index: " + startIndex);

            for (int i = startIndex; i < formGuids.size(); i++) {
                if (control.isCancelled()) {
                    logger.info("Conversion cancelled at index " + i);
                    break;
                }

                try {
                    control.checkPause();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    logger.info("Conversion interrupted at index " + i);
                    break;
                }

                String[] formData = formGuids.get(i);
                String fileName = formData[3];
                long formStart = System.currentTimeMillis();

                try {
                    Form form = formCreator.createForm(formData);
                    pdfRenderer.render(form, fileName, formData[4]);
                    writeCheckpoint(checkpointPath, i);

                    long duration = System.currentTimeMillis() - formStart;
                    FormResult result = new FormResult(i, formData[2], formData[4],
                            FormResult.Status.SUCCESS, null, duration);
                    results.add(result);
                    listener.onFormSuccess(i, formData[2], formData[4], duration);
                } catch (Exception e) {
                    long duration = System.currentTimeMillis() - formStart;
                    FormResult result = new FormResult(i, formData[2], formData[4],
                            FormResult.Status.FAILED, e.getMessage(), duration);
                    results.add(result);
                    listener.onFormFailure(i, formData[2], formData[4], e.getMessage());
                    logger.log(Level.WARNING, "Failed form {" + formData[2] + "}: " + e.getMessage(), e);
                }
            }

            logger.info("Conversion complete. Processed " + results.size() + " forms.");
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Converter failed: " + e.toString(), e);
        } finally {
            Context.release();
            UserContext.get().popSubject();
        }

        long totalDuration = System.currentTimeMillis() - startTime;
        int succeeded = (int) results.stream().filter(FormResult::isSuccess).count();
        RunReport report = new RunReport(
                results.size() + startIndex, results.size(), succeeded,
                results.size() - succeeded, totalDuration, results);
        listener.onComplete(report);
        return report;
    }

    /**
     * Converts a single form to PDF (used by the UI's "test single form" feature).
     * Performs the same FileNet/eForms initialization as the batch run, but processes
     * only the provided formData entry and returns its result directly.
     *
     * @param formData array: [0]=docId, [1]=versionId, [2]=formGuid, [3]=fileName, [4]=objectStore
     */
    public FormResult runSingle(AppConfig config, String[] formData) {
        Connection conn = Factory.Connection.getConnection(config.getFileNetCeUri());
        Subject subject = UserContext.createSubject(conn, config.getUsername(), config.getPassword(), null);
        UserContext.get().pushSubject(subject);
        Configuration.initialize(config.getIntegrationPath().toString());

        try {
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

            FormCreator formCreator = new FormCreator(config);
            PdfRenderer pdfRenderer = new PdfRenderer(config);

            long formStart = System.currentTimeMillis();
            Form form = formCreator.createForm(formData);
            pdfRenderer.render(form, formData[3], formData[4]);
            long duration = System.currentTimeMillis() - formStart;

            return new FormResult(0, formData[2], formData[4], FormResult.Status.SUCCESS, null, duration);
        } catch (Exception e) {
            return new FormResult(0, formData[2], formData[4], FormResult.Status.FAILED, e.getMessage(), 0);
        } finally {
            Context.release();
            UserContext.get().popSubject();
        }
    }

    /** Reads the last successfully processed index from the checkpoint file (0 if none exists). */
    int readCheckpoint(Path checkpointPath) {
        try (BufferedReader reader = new BufferedReader(new FileReader(checkpointPath.toFile()))) {
            String line = reader.readLine();
            if (line != null && !line.isEmpty()) {
                return Integer.parseInt(line.trim());
            }
        } catch (IOException | NumberFormatException e) {
            // No checkpoint — start from beginning
        }
        return 0;
    }

    /** Persists the current form index to disk so the batch can resume after a crash or restart. */
    void writeCheckpoint(Path checkpointPath, int index) {
        try {
            Files.createDirectories(checkpointPath.getParent());
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(checkpointPath.toFile()))) {
                writer.write(String.valueOf(index));
            }
        } catch (IOException e) {
            logger.log(Level.WARNING, "Failed to write checkpoint", e);
        }
    }

    private static class NoOpListener implements ConversionListener {
        public void onStart(int totalForms, int startIndex) {}
        public void onFormSuccess(int index, String formId, String objectStore, long durationMs) {}
        public void onFormFailure(int index, String formId, String objectStore, String errorMessage) {}
        public void onComplete(RunReport report) {}
    }

    private static class NoOpControl implements ConversionControl {
        public boolean isCancelled() { return false; }
        public void checkPause() {}
    }
}
