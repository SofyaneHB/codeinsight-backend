package com.codeinsight.api;

import com.codeinsight.dao.UtilisateurDao;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.model.enums.Role;
import com.codeinsight.service.AdminDashboardService;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
public class AdminResource {
    @Inject private UtilisateurDao utilisateurDao;
    @Inject private AdminDashboardService dashboardService;

    @GET
    @Path("/dashboard")
    public Response dashboard(@Context HttpServletRequest request) {
        Utilisateur administrator = ProjetResource.utilisateur(request);
        if (administrator == null) return ProjetResource.unauthorized();
        if (administrator.getRole() != Role.ADMINISTRATEUR) {
            return Response.status(Response.Status.FORBIDDEN).build();
        }
        return Response.ok(dashboardService.resume()).build();
    }

    @GET
    @Path("/utilisateurs")
    public Response lister(@Context HttpServletRequest request) {
        Utilisateur administrator = ProjetResource.utilisateur(request);
        if (administrator == null) return ProjetResource.unauthorized();
        if (administrator.getRole() != Role.ADMINISTRATEUR) return Response.status(Response.Status.FORBIDDEN).build();
        List<Map<String, Object>> utilisateurs = new ArrayList<>();
        for (Utilisateur u : utilisateurDao.findAll()) utilisateurs.add(AuthResource.utilisateurJson(u));
        return Response.ok(utilisateurs).build();
    }

    @POST
    @Path("/utilisateurs/{id}/promouvoir")
    public Response promouvoir(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur administrator = ProjetResource.utilisateur(request);
        if (administrator == null) return ProjetResource.unauthorized();
        if (administrator.getRole() != Role.ADMINISTRATEUR) return Response.status(Response.Status.FORBIDDEN).build();

        return utilisateurDao.findById(id)
                .map(utilisateur -> {
                    utilisateur.setRole(Role.ADMINISTRATEUR);
                    return Response.ok(AuthResource.utilisateurJson(utilisateurDao.save(utilisateur))).build();
                })
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND)
                        .entity(Map.of("error", "Utilisateur introuvable")).build());
    }

    @DELETE
    @Path("/utilisateurs/{id}")
    public Response supprimer(@PathParam("id") Long id, @Context HttpServletRequest request) {
        Utilisateur administrateur = ProjetResource.utilisateur(request);
        if (administrateur == null) return ProjetResource.unauthorized();
        if (administrateur.getRole() != Role.ADMINISTRATEUR) return Response.status(Response.Status.FORBIDDEN).build();
        utilisateurDao.findById(id).ifPresent(utilisateurDao::delete);
        return Response.noContent().build();
    }
}
