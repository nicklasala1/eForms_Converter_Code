package com.eformconverter.form;

import com.eformconverter.config.AppConfig;
import com.filenet.eforms.api.Data;
import com.filenet.eforms.api.Form;
import com.filenet.eforms.api.Template;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class FormCreator {

    private final AppConfig config;

    public FormCreator(AppConfig config) {
        this.config = config;
    }

    public Form createForm(String[] formData) {
        String objectStoreId = formData[0];
        String templateId = formData[1];
        String formObjectId = formData[2];

        String templateUri = config.getP8UriPrefix()
                + URLEncoder.encode(objectStoreId, StandardCharsets.UTF_8)
                + "." + URLEncoder.encode(templateId, StandardCharsets.UTF_8);
        Template template = new Template(templateUri);
        Form form = new Form(template);

        String dataUri = config.getP8UriPrefix()
                + URLEncoder.encode(objectStoreId, StandardCharsets.UTF_8)
                + "." + URLEncoder.encode(formObjectId, StandardCharsets.UTF_8);
        Data data = new Data(dataUri);
        form.merge(data, false);

        return form;
    }
}
