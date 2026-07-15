package com.eformconverter.render;

import com.eformconverter.config.AppConfig;
import com.filenet.eforms.api.Form;
import com.filenet.eforms.api.Template;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class PdfRendererTest {

    @Test
    void render_createsOutputDirectory(@TempDir Path tempDir) throws IOException {
        Properties props = new Properties();
        props.setProperty("base.path", tempDir.toString());
        props.setProperty("export.target.folder", "output");
        props.setProperty("pdf.extension", ".pdf");
        AppConfig config = AppConfig.fromProperties(props);

        PdfRenderer renderer = new PdfRenderer(config);

        Template template = new Template("p8:store.template");
        Form form = new Form(template);

        renderer.render(form, "testfile", "TestStore");

        Path expectedDir = tempDir.resolve("output").resolve("TestStore");
        assertTrue(Files.exists(expectedDir), "Output directory should be created");
    }

    @Test
    void render_createsFileAtExpectedPath(@TempDir Path tempDir) throws IOException {
        Properties props = new Properties();
        props.setProperty("base.path", tempDir.toString());
        props.setProperty("export.target.folder", "export");
        props.setProperty("pdf.extension", ".pdf");
        AppConfig config = AppConfig.fromProperties(props);

        PdfRenderer renderer = new PdfRenderer(config);

        Template template = new Template("p8:store.template");
        Form form = new Form(template);

        renderer.render(form, "my-document", "ObjectStoreA");

        Path expectedFile = tempDir.resolve("export").resolve("ObjectStoreA").resolve("my-document.pdf");
        assertTrue(Files.exists(expectedFile), "PDF file should be created at expected path");
    }

    @Test
    void render_usesConfiguredExtension(@TempDir Path tempDir) throws IOException {
        Properties props = new Properties();
        props.setProperty("base.path", tempDir.toString());
        props.setProperty("export.target.folder", "out");
        props.setProperty("pdf.extension", ".custom-ext");
        AppConfig config = AppConfig.fromProperties(props);

        PdfRenderer renderer = new PdfRenderer(config);

        Template template = new Template("p8:x.y");
        Form form = new Form(template);

        renderer.render(form, "doc1", "Store1");

        Path expectedFile = tempDir.resolve("out").resolve("Store1").resolve("doc1.custom-ext");
        assertTrue(Files.exists(expectedFile), "Should use configured extension");
    }
}
