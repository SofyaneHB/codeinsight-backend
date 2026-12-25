package com.codeinsight.api;

import com.codeinsight.model.Utilisateur;
import com.codeinsight.service.AuthService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ejb.EJBException;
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
    @Path("/register")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response register(String body, @Context HttpServletRequest request) {
        try {
            JsonNode json = mapper.readTree(body);
            String motDePasse = json.path("motDePasse").asText("");
            String confirmation = json.path("confirmation").asText("");
            if (!motDePasse.equals(confirmation)) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(Map.of("error", "Les mots de passe ne correspondent pas.")).build();
            }

            Utilisateur utilisateur = authService.inscrire(
                    json.path("nom").asText(""), json.path("email").asText(""), motDePasse);
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute("utilisateur", utilisateur);
            return Response.status(Response.Status.CREATED).entity(utilisateurJson(utilisateur)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", e.getMessage())).build();
        } catch (EJBException e) {
            for (Throwable cause = e.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof IllegalArgumentException validationError) {
                    return Response.status(Response.Status.BAD_REQUEST)
                            .entity(Map.of("error", validationError.getMessage())).build();
                }
            }
            return Response.serverError()
                    .entity(Map.of("error", "Impossible de créer le compte.")).build();
        } catch (JsonProcessingException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Corps JSON invalide")).build();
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
