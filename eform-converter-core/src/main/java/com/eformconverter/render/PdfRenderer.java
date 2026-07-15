package com.eformconverter.render;

import com.eformconverter.config.AppConfig;
import com.filenet.eforms.api.Form;
import com.filenet.eforms.api.PdfImageRenderer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class PdfRenderer {

    private final AppConfig config;

    public PdfRenderer(AppConfig config) {
        this.config = config;
    }

    public void render(Form form, String fileName, String objectStore) throws IOException {
        Path targetDir = Paths.get(config.getBasePath(), config.getExportTargetFolder(), objectStore);
        Files.createDirectories(targetDir);

        File outputFile = targetDir.resolve(fileName + config.getPdfExtension()).toFile();
        try (FileOutputStream out = new FileOutputStream(outputFile)) {
            PdfImageRenderer renderer = new PdfImageRenderer(form);
            renderer.render(out);
        }
    }
}
