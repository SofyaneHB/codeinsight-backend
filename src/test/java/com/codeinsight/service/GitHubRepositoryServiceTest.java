package com.codeinsight.service;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Projet;
import com.codeinsight.model.enums.StatusAnalyse;
import com.codeinsight.service.GitHubImportException.Code;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class GitHubRepositoryServiceTest {
    @TempDir
    Path tempDir;
    private Path espaces;
    private String source;
    private final GitHubRepositoryService service = new GitHubRepositoryService("file");

    @BeforeEach
    void creerDepotLocal() throws Exception {
        espaces = tempDir.resolve("espaces");
        System.setProperty("GITHUB_TEMP_DIR", espaces.toString());
        Path depot = Files.createDirectories(tempDir.resolve("origine"));
        Files.writeString(depot.resolve("pom.xml"), "<project/>");
        Files.createDirectories(depot.resolve("src"));
        Files.writeString(depot.resolve("src/Hello.java"), "class Hello {}");
        git(depot, "init", "-q");
        git(depot, "add", ".");
        git(depot, "-c", "user.name=t", "-c", "user.email=t@example.com", "-c", "commit.gpgsign=false",
                "commit", "-q", "-m", "init");
        git(depot, "branch", "-M", "main");
        source = "file://" + depot.toUri().getPath();
    }

    @AfterEach
    void restaurerConfiguration() {
        for (String nom : List.of("GITHUB_TEMP_DIR", "GITHUB_MAX_FILES", "GITHUB_CLONE_TIMEOUT_SECONDS")) {
            System.clearProperty(nom);
        }
    }

    @Test
    void normalizesValidUrls() throws Exception {
        assertEquals("https://github.com/o/r.git", GitHubRepositoryService.validerSource("https://GitHub.com/o/r/", null));
        assertEquals("https://github.com/o/r.git#release/1.0",
                GitHubRepositoryService.validerSource(" https://www.github.com/o/r.git ", "release/1.0"));
        assertEquals("o/site.github.io", GitHubRepositoryService.nomDepot("https://github.com/o/site.github.io.git#main"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "http://github.com/o/r", "ssh://git@github.com/o/r", "git@github.com:o/r.git",
            "file:///etc", "https://github.com.evil.com/o/r", "https://evil.com/github.com/o/r",
            "https://github.com@evil.com/o/r", "https://user:pass@github.com/o/r", "https://github.com:8443/o/r",
            "https://github.com/o", "https://github.com/o/..", "https://github.com/../o/r", "https://github.com/o/%2e%2e",
            "https://github.com/-o/r", "https://github.com/o/r/tree/main", "https://github.com/o/r?x=1",
            "https://github.com/o/r#x", "https://github.com/o/r --upload-pack=x"})
    void rejectsUnsafeUrls(String url) {
        assertCode(Code.URL_INVALIDE, () -> GitHubRepositoryService.validerSource(url, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"--upload-pack=x", "../main", "a..b", "a b", "a;b", "a:b"})
    void rejectsUnsafeReferences(String reference) {
        assertCode(Code.REFERENCE_INVALIDE,
                () -> GitHubRepositoryService.validerSource("https://github.com/o/r", reference));
    }

    @Test
    void listsFilesAndCleansUp() throws Exception {
        List<String> fichiers = service.listerFichiers(source + "#main");

        assertEquals(List.of("pom.xml", "src/Hello.java"), fichiers);
        assertTrue(new ProjetService().estProjetJavaValide(fichiers));
        assertFalse(new ProjetService().estProjetJavaValide(List.of("pom.xml", "README.md")));
        assertAucunEspace();
    }

    @Test
    void reportsUnknownBranchAndCleansUp() throws Exception {
        assertCode(Code.REFERENCE_INTROUVABLE, () -> service.cloner(source + "#absente"));
        assertAucunEspace();
    }

    @Test
    void enforcesFileLimitAndCleansUp() throws Exception {
        System.setProperty("GITHUB_MAX_FILES", "1");
        assertCode(Code.DEPOT_TROP_VOLUMINEUX, () -> service.cloner(source));
        assertAucunEspace();
    }

    @Test
    void stopsGitAfterTimeoutAndCleansUp() throws Exception {
        System.setProperty("GITHUB_CLONE_TIMEOUT_SECONDS", "1");
        try (ServerSocket muet = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            String url = "http://127.0.0.1:" + muet.getLocalPort() + "/o/r.git";
            assertCode(Code.DELAI_DEPASSE, () -> new GitHubRepositoryService("http").cloner(url));
        }
        assertAucunEspace();
    }

    @Test
    void analyzesCloneThroughExistingPipelineThenDeletesIt() throws Exception {
        Analyse analyse = executer("https://github.com/o/r.git", false);

        assertEquals(StatusAnalyse.TERMINEE, analyse.getStatut());
        assertAucunEspace();
    }

    @Test
    void deletesCloneWhenAnalysisFails() throws Exception {
        Analyse analyse = executer("https://github.com/o/r.git", true);

        assertEquals(StatusAnalyse.ECHEC, analyse.getStatut());
        assertAucunEspace();
    }

    @Test
    void keepsUploadedSourcesAfterAnalysis() throws Exception {
        Path importe = tempDir.resolve("origine");
        Analyse analyse = executer(importe.toString(), false);

        assertEquals(StatusAnalyse.TERMINEE, analyse.getStatut());
        assertTrue(Files.exists(importe.resolve("src/Hello.java")));
        assertFalse(Files.exists(espaces));
    }

    private Analyse executer(String stockage, boolean echec) throws Exception {
        Projet projet = new Projet();
        projet.setCheminStockage(stockage);
        Analyse analyse = new Analyse();
        analyse.setProjet(projet);
        AnalyseService analyseService = new AnalyseService();
        injecter(analyseService, "analyseDao", new AnalyseDao() {
            @Override
            public Optional<Analyse> findById(Long id) {
                return Optional.of(analyse);
            }

            @Override
            public Analyse save(Analyse a) {
                return a;
            }
        });
        injecter(analyseService, "staticAnalysis", new StaticAnalysisService() {
            @Override
            public List<ProblemeDetecte> analyser(Path racine) {
                assertTrue(Files.exists(racine.resolve("src/Hello.java")));
                if (echec) throw new IllegalStateException("echec PMD");
                return List.of();
            }
        });
        injecter(analyseService, "gitHubRepository", new GitHubRepositoryService("file") {
            @Override
            public DepotClone cloner(String ignoree) throws IOException, GitHubImportException {
                return super.cloner(source);
            }
        });
        injecter(analyseService, "gemini", new GeminiService());
        injecter(analyseService, "scoreService", new ScoreService());
        analyseService.executer(1L);
        return analyse;
    }

    private void assertAucunEspace() throws IOException {
        try (var contenu = Files.list(espaces)) {
            assertEquals(List.of(), contenu.toList());
        }
    }

    private static void assertCode(Code attendu, Executable action) {
        assertEquals(attendu, assertThrows(GitHubImportException.class, action).getCode());
    }

    private static void injecter(Object cible, String nom, Object valeur) throws Exception {
        var champ = cible.getClass().getDeclaredField(nom);
        champ.setAccessible(true);
        champ.set(cible, valeur);
    }

    private static void git(Path dossier, String... arguments) throws Exception {
        List<String> commande = new java.util.ArrayList<>(List.of("git"));
        commande.addAll(List.of(arguments));
        assertEquals(0, new ProcessBuilder(commande).directory(dossier.toFile()).inheritIO().start().waitFor());
    }
}
