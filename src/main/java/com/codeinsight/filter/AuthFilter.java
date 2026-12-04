package com.codeinsight.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.model.enums.Role;
import java.io.IOException;

@WebFilter("/*")
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest rq, ServletResponse rs, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) rq;
        HttpServletResponse resp = (HttpServletResponse) rs;
        String chemin = req.getRequestURI().substring(req.getContextPath().length());

        boolean publique = chemin.startsWith("/login") || chemin.startsWith("/register")
                || chemin.startsWith("/assets") || chemin.equals("/");
        boolean api = chemin.startsWith("/api/");
        Utilisateur u = req.getSession(false) == null ? null : (Utilisateur) req.getSession(false).getAttribute("utilisateur");

        if (!publique && !api && u == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (chemin.startsWith("/admin") && (u == null || u.getRole() != Role.ADMINISTRATEUR)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(rq, rs);
    }
}
