package com.codeinsight.api;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Utilisateur;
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

@Path("/analyses")
@Produces(MediaType.APPLICATION_JSON)
public class AnalyseResource {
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
        if (u == null) return ProjetResource.unauthorized();
        var analyse = analyseDao.findById(id);
        if (analyse.isEmpty() || !analyse.get().getProjet().getUtilisateur().getId().equals(u.getId())) {
            return Response.status(Response.Status.FORBIDDEN).build();
        }
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            rapportService.genererPdf(analyse.get(), out);
            return Response.ok(out.toByteArray()).header("Content-Disposition",
                    "attachment; filename=\"codeinsight-analyse-" + id + ".pdf\"").build();
        } catch (Exception e) {
            return Response.serverError().entity(Map.of("error", e.getMessage())).build();
        }
    }

    @GET
    @Path("/{id}/qr.png")
    @Produces("image/png")
    public Response qr(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur u = ProjetResource.utilisateur(request);
        if (u == null) return ProjetResource.unauthorized();
        var analyse = analyseDao.findById(id);
        if (analyse.isEmpty() || !analyse.get().getProjet().getUtilisateur().getId().equals(u.getId())) {
            return Response.status(Response.Status.FORBIDDEN).build();
        }
        try {
            String url = "/rapports/" + id + "/pdf";
            return Response.ok(rapportService.genererQrCode(url)).build();
        } catch (Exception e) {
            return Response.serverError().build();
        }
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
            probleme.put("gravite", p.getGravite());
            probleme.put("fichier", p.getFichier());
            probleme.put("ligne", p.getLigne());
            probleme.put("message", p.getMessage());
            probleme.put("explicationIA", p.getExplicationIA());
            problemes.add(probleme);
        }
        json.put("problemes", problemes);
        return json;
    }
}
