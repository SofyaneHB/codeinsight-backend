package com.codeinsight.service;

import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Projet;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.model.enums.Gravite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalysisWorkflowTest {
    @TempDir
    Path tempDir;

    @Test
    void generatesScoreAndPdfFromDetectedIssues() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), "<project/>");
        Files.createDirectories(tempDir.resolve("src/main/java"));
        Files.writeString(tempDir.resolve("src/main/java/Hello.java"), "class Hello {}");

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setId(1L);
        Projet projet = new Projet();
        projet.setNom("Projet test");
        projet.setUtilisateur(utilisateur);
        projet.setCheminStockage(tempDir.toString());

        ProblemeDetecte probleme = new ProblemeDetecte();
        probleme.setCategorie("TEST");
        probleme.setGravite(Gravite.HAUTE);
        probleme.setFichier("src/main/java/Hello.java");
        probleme.setLigne(1);
        probleme.setMessage("Probleme de test");

        Analyse analyse = new Analyse();
        analyse.setProjet(projet);
        analyse.setSyntheseIA("Synthese de test");
        analyse.getProblemes().add(probleme);
        probleme.setAnalyse(analyse);
        analyse.setScoreGlobal(new ScoreService().calculer(analyse.getProblemes()));

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        new RapportService().genererPdf(analyse, pdf);

        assertTrue(analyse.getScoreGlobal() >= 0 && analyse.getScoreGlobal() <= 100);
        assertTrue(pdf.size() > 100);
        assertNotNull(analyse.getSyntheseIA());
    }
}
