package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import java.io.IOException;

@WebServlet("/projets")
public class ProjetServlet extends HttpServlet {

    @Inject private ProjetService projetService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Utilisateur u = (Utilisateur) req.getSession().getAttribute("utilisateur");
        req.setAttribute("projets", projetService.projetsDe(u));
        req.getRequestDispatcher("/WEB-INF/views/projets.jsp").forward(req, resp);
    }

}
