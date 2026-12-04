package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import com.codeinsight.dao.UtilisateurDao;
import java.io.IOException;

@WebServlet("/admin/utilisateurs")
public class AdminUtilisateursServlet extends HttpServlet {
    @Inject private UtilisateurDao utilisateurDao;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("utilisateurs", utilisateurDao.findAll());
        req.getRequestDispatcher("/WEB-INF/views/admin/utilisateurs.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = req.getParameter("action");
        Long id = Long.parseLong(req.getParameter("id"));
        utilisateurDao.findById(id).ifPresent(u -> {
            if ("supprimer".equals(action)) utilisateurDao.delete(u);
            if ("promouvoir".equals(action)) {
                u.setRole(com.codeinsight.model.enums.Role.ADMINISTRATEUR);
                utilisateurDao.save(u);
            }
        });
        resp.sendRedirect(req.getContextPath() + "/admin/utilisateurs");
    }

}
