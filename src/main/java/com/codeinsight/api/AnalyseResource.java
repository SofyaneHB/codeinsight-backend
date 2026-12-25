package com.codeinsight.api;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.model.enums.Gravite;
import com.codeinsight.service.RapportService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

@Path("/analyses")
@Produces(MediaType.APPLICATION_JSON)
public class AnalyseResource {
    private static final Logger LOGGER = Logger.getLogger(AnalyseResource.class.getName());

    @Inject private AnalyseDao analyseDao;
    @Inject private RapportService rapportService;

    @GET
    @Path("/{id}")
    public Response detail(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur u = ProjetResource.utilisateur(request);
        if (u == null) return ProjetResource.unauthorized();
        return analyseDao.findById(id)
                .filter(a -> a.getProjet().getUtilisateur().getId().equals(u.getId()))
                .map(a -> Response.ok(analyseJson(a)).build())
                .orElse(Response.status(Response.Status.FORBIDDEN).build());
    }

    @GET
    @Path("/{id}/rapport.pdf")
    @Produces("application/pdf")
    public Response pdf(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur u = ProjetResource.utilisateur(request);
        if (u == null) return textResponse(Response.Status.UNAUTHORIZED, "Authentification requise");
        var analyse = analyseDao.findById(id);
        if (analyse.isEmpty() || !analyse.get().getProjet().getUtilisateur().getId().equals(u.getId())) {
            return textResponse(Response.Status.FORBIDDEN, "Accès refusé");
        }
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            rapportService.genererPdf(analyse.get(), out);
            return Response.ok(out.toByteArray()).header("Content-Disposition",
                    "attachment; filename=\"codeinsight-analyse-" + id + ".pdf\"").build();
        } catch (Exception e) {
            LOGGER.log(java.util.logging.Level.SEVERE, "Unable to generate PDF for analysis " + id, e);
            return textResponse(Response.Status.INTERNAL_SERVER_ERROR, "Unable to generate PDF");
        }
    }

    @GET
    @Path("/{id}/qr.png")
    @Produces("image/png")
    public Response qr(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur u = ProjetResource.utilisateur(request);
        if (u == null) return textResponse(Response.Status.UNAUTHORIZED, "Authentification requise");
        var analyse = analyseDao.findById(id);
        if (analyse.isEmpty() || !analyse.get().getProjet().getUtilisateur().getId().equals(u.getId())) {
            return textResponse(Response.Status.FORBIDDEN, "Accès refusé");
        }
        try {
            String frontendOrigin = request.getHeader("X-Frontend-Origin");
            String token = analyseDao.getOrCreateShareToken(id);
            if (token == null) {
                return textResponse(Response.Status.CONFLICT, "Le rapport n’est pas encore disponible au partage.");
            }
            String url = qrReportUrl(frontendOrigin, token);
            return Response.ok(rapportService.genererQrCode(url)).build();
        } catch (Exception e) {
            LOGGER.log(java.util.logging.Level.SEVERE, "Unable to generate QR code for analysis " + id, e);
            return Response.serverError()
                    .type(MediaType.TEXT_PLAIN)
                    .entity("Unable to generate QR code").build();
        }
    }

    static String qrReportUrl(String frontendOrigin, String token) {
        if (frontendOrigin != null) {
            String origin = frontendOrigin.trim();
            if (origin.matches("^https?://[^\\s]+$")) {
                return origin.replaceAll("/+$", "") + "/api/public/rapports/" + token;
            }
        }
        return "/api/public/rapports/" + token;
    }

    static Response textResponse(Response.Status status, String message) {
        return Response.status(status)
                .type(MediaType.TEXT_PLAIN)
                .entity(message)
                .build();
    }

    static Map<String, Object> analyseJson(Analyse a) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", a.getId());
        json.put("dateAnalyse", a.getDateAnalyse());
        json.put("statut", a.getStatut());
        json.put("scoreGlobal", a.getScoreGlobal());
        json.put("syntheseIA", a.getSyntheseIA());
        json.put("projet", ProjetResource.projetJson(a.getProjet()));
        List<Map<String, Object>> problemes = new ArrayList<>();
        for (ProblemeDetecte p : a.getProblemes()) {
            Map<String, Object> probleme = new LinkedHashMap<>();
            probleme.put("categorie", p.getCategorie());
            probleme.put("gravite", severityApiValue(p.getGravite()));
            probleme.put("fichier", p.getFichier());
            probleme.put("ligne", p.getLigne());
            probleme.put("message", p.getMessage());
            probleme.put("explicationIA", p.getExplicationIA());
            problemes.add(probleme);
        }
        json.put("problemes", problemes);
        return json;
    }

    static String severityApiValue(Gravite gravite) {
        if (gravite == null) return "LOW";
        return switch (gravite) {
            case CRITIQUE -> "CRITICAL";
            case HAUTE -> "HIGH";
            case MOYENNE -> "MEDIUM";
            case FAIBLE -> "LOW";
        };
    }
}
