package com.codeinsight.service;

import org.junit.jupiter.api.Test;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.enums.Gravite;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiServiceTest {

    @Test
    void explainsWhenNoStaticIssuesWereDetectedWithoutCallingGemini() throws Exception {
        String synthesis = new GeminiService().expliquer(List.of());

        assertTrue(synthesis.contains("n'ont detecte aucun probleme statique"));
        assertTrue(synthesis.contains("100/100"));
    }

    @Test
    void keepsStaticAnalysisResultsAvailableWhenGeminiIsNotConfigured() throws Exception {
        ProblemeDetecte problem = new ProblemeDetecte();
        problem.setGravite(Gravite.HAUTE);
        problem.setFichier("Example.java");
        problem.setLigne(12);
        problem.setMessage("Test finding");

        String synthesis = new GeminiService(null).expliquer(List.of(problem));

        assertTrue(synthesis.contains("GEMINI_API_KEY"));
        assertTrue(synthesis.contains("constats statiques"));
        assertTrue(synthesis.contains("score restent disponibles"));
    }

    @Test
    void promptRequiresEvidenceBasedExplanationsWithoutGenericOpenings() {
        ProblemeDetecte problem = new ProblemeDetecte();
        problem.setCategorie("SpotBugs/DMI_RANDOM_USED_ONLY_ONCE");
        problem.setGravite(Gravite.HAUTE);
        problem.setFichier("Test.java");
        problem.setLigne(18);
        problem.setMessage("Random object created and used only once");

        String prompt = new GeminiService().construirePrompt(List.of(problem));

        assertTrue(prompt.contains("N'ajoute ni salutation"));
        assertTrue(prompt.contains("niveau de certitude"));
        assertTrue(prompt.contains("sans preuve explicite"));
        assertFalse(prompt.startsWith("Bonjour"));
    }
}
