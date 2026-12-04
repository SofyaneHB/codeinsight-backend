package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Inject private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        var user = authService.authentifier(req.getParameter("email"), req.getParameter("motDePasse"));
        if (user.isPresent()) {
            req.getSession(true).setAttribute("utilisateur", user.get());
            resp.sendRedirect(req.getContextPath() + "/projets");
        } else {
            req.setAttribute("erreur", "Identifiants invalides");
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
        }
    }
}
