package com.codeinsight.service;

import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Projet;
import com.codeinsight.model.enums.Gravite;
import com.codeinsight.model.enums.StatusAnalyse;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RapportServiceTest {
    private final RapportService service = new RapportService();

    @Test
    void generatesStyledMultiPageReportWithAnalysisDetails() throws Exception {
        Analyse analyse = new Analyse();
        Projet projet = new Projet();
        projet.setNom("Facturation");
        projet.setLangage("Java");
        analyse.setProjet(projet);
        analyse.setDateAnalyse(LocalDateTime.of(2026, 12, 25, 10, 0));
        analyse.setStatut(StatusAnalyse.TERMINEE);
        analyse.setScoreGlobal(82.5);
        analyse.setSyntheseIA("""
                SYNTHÈSE

                ## À retenir

                - **[MOYENNE]** Unused import `import ma.training.biblio.model.*;`
                - **Sens de la règle** : Supprimer les imports inutilisés.
                """);

        for (int i = 0; i < 55; i++) {
            ProblemeDetecte finding = new ProblemeDetecte();
            finding.setGravite(Gravite.HAUTE);
            finding.setCategorie("SÉCURITÉ");
            finding.setFichier("src/main/java/InvoiceService.java");
            finding.setLigne(i + 1);
            finding.setMessage("Méthode exposée sans contrôle d'accès adapté.");
            finding.setExplicationIA("Vérifiez que l'utilisateur est autorisé avant de modifier une facture.");
            analyse.getProblemes().add(finding);
        }

        byte[] pdf = generate(analyse);
        PdfReader reader = new PdfReader(pdf);
        try {
            assertTrue(reader.getNumberOfPages() > 1, "Long reports should paginate");
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            String firstPage = extractor.getTextFromPage(1);
            String lastPage = extractor.getTextFromPage(reader.getNumberOfPages());
            String reportText = extractAllPages(reader, extractor);

            assertTrue(reportText.contains("RAPPORT D'ANALYSE"));
            assertTrue(reportText.contains("Facturation"));
            assertTrue(reportText.contains("SCORE GLOBAL"));
            assertTrue(reportText.contains("PROBLÈMES DÉTECTÉS"));
            assertTrue(reportText.contains("Synthèse IA"));
            assertTrue(reportText.contains("À retenir"));
            assertTrue(reportText.contains("[MOYENNE]"));
            assertTrue(reportText.contains("import ma.training.biblio.model.*;"));
            assertTrue(reportText.contains("src/main/java/InvoiceService.java:1"));
            assertTrue(reportText.contains("Vérifiez que l'utilisateur est autorisé"));
            assertFalse(reportText.contains("##"));
            assertFalse(reportText.contains("**"));
            assertFalse(reportText.contains("`"));
            assertTrue(firstPage.contains("Page 1"));
            assertTrue(lastPage.contains("Page " + reader.getNumberOfPages()));
        } finally {
            reader.close();
        }
    }

    @Test
    void handlesMissingScoreAndEmptyFindings() throws Exception {
        Analyse analyse = new Analyse();
        analyse.setProjet(new Projet());
        analyse.setProblemes(new ArrayList<>());
        analyse.setScoreGlobal(null);
        analyse.setDateAnalyse(null);
        analyse.setStatut(null);
        analyse.setSyntheseIA(null);

        String reportText = extractAllPages(generate(analyse));

        assertTrue(reportText.contains("N/E"));
        assertTrue(reportText.contains("Aucun problème n'a été détecté"));
        assertTrue(reportText.contains("Aucune synthèse n'est disponible"));
        assertTrue(reportText.contains("Non renseigné"));
    }

    private byte[] generate(Analyse analyse) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        service.genererPdf(analyse, output);
        return output.toByteArray();
    }

    private String extractAllPages(byte[] pdf) throws IOException {
        PdfReader reader = new PdfReader(pdf);
        try {
            return extractAllPages(reader, new PdfTextExtractor(reader));
        } finally {
            reader.close();
        }
    }

    private String extractAllPages(PdfReader reader, PdfTextExtractor extractor) throws IOException {
        List<String> pages = new ArrayList<>();
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            pages.add(extractor.getTextFromPage(page));
        }
        return String.join("\n", pages);
    }
}
