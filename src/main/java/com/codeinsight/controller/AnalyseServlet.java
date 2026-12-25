package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.dao.ProjetDao;
import com.codeinsight.model.enums.StatusAnalyse;
import com.codeinsight.util.MarkdownRenderer;
import java.io.IOException;

@WebServlet("/analyses")
public class AnalyseServlet extends HttpServlet {

    @Inject private AnalyseService analyseService;
    @Inject private AnalyseJobService analyseJobService;
    @Inject private AnalyseDao analyseDao;
    @Inject private ProjetDao projetDao;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String projetId = req.getParameter("projet");
        String analyseId = req.getParameter("id");
        Utilisateur u = (Utilisateur) req.getSession(false).getAttribute("utilisateur");
        if (analyseId != null) {
            try {
                var analyse = analyseDao.findById(Long.parseLong(analyseId));
                if (analyse.isEmpty()) {
                    req.setAttribute("erreur", "Analyse introuvable.");
                } else if (analyse.get().getProjet().getUtilisateur().getId().equals(u.getId())) {
                    req.setAttribute("analyse", analyse.get());
                    req.setAttribute("syntheseIAHtml",
                            MarkdownRenderer.rendre(analyse.get().getSyntheseIA()));
                } else {
                    req.setAttribute("erreur", "Analyse inaccessible.");
                }
            } catch (NumberFormatException e) {
                req.setAttribute("erreur", "Identifiant d'analyse invalide.");
            }
        } else if (projetId != null) {
            projetDao.findById(Long.parseLong(projetId)).ifPresent(p -> {
                if (p.getUtilisateur().getId().equals(u.getId())) {
                    req.setAttribute("analyses", analyseDao.findByProjet(p.getId()));
                }
            });
        }
        req.getRequestDispatcher("/WEB-INF/views/analyse.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Utilisateur u = (Utilisateur) req.getSession(false).getAttribute("utilisateur");
            Projet projet = projetDao.findById(Long.parseLong(req.getParameter("projetId")))
                    .orElseThrow(() -> new IllegalArgumentException("Projet introuvable."));
            if (!projet.getUtilisateur().getId().equals(u.getId())) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            Analyse analyse = analyseService.creer(projet);
            analyseJobService.executer(analyse.getId());
            resp.sendRedirect(req.getContextPath() + "/analyses?id=" + analyse.getId());
        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }
}
