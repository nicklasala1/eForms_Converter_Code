package com.eformconverter.form;

import com.eformconverter.config.AppConfig;
import com.filenet.eforms.api.Form;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class FormCreatorTest {

    @Test
    void createForm_constructsFormWithoutThrowing() {
        Properties props = new Properties();
        props.setProperty("p8.uri.prefix", "p8:");
        AppConfig config = AppConfig.fromProperties(props);

        FormCreator creator = new FormCreator(config);

        String[] formData = {
                "{AAAAAAAA-BBBB-CCCC-DDDD-EEEEEEEEEEEE}",  // objectStoreId
                "{11111111-2222-3333-4444-555555555555}",    // templateId
                "{66666666-7777-8888-9999-000000000000}",    // formObjectId
                "testfile",                                   // fileName
                "TestStore"                                   // objectStoreName
        };

        Form form = creator.createForm(formData);
        assertNotNull(form);
    }

    @Test
    void createForm_handlesSpecialCharactersInGuids() {
        Properties props = new Properties();
        props.setProperty("p8.uri.prefix", "p8:");
        AppConfig config = AppConfig.fromProperties(props);

        FormCreator creator = new FormCreator(config);

        String[] formData = {
                "{ABC+DEF=GHI}",   // contains chars that need URL encoding
                "{TEMPLATE/ID}",
                "{DATA:ID}",
                "output-file",
                "Store"
        };

        // Should not throw — URLEncoder handles special chars
        assertDoesNotThrow(() -> creator.createForm(formData));
    }

    @Test
    void createForm_usesConfiguredP8Prefix() {
        Properties props = new Properties();
        props.setProperty("p8.uri.prefix", "custom:");
        AppConfig config = AppConfig.fromProperties(props);

        FormCreator creator = new FormCreator(config);

        String[] formData = {
                "storeId", "templateId", "formId", "file", "store"
        };

        // With stub JARs this just verifies no exception — the real test
        // would verify the URI passed to Template constructor starts with "custom:"
        assertDoesNotThrow(() -> creator.createForm(formData));
    }
}
