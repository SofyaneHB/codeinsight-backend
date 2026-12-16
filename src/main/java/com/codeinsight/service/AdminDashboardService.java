package com.codeinsight.service;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.dao.ProjetDao;
import com.codeinsight.dao.UtilisateurDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.enums.StatusAnalyse;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Stateless
public class AdminDashboardService {
    private static final int RECENT_FAILURE_LIMIT = 5;

    @Inject private AnalyseDao analyseDao;
    @Inject private ProjetDao projetDao;
    @Inject private UtilisateurDao utilisateurDao;

    public Map<String, Object> resume() {
        Map<StatusAnalyse, Long> counts = analyseDao.countByStatus();
        Map<String, Long> countsByStatus = new LinkedHashMap<>();
        long totalAnalyses = 0;
        for (StatusAnalyse status : StatusAnalyse.values()) {
            long count = counts.getOrDefault(status, 0L);
            countsByStatus.put(status.name(), count);
            totalAnalyses += count;
        }

        List<Map<String, Object>> failures = new ArrayList<>();
        for (Analyse analyse : analyseDao.findRecentFailures(RECENT_FAILURE_LIMIT)) {
            Map<String, Object> failure = new LinkedHashMap<>();
            failure.put("id", analyse.getId());
            failure.put("dateAnalyse", analyse.getDateAnalyse());
            failure.put("projetId", analyse.getProjet().getId());
            failure.put("projetNom", analyse.getProjet().getNom());
            failure.put("erreur", analyse.getSyntheseIA());
            failures.add(failure);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("nombreUtilisateurs", utilisateurDao.countAll());
        summary.put("nombreProjets", projetDao.countAll());
        summary.put("nombreAnalyses", totalAnalyses);
        summary.put("analysesParStatut", countsByStatus);
        summary.put("echecsRecents", failures);
        return summary;
    }
}
