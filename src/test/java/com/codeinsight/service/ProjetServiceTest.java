package com.codeinsight.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjetServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void acceptsMavenProjectWithJavaSource() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), "<project/>");
        Files.createDirectories(tempDir.resolve("src/main/java"));
        Files.writeString(tempDir.resolve("src/main/java/Hello.java"), "class Hello {}");

        assertTrue(new ProjetService().estProjetJavaValide(tempDir));
    }

    @Test
    void rejectsProjectWithoutJavaSource() throws Exception {
        Files.writeString(tempDir.resolve("pom.xml"), "<project/>");

        assertFalse(new ProjetService().estProjetJavaValide(tempDir));
    }
}
