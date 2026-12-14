package com.codeinsight.integration;

import com.codeinsight.util.AppConfig;
import org.junit.jupiter.api.Test;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class WildFlyConnectivityTest {
    @Test
    void verifiesRunningWildFlyEndpoint() throws Exception {
        String baseUrl = AppConfig.get("WILDFLY_URL");
        assumeTrue(baseUrl != null && !baseUrl.isBlank(),
                "WILDFLY_URL must be configured");

        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/me")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertTrue(response.statusCode() == 200 || response.statusCode() == 401
                || response.statusCode() == 403,
                "Unexpected WildFly response: " + response.statusCode());
    }
}
