package com.codeinsight.integration;

import com.codeinsight.util.AppConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class CompleteAnalysisWorkflowIntegrationTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    void importsAnalyzesAndRetrievesFindingsAndReports() throws Exception {
        String baseUrl = AppConfig.get("WILDFLY_URL");
        String email = AppConfig.get("WILDFLY_TEST_EMAIL");
        String password = AppConfig.get("WILDFLY_TEST_PASSWORD");
        assumeTrue(baseUrl != null && !baseUrl.isBlank()
                        && email != null && !email.isBlank()
                        && password != null && !password.isBlank()
                        && AppConfig.geminiApiKey() != null && !AppConfig.geminiApiKey().isBlank(),
                "Configure WILDFLY_URL, WILDFLY_TEST_EMAIL, WILDFLY_TEST_PASSWORD and GEMINI_API_KEY");

        String serverUrl = baseUrl.replaceAll("/+$", "");
        HttpClient client = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .build();
        try {
            HttpResponse<String> login = client.send(jsonRequest(serverUrl + "/api/auth/login",
                            Map.of("email", email, "motDePasse", password)),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, login.statusCode(), "Test account login failed");

            String boundary = "CodeInsight-" + UUID.randomUUID();
            HttpRequest uploadRequest = HttpRequest.newBuilder(URI.create(serverUrl + "/api/projets"))
                    .timeout(Duration.ofMinutes(2))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(multipartProject(boundary)))
                    .build();
            HttpResponse<String> upload = client.send(uploadRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(201, upload.statusCode(), "Project ZIP import failed");
            long projectId = MAPPER.readTree(upload.body()).path("id").asLong();
            assertTrue(projectId > 0, "Import response did not contain a project ID");

            HttpRequest analyzeRequest = HttpRequest.newBuilder(
                            URI.create(serverUrl + "/api/projets/" + projectId + "/analyses"))
                    .timeout(Duration.ofMinutes(2))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> analysisResponse = client.send(analyzeRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(202, analysisResponse.statusCode(), "Analysis was not accepted asynchronously");
            JsonNode accepted = MAPPER.readTree(analysisResponse.body());
            long analysisId = accepted.path("id").asLong();
            assertTrue(analysisId > 0, "Accepted response did not contain an analysis ID");
            assertTrue(analysisResponse.headers().firstValue("location").orElse("")
                    .endsWith("/api/analyses/" + analysisId), "Accepted response did not provide the polling URL");

            JsonNode analysis = awaitAnalysis(client, serverUrl, analysisId);
            assertEquals("TERMINEE", analysis.path("statut").asText(), "Analysis did not complete successfully");
            assertTrue(analysis.path("scoreGlobal").asDouble() < 100,
                    "The deliberate PMD finding should reduce the score");
            assertTrue(analysis.path("problemes").isArray() && analysis.path("problemes").size() > 0,
                    "Analysis should return detected findings");
            assertTrue(containsPmdFinding(analysis.path("problemes")),
                    "Analysis did not return the deliberate PMD finding");

            HttpResponse<String> details = client.send(
                    HttpRequest.newBuilder(URI.create(serverUrl + "/api/analyses/" + analysisId)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, details.statusCode(), "Saved analysis could not be retrieved");
            assertEquals("TERMINEE", MAPPER.readTree(details.body()).path("statut").asText());

            HttpResponse<byte[]> pdf = client.send(
                    HttpRequest.newBuilder(URI.create(serverUrl + "/api/analyses/" + analysisId + "/rapport.pdf"))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, pdf.statusCode(), "PDF report endpoint failed");
            assertTrue(new String(pdf.body(), 0, Math.min(pdf.body().length, 4), StandardCharsets.US_ASCII)
                    .startsWith("%PDF"), "PDF endpoint did not return a PDF document");

            HttpResponse<byte[]> qr = client.send(
                    HttpRequest.newBuilder(URI.create(serverUrl + "/api/analyses/" + analysisId + "/qr.png"))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, qr.statusCode(), "QR code endpoint failed");
            assertTrue(qr.body().length > 8 && (qr.body()[0] & 0xff) == 0x89
                    && qr.body()[1] == 'P' && qr.body()[2] == 'N' && qr.body()[3] == 'G',
                    "QR endpoint did not return a PNG image");
        } finally {
            client.send(HttpRequest.newBuilder(URI.create(serverUrl + "/api/auth/logout")).POST(
                    HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.discarding());
        }
    }

    private static JsonNode awaitAnalysis(HttpClient client, String serverUrl, long analysisId) throws Exception {
        long deadline = System.nanoTime() + Duration.ofMinutes(15).toNanos();
        while (System.nanoTime() < deadline) {
            HttpResponse<String> response = client.send(
                    HttpRequest.newBuilder(URI.create(serverUrl + "/api/analyses/" + analysisId))
                            .timeout(Duration.ofSeconds(30))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode(), "Could not poll analysis status");
            JsonNode analysis = MAPPER.readTree(response.body());
            String status = analysis.path("statut").asText();
            if ("TERMINEE".equals(status) || "ECHEC".equals(status)) return analysis;
            Thread.sleep(2_000);
        }
        throw new AssertionError("Analysis did not finish within 15 minutes");
    }

    private static boolean containsPmdFinding(JsonNode findings) {
        for (JsonNode finding : findings) {
            if ("PMD".equals(finding.path("categorie").asText())
                    && finding.path("fichier").asText().contains("KnownViolation.java")) {
                return true;
            }
        }
        return false;
    }

    private static HttpRequest jsonRequest(String url, Map<String, String> body) throws Exception {
        return HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)))
                .build();
    }

    private static byte[] multipartProject(String boundary) throws Exception {
        byte[] zip = projectZip();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"nom\"\r\n\r\n"
                + "Integration " + UUID.randomUUID() + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"archive\"; filename=\"known-violation.zip\"\r\n"
                + "Content-Type: application/zip\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(zip);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return body.toByteArray();
    }

    private static byte[] projectZip() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            addZipEntry(zip, "GestionEtudiants/pom.xml", """
                    <project xmlns="http://maven.apache.org/POM/4.0.0"
                             xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                             xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
                      <modelVersion>4.0.0</modelVersion>
                      <groupId>com.codeinsight.test</groupId>
                      <artifactId>workflow-known-violation</artifactId>
                      <version>1.0</version>
                      <properties>
                        <maven.compiler.release>17</maven.compiler.release>
                      </properties>
                    </project>
                    """);
            addZipEntry(zip, "GestionEtudiants/src/main/java/fixture/KnownViolation.java", """
                    package fixture;
                    public class KnownViolation {
                        public static void main(String[] args) {
                            System.out.println("known PMD violation");
                        }
                    }
                    """);
        }
        return bytes.toByteArray();
    }

    private static void addZipEntry(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
