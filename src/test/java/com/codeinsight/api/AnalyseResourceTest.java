package com.codeinsight.api;

import com.codeinsight.model.enums.Gravite;
import org.junit.jupiter.api.Test;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnalyseResourceTest {
    @Test
    void buildsPlainTextErrorForBinaryEndpoints() {
        Response response = AnalyseResource.textResponse(Response.Status.UNAUTHORIZED, "Authentification requise");

        assertEquals(401, response.getStatus());
        assertEquals(MediaType.TEXT_PLAIN, response.getMediaType().toString());
        assertEquals("Authentification requise", response.getEntity());
    }

    @Test
    void buildsPublicShareUrlForQrCode() {
        String token = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        assertEquals(
                "http://127.0.0.1:3000/api/public/rapports/" + token,
                AnalyseResource.qrReportUrl("http://127.0.0.1:3000", token)
        );
        assertEquals(
                "https://example.com/api/public/rapports/" + token,
                AnalyseResource.qrReportUrl("https://example.com/", token)
        );
        assertEquals(
                "/api/public/rapports/" + token,
                AnalyseResource.qrReportUrl(null, token)
        );
    }

    @Test
    void mapsBackendSeveritiesToApiSeverities() {
        assertEquals("CRITICAL", AnalyseResource.severityApiValue(Gravite.CRITIQUE));
        assertEquals("HIGH", AnalyseResource.severityApiValue(Gravite.HAUTE));
        assertEquals("MEDIUM", AnalyseResource.severityApiValue(Gravite.MOYENNE));
        assertEquals("LOW", AnalyseResource.severityApiValue(Gravite.FAIBLE));
        assertEquals("LOW", AnalyseResource.severityApiValue(null));
    }
}