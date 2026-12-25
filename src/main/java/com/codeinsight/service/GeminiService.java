package com.codeinsight.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.util.AppConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

/** Envoie les problemes detectes a l'API Gemini pour obtenir explications et recommandations. */
@Stateless
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class GeminiService {

    private static final String API_BASE =
            "https://generativelanguage.googleapis.com/v1beta/models/";

    private final HttpClient client;
    private final String apiKey;

    public GeminiService() {
        this(AppConfig.geminiApiKey());
    }

    GeminiService(String apiKey) {
        this.client = HttpClient.newHttpClient();
        this.apiKey = apiKey;
    }

    public String expliquer(List<ProblemeDetecte> problemes) throws Exception {
        if (problemes.isEmpty()) {
            return "PMD et SpotBugs n'ont detecte aucun probleme statique. "
                    + "Le score de 100/100 signifie qu'aucune penalite n'a ete appliquee aux problemes detectes; "
                    + "cela ne garantit pas l'absence de tous les defauts.";
        }
        if (apiKey == null || apiKey.isBlank()) {
            return "La synthèse IA est indisponible car GEMINI_API_KEY n'est pas configurée. "
                    + "Les constats statiques et le score restent disponibles.";
        }
        String prompt = construirePrompt(problemes);
        String corps = "{\"contents\":[{\"parts\":[{\"text\":" + jsonString(prompt) + "}]}]}";
        String endpoint = API_BASE + AppConfig.geminiModel() + ":generateContent";
        HttpRequest req = HttpRequest.newBuilder(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(corps))
                .build();
        HttpResponse<String> rep = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (rep.statusCode() < 200 || rep.statusCode() >= 300) {
            throw new IllegalStateException("Erreur Gemini (" + rep.statusCode() + ") : " + rep.body());
        }
        return extraireTexte(rep.body());
    }

    private String extraireTexte(String reponse) throws Exception {
        JsonNode root = new ObjectMapper().readTree(reponse);
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new IllegalStateException("Gemini n'a retourne aucun candidat.");
        }
        StringBuilder texte = new StringBuilder();
        for (JsonNode part : candidates.get(0).path("content").path("parts")) {
            if (part.hasNonNull("text")) {
                if (!texte.isEmpty()) texte.append('\n');
                texte.append(part.get("text").asText());
            }
        }
        if (texte.isEmpty()) throw new IllegalStateException("Gemini n'a retourne aucun texte.");
        return texte.toString();
    }

    String construirePrompt(List<ProblemeDetecte> problemes) {
        StringBuilder sb = new StringBuilder(
            "Tu es un expert Java/Jakarta EE. Reponds en francais, directement sur les constats fournis. "
                    + "N'ajoute ni salutation ni introduction generique. Pour chaque probleme, donne le sens de la regle, "
                    + "son impact probable avec un niveau de certitude proportionne aux informations disponibles, "
                    + "et une action corrective concrete. N'invente pas de code source ni de contexte absent; "
                    + "si le constat seul ne permet pas de confirmer un impact, indique-le. "
                    + "Ne presente pas un avertissement de qualite comme une vulnerabilite ou un defaut critique "
                    + "sans preuve explicite dans le constat.\n");
        for (ProblemeDetecte p : problemes) {
            sb.append("- [").append(p.getGravite()).append("] ")
              .append(p.getFichier()).append(":").append(p.getLigne())
              .append(" ").append(p.getMessage()).append("\n");
        }
        return sb.toString();
    }

    private String jsonString(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
