package com.codeinsight.service;

import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.enums.Gravite;
import com.codeinsight.util.AppConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Sends an uploaded project to the private, isolated analysis worker. */
final class AnalysisWorkerClient {
    static final long MAX_ARCHIVE_BYTES = 50L * 1024 * 1024;
    private static final int MAX_RESPONSE_BYTES = 10 * 1024 * 1024;
    private static final ObjectMapper JSON = new ObjectMapper();

    @FunctionalInterface
    interface Worker {
        List<ProblemeDetecte> analyser(Path racineProjet) throws Exception;
    }

    private final URI endpoint;
    private final String token;
    private final HttpClient httpClient;
    private final Duration requestTimeout;

    AnalysisWorkerClient() {
        this(configuredEndpoint(), AppConfig.get("ANALYSIS_WORKER_TOKEN"),
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build(),
                Duration.ofSeconds(330));
    }

    AnalysisWorkerClient(URI endpoint, String token, HttpClient httpClient, Duration requestTimeout) {
        this.endpoint = endpoint;
        this.token = token;
        this.httpClient = httpClient;
        this.requestTimeout = requestTimeout;
    }

    List<ProblemeDetecte> analyser(Path racineProjet) throws Exception {
        if (endpoint == null || token == null || token.isBlank()) {
            throw new IllegalStateException("Le service d'analyse isole n'est pas configure.");
        }
        Path archive = Files.createTempFile("codeinsight-analysis-", ".zip");
        try {
            creerArchive(racineProjet, archive);
            long taille = Files.size(archive);
            if (taille > MAX_ARCHIVE_BYTES) {
                throw new IllegalArgumentException("L'archive du projet depasse la limite de 50 MiB.");
            }
            HttpRequest request = HttpRequest.newBuilder(endpoint.resolve("/analyze"))
                    .timeout(requestTimeout)
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/zip")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofFile(archive))
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                byte[] responseBytes = body.readNBytes(MAX_RESPONSE_BYTES + 1);
                if (responseBytes.length > MAX_RESPONSE_BYTES) {
                    throw new IllegalStateException("La reponse du service d'analyse est trop volumineuse.");
                }
                if (response.statusCode() != 200) {
                    throw new IllegalStateException("Le service d'analyse a echoue (HTTP "
                            + response.statusCode() + ").");
                }
                return lireResultats(responseBytes);
            }
        } finally {
            Files.deleteIfExists(archive);
        }
    }

    private static URI configuredEndpoint() {
        String configured = AppConfig.get("ANALYSIS_WORKER_URL");
        return configured == null || configured.isBlank() ? null : URI.create(configured);
    }

    private static void creerArchive(Path racine, Path fichier) throws IOException {
        Path base = racine.toAbsolutePath().normalize();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(fichier));
             var chemins = Files.walk(base)) {
            for (Path path : caminhos(chemins)) {
                if (path.equals(base) || !Files.isRegularFile(path) || ignorer(base.relativize(path))) continue;
                String entree = base.relativize(path).toString().replace(path.getFileSystem().getSeparator(), "/");
                zip.putNextEntry(new ZipEntry(entree));
                Files.copy(path, zip);
                zip.closeEntry();
                if (Files.size(fichier) > MAX_ARCHIVE_BYTES) {
                    throw new IllegalArgumentException("L'archive du projet depasse la limite de 50 MiB.");
                }
            }
        }
    }

    private static Iterable<Path> caminhos(java.util.stream.Stream<Path> paths) {
        return paths.sorted().toList();
    }

    private static boolean ignorer(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.equals("target") || name.equals(".git") || name.equals(".idea")) return true;
        }
        return false;
    }

    private static List<ProblemeDetecte> lireResultats(byte[] json) throws IOException {
        JsonNode root = JSON.readTree(json);
        JsonNode findings = root == null ? null : root.get("findings");
        if (findings == null || !findings.isArray()) {
            throw new IllegalStateException("La reponse du service d'analyse est invalide.");
        }
        List<ProblemeDetecte> resultats = new ArrayList<>();
        for (JsonNode finding : findings) {
            ProblemeDetecte problem = new ProblemeDetecte();
            problem.setCategorie(text(finding, "category"));
            problem.setFichier(text(finding, "file"));
            problem.setMessage(text(finding, "message"));
            String severity = text(finding, "severity");
            try {
                problem.setGravite(Gravite.valueOf(severity.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("La reponse du service contient une gravite invalide.", e);
            }
            JsonNode line = finding.get("line");
            if (line != null && !line.isNull()) {
                if (!line.canConvertToInt()) throw new IllegalStateException("La reponse du service est invalide.");
                problem.setLigne(line.intValue());
            }
            resultats.add(problem);
        }
        return resultats;
    }

    private static String text(JsonNode node, String name) {
        JsonNode value = node.get(name);
        if (value == null || !value.isTextual()) {
            throw new IllegalStateException("La reponse du service d'analyse est invalide.");
        }
        return value.textValue();
    }
}
