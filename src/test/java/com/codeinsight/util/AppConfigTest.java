package com.codeinsight.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AppConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void usesWildFlyPersistentDataDirectoryByDefault() {
        withProperty("codeinsight.upload.dir", null, () ->
                withProperty("jboss.server.data.dir", tempDir.toString(), () ->
                        assertEquals(tempDir.resolve("codeinsight-uploads").toString(), AppConfig.uploadDir())));
    }

    @Test
    void allowsExplicitUploadDirectoryOverride() {
        Path configuredDir = tempDir.resolve("custom-uploads");
        withProperty("codeinsight.upload.dir", configuredDir.toString(), () ->
                assertEquals(configuredDir.toString(), AppConfig.uploadDir()));
    }

    @Test
    void fallsBackToUserHomeOutsideWildFly() {
        withProperty("codeinsight.upload.dir", null, () ->
                withProperty("jboss.server.data.dir", null, () ->
                        withProperty("user.home", tempDir.toString(), () ->
                                assertEquals(tempDir.resolve(".codeinsight/uploads").toString(),
                                        AppConfig.uploadDir()))));
    }

    private void withProperty(String name, String value, Runnable action) {
        String previous = System.getProperty(name);
        try {
            if (value == null) System.clearProperty(name);
            else System.setProperty(name, value);
            action.run();
        } finally {
            if (previous == null) System.clearProperty(name);
            else System.setProperty(name, previous);
        }
    }
}
