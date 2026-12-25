package com.codeinsight.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.codeinsight.model.enums.Gravite;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaticAnalysisServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void rejectsDirectoriesWithoutAMavenProject() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new StaticAnalysisService().analyser(tempDir));

        assertTrue(error.getMessage().contains("pom.xml"));
    }

    @Test
    void explainsThatMissingUploadedSourcesMustBeReimported() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new StaticAnalysisService().analyser(tempDir.resolve("deleted-upload")));

        assertTrue(error.getMessage().contains("Reimportez le projet"));
    }

    @Test
    void findsMavenProjectNestedInsideZipWrapperDirectory() throws Exception {
        Path mavenRoot = tempDir.resolve("GestionEtudiants");
        Files.createDirectories(mavenRoot);
        Files.writeString(mavenRoot.resolve("pom.xml"), "<project/>");
        AtomicReference<Path> executedRoot = new AtomicReference<>();
        StaticAnalysisService service = new StaticAnalysisService((root, command) -> {
            executedRoot.set(root);
            throw new IllegalStateException("stop after root selection");
        });

        assertThrows(IllegalStateException.class, () -> service.analyser(tempDir));

        assertEquals(mavenRoot, executedRoot.get());
    }

    @Test
    void prefersRootPomOverModulePoms() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), "<project/>");
        Files.createDirectories(tempDir.resolve("module"));
        Files.writeString(tempDir.resolve("module/pom.xml"), "<project/>");
        AtomicReference<Path> executedRoot = new AtomicReference<>();
        StaticAnalysisService service = new StaticAnalysisService((root, command) -> {
            executedRoot.set(root);
            throw new IllegalStateException("stop after root selection");
        });

        assertThrows(IllegalStateException.class, () -> service.analyser(tempDir));

        assertEquals(tempDir, executedRoot.get());
    }

    @Test
    void reportsPmdExecutionFailureInsteadOfReturningNoFindings() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), "<project/>");
        StaticAnalysisService service = new StaticAnalysisService((root, command) -> 1);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.analyser(tempDir));

        assertTrue(error.getMessage().contains("PMD"));
        assertTrue(error.getMessage().contains("code de sortie 1"));
    }

    @Test
    void mapsPmdPrioritiesToCalibratedSeverityLevels() {
        assertEquals(Gravite.HAUTE, StaticAnalysisService.gravitePmd(1));
        assertEquals(Gravite.HAUTE, StaticAnalysisService.gravitePmd(2));
        assertEquals(Gravite.MOYENNE, StaticAnalysisService.gravitePmd(3));
        assertEquals(Gravite.MOYENNE, StaticAnalysisService.gravitePmd(4));
        assertEquals(Gravite.FAIBLE, StaticAnalysisService.gravitePmd(5));
    }

    @Test
    void mapsSpotBugsPrioritiesWithoutTreatingHighAsCritical() {
        assertEquals(Gravite.HAUTE, StaticAnalysisService.graviteSpotBugs(1));
        assertEquals(Gravite.MOYENNE, StaticAnalysisService.graviteSpotBugs(2));
        assertEquals(Gravite.FAIBLE, StaticAnalysisService.graviteSpotBugs(3));
        assertEquals(Gravite.FAIBLE, StaticAnalysisService.graviteSpotBugs(4));
    }
}
