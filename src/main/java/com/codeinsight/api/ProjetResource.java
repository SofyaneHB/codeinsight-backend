package com.codeinsight.api;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.dao.ProjetDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.Projet;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.service.AnalyseService;
import com.codeinsight.service.AnalyseJobService;
import com.codeinsight.service.GitHubImportException;
import com.codeinsight.service.ProjetService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.plugins.providers.multipart.MultipartFormDataInput;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Path("/projets")
@Produces(MediaType.APPLICATION_JSON)
public class ProjetResource {
    @Inject private ProjetService projetService;
    @Inject private ProjetDao projetDao;
    @Inject private AnalyseDao analyseDao;
    @Inject private AnalyseService analyseService;
    @Inject private AnalyseJobService analyseJobService;
    private final ObjectMapper mapper = new ObjectMapper();

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response importer(MultipartFormDataInput multipart,
                             @Context HttpServletRequest request) {
        Utilisateur u = utilisateur(request);
        if (u == null) return unauthorized();
        try {
            String nom = multipart.getFormDataPart("nom", String.class, null);
            InputStream archive = multipart.getFormDataPart("archive", InputStream.class, null);
            if (nom == null || nom.isBlank()) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "Le nom du projet est obligatoire")).build();
            }
            if (archive == null) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "L'archive ZIP est obligatoire")).build();
            }
            Projet projet = projetService.importer(u, nom, archive);
            return Response.status(Response.Status.CREATED).entity(projetJson(projet)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", e.getMessage())).build();
        } catch (IOException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Archive ZIP invalide")).build();
        } catch (Exception e) {
            return Response.serverError()
                    .entity(Map.of("error", e.getMessage())).build();
        }
    }

    /** Importe un depot GitHub {"url", "branche"?, "nom"?} et lance son analyse. */
    @POST
    @Path("/github")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response importerGitHub(String body, @Context HttpServletRequest request,
                                   @Context UriInfo uriInfo) {
        Utilisateur u = utilisateur(request);
        if (u == null) return unauthorized();
        try {
            JsonNode json = mapper.readTree(body);
            Projet projet = projetService.importerGitHub(u, json.path("nom").asText(""),
                    json.path("url").asText(""), json.path("branche").asText(""));
            return lancer(projet.getId(), request, uriInfo);
        } catch (GitHubImportException e) {
            return Response.status(e.getCode().statutHttp())
                    .entity(Map.of("error", e.getMessage(), "code", e.getCode().name())).build();
        } catch (JsonProcessingException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Corps JSON invalide")).build();
        } catch (Exception e) {
            return Response.serverError()
                    .entity(Map.of("error", String.valueOf(e.getMessage()))).build();
        }
    }

    @GET
    public Response lister(@Context HttpServletRequest request) {
        Utilisateur u = utilisateur(request);
        if (u == null) return unauthorized();
        List<Map<String, Object>> resultats = new ArrayList<>();
        for (Projet p : projetService.projetsDe(u)) resultats.add(projetJson(p));
        return Response.ok(resultats).build();
    }

    @GET
    @Path("/{id}")
    public Response detail(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur u = utilisateur(request);
        if (u == null) return unauthorized();
        return projetDao.findById(id)
                .filter(p -> p.getUtilisateur().getId().equals(u.getId()))
                .map(p -> Response.ok(projetJson(p)).build())
                .orElse(Response.status(Response.Status.FORBIDDEN).build());
    }

    @GET
    @Path("/{id}/analyses")
    public Response analyses(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur u = utilisateur(request);
        if (u == null) return unauthorized();
        var projet = projetDao.findById(id);
        if (projet.isEmpty() || !projet.get().getUtilisateur().getId().equals(u.getId())) {
            return Response.status(Response.Status.FORBIDDEN).build();
        }
        List<Map<String, Object>> resultats = new ArrayList<>();
        for (Analyse a : analyseDao.findByProjet(id)) resultats.add(AnalyseResource.analyseJson(a));
        return Response.ok(resultats).build();
    }

    @POST
    @Path("/{id}/analyses")
    public Response lancer(@PathParam("id") Long id, @Context HttpServletRequest request,
                           @Context UriInfo uriInfo) {
        Utilisateur u = utilisateur(request);
        if (u == null) return unauthorized();
        var projet = projetDao.findById(id);
        if (projet.isEmpty() || !projet.get().getUtilisateur().getId().equals(u.getId())) {
            return Response.status(Response.Status.FORBIDDEN).build();
        }
        Analyse analyse = analyseService.creer(projet.get());
        analyseJobService.executer(analyse.getId());
        return Response.accepted(AnalyseResource.analyseJson(analyse))
                .location(uriInfo.getBaseUriBuilder()
                        .path("analyses")
                        .path(analyse.getId().toString())
                        .build())
                .build();
    }

    static Map<String, Object> projetJson(Projet p) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", p.getId());
        json.put("nom", p.getNom());
        json.put("langage", p.getLangage());
        json.put("dateCreation", p.getDateCreation());
        return json;
    }

    static Utilisateur utilisateur(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (Utilisateur) session.getAttribute("utilisateur");
    }

    static Response unauthorized() {
        return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Authentification requise")).build();
    }
}
