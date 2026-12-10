package com.codeinsight.controller;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import com.codeinsight.model.*;
import com.codeinsight.service.*;
import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.dao.RapportDao;
import java.io.IOException;

@WebServlet("/rapports/*")
public class RapportServlet extends HttpServlet {

    @Inject private RapportService rapportService;
    @Inject private AnalyseDao analyseDao;
    @Inject private RapportDao rapportDao;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Utilisateur u = (Utilisateur) req.getSession(false).getAttribute("utilisateur");
        String[] parties = req.getPathInfo() == null ? new String[0] : req.getPathInfo().substring(1).split("/");
        if (parties.length != 2) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            Analyse analyse = analyseDao.findById(Long.parseLong(parties[0]))
                    .orElseThrow(() -> new IllegalArgumentException("Analyse introuvable."));
            if (!analyse.getProjet().getUtilisateur().getId().equals(u.getId())) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            if ("pdf".equals(parties[1])) {
                Rapport rapport = analyse.getRapport();
                if (rapport == null) {
                    rapport = new Rapport();
                    rapport.setAnalyse(analyse);
                    rapport.setPdfUrl(req.getRequestURL().toString());
                    analyse.setRapport(rapport);
                    rapportDao.save(rapport);
                }
                resp.setContentType("application/pdf");
                resp.setHeader("Content-Disposition",
                        "attachment; filename=\"codeinsight-analyse-" + analyse.getId() + ".pdf\"");
                rapportService.genererPdf(analyse, resp.getOutputStream());
            } else if ("qr".equals(parties[1])) {
                String url = req.getRequestURL().toString().replace("/qr", "/pdf");
                resp.setContentType("image/png");
                resp.getOutputStream().write(rapportService.genererQrCode(url));
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (Exception e) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

}
