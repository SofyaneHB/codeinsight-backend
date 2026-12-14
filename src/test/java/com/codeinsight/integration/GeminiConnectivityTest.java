package com.codeinsight.integration;

import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.enums.Gravite;
import com.codeinsight.service.GeminiService;
import com.codeinsight.util.AppConfig;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class GeminiConnectivityTest {
    @Test
    void verifiesLiveGeminiResponse() throws Exception {
        assumeTrue(AppConfig.geminiApiKey() != null && !AppConfig.geminiApiKey().isBlank(),
                "GEMINI_API_KEY must be configured");

        ProblemeDetecte probleme = new ProblemeDetecte();
        probleme.setGravite(Gravite.MOYENNE);
        probleme.setFichier("Test.java");
        probleme.setLigne(1);
        probleme.setMessage("Class should be final");

        String response = new GeminiService().expliquer(List.of(probleme));
        assertFalse(response.isBlank());
    }
}
