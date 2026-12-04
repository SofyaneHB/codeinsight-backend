package com.codeinsight.api;

import com.codeinsight.model.Utilisateur;
import com.codeinsight.service.AuthService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.LinkedHashMap;
import java.util.Map;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {
    @Inject private AuthService authService;
    private final ObjectMapper mapper = new ObjectMapper();

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response login(String body, @Context HttpServletRequest request) {
        try {
            JsonNode json = mapper.readTree(body);
            var utilisateur = authService.authentifier(json.path("email").asText(), json.path("motDePasse").asText());
            if (utilisateur.isEmpty()) {
                return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Identifiants invalides")).build();
            }
            request.getSession(true).setAttribute("utilisateur", utilisateur.get());
            return Response.ok(utilisateurJson(utilisateur.get())).build();
        } catch (Exception e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", e.getMessage())).build();
        }
    }

    @POST
    @Path("/logout")
    public Response logout(@Context HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return Response.ok(Map.of("ok", true)).build();
    }

    @GET
    @Path("/me")
    public Response me(@Context HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return Response.status(Response.Status.UNAUTHORIZED).build();
        Utilisateur u = (Utilisateur) session.getAttribute("utilisateur");
        return u == null ? Response.status(Response.Status.UNAUTHORIZED).build()
                : Response.ok(utilisateurJson(u)).build();
    }

    static Map<String, Object> utilisateurJson(Utilisateur u) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", u.getId());
        json.put("nom", u.getNom());
        json.put("email", u.getEmail());
        json.put("role", u.getRole());
        return json;
    }
}
