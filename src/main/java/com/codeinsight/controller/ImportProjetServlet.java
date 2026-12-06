package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import java.io.IOException;

@WebServlet("/projets/import")
@jakarta.servlet.annotation.MultipartConfig(maxFileSize = 50L * 1024 * 1024)
public class ImportProjetServlet extends HttpServlet {

    @Inject private ProjetService projetService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/import.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Utilisateur u = (Utilisateur) req.getSession().getAttribute("utilisateur");
        Part fichier = req.getPart("archive");
        try {
            projetService.importer(u, req.getParameter("nom"), fichier.getInputStream());
            resp.sendRedirect(req.getContextPath() + "/projets");
        } catch (IllegalArgumentException e) {
            req.setAttribute("erreur", e.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/import.jsp").forward(req, resp);
        }
    }
}
