package com.codeinsight.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AppConfig {
    private AppConfig() {}

    private static final Map<String, String> ENV_FILE = chargerEnvFile();

    public static String geminiApiKey() {
        return get("GEMINI_API_KEY");
    }

    public static String geminiModel() {
        String configured = get("GEMINI_MODEL");
        return configured == null || configured.isBlank()
                ? "gemini-2.5-flash"
                : configured;
    }

    public static String get(String name) {
        String systemValue = System.getenv(name);
        if (systemValue != null && !systemValue.isBlank()) return systemValue;
        String propertyValue = System.getProperty(name);
        if (propertyValue != null && !propertyValue.isBlank()) return propertyValue;
        return ENV_FILE.get(name);
    }

    public static String uploadDir() {
        String configured = System.getProperty("codeinsight.upload.dir");
        if (configured != null && !configured.isBlank()) return configured;

        String wildFlyDataDir = System.getProperty("jboss.server.data.dir");
        if (wildFlyDataDir != null && !wildFlyDataDir.isBlank()) {
            return Path.of(wildFlyDataDir, "codeinsight-uploads").toString();
        }
        return Path.of(System.getProperty("user.home", "."), ".codeinsight", "uploads").toString();
    }

    /** Jeton optionnel (PAT en lecture seule) pour cloner des depots GitHub prives. */
    public static String githubCloneToken() {
        return get("GITHUB_CLONE_TOKEN");
    }

    public static String githubTempDir() {
        String configured = get("GITHUB_TEMP_DIR");
        return configured == null || configured.isBlank()
                ? Path.of(System.getProperty("java.io.tmpdir"), "codeinsight-github").toString()
                : configured;
    }

    public static int githubCloneTimeoutSeconds() {
        return entierPositif("GITHUB_CLONE_TIMEOUT_SECONDS", 60);
    }

    public static long githubMaxSizeBytes() {
        return entierPositif("GITHUB_MAX_SIZE_MB", 200) * 1024L * 1024L;
    }

    public static int githubMaxFiles() {
        return entierPositif("GITHUB_MAX_FILES", 20000);
    }

    private static int entierPositif(String name, int defaut) {
        String configured = get(name);
        if (configured == null || configured.isBlank()) return defaut;
        try {
            int value = Integer.parseInt(configured.trim());
            if (value > 0) return value;
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalStateException(name + " doit etre un entier positif.");
    }

    private static Map<String, String> chargerEnvFile() {
        Map<String, String> values = new LinkedHashMap<>();
        String configuredPath = System.getProperty("codeinsight.env.file");
        Path envFile = configuredPath == null
                ? Path.of(System.getProperty("user.dir"), ".env")
                : Path.of(configuredPath);
        if (!Files.isRegularFile(envFile)) return values;
        try {
            for (String line : Files.readAllLines(envFile)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int separator = trimmed.indexOf('=');
                if (separator <= 0) continue;
                String name = trimmed.substring(0, separator).trim();
                String value = trimmed.substring(separator + 1).trim();
                if (value.length() >= 2
                        && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                values.put(name, value);
            }
        } catch (IOException ignored) {
        }
        return values;
    }
}
