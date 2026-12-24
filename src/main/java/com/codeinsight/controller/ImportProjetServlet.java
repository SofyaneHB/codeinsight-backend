package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import java.io.InputStream;
import java.io.IOException;

@WebServlet("/projets/import")
@jakarta.servlet.annotation.MultipartConfig(maxFileSize = 50L * 1024 * 1024)
public class ImportProjetServlet extends HttpServlet {

    @Inject private ProjetService projetService;
    @Inject private AnalyseService analyseService;
    @Inject private AnalyseJobService analyseJobService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/import.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Utilisateur u = (Utilisateur) req.getSession().getAttribute("utilisateur");
        String sourceType = req.getParameter("sourceType");

        if ("github".equals(sourceType)) {
            importerGitHub(req, resp, u);
            return;
        }

        Part fichier = req.getPart("archive");
        if (fichier == null || fichier.getSize() == 0) {
            req.setAttribute("erreur", "Selectionnez une archive ZIP a importer.");
            req.getRequestDispatcher("/WEB-INF/views/import.jsp").forward(req, resp);
            return;
        }
        try {
            try (InputStream archive = fichier.getInputStream()) {
                projetService.importer(u, req.getParameter("nom"), archive);
            }
            resp.sendRedirect(req.getContextPath() + "/projets");
        } catch (IllegalArgumentException e) {
            afficherErreur(req, resp, e.getMessage());
        } catch (IOException e) {
            afficherErreur(req, resp, "Impossible de lire l'archive ZIP.");
        }
    }

    private void importerGitHub(HttpServletRequest req, HttpServletResponse resp, Utilisateur u)
            throws ServletException, IOException {
        try {
            Projet projet = projetService.importerGitHub(u, req.getParameter("nom"),
                    req.getParameter("url"), req.getParameter("branche"));
            Analyse analyse = analyseService.creer(projet);
            analyseJobService.executer(analyse.getId());
            resp.sendRedirect(req.getContextPath() + "/analyses?id=" + analyse.getId());
        } catch (GitHubImportException | IllegalArgumentException e) {
            req.setAttribute("sourceType", "github");
            req.setAttribute("nom", req.getParameter("nom"));
            req.setAttribute("url", req.getParameter("url"));
            req.setAttribute("branche", req.getParameter("branche"));
            afficherErreur(req, resp, e.getMessage());
        }
    }

    private void afficherErreur(HttpServletRequest req, HttpServletResponse resp, String message)
            throws ServletException, IOException {
        req.setAttribute("erreur", message);
        req.getRequestDispatcher("/WEB-INF/views/import.jsp").forward(req, resp);
    }
}
