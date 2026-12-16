package com.codeinsight.service;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.dao.ProjetDao;
import com.codeinsight.dao.UtilisateurDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.Projet;
import com.codeinsight.model.enums.StatusAnalyse;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminDashboardServiceTest {
    @Test
    void summarizesPlatformActivityAndRecentFailures() throws Exception {
        Map<StatusAnalyse, Long> counts = new EnumMap<>(StatusAnalyse.class);
        counts.put(StatusAnalyse.TERMINEE, 4L);
        counts.put(StatusAnalyse.ECHEC, 2L);

        Projet project = new Projet();
        project.setId(17L);
        project.setNom("Projet de test");
        Analyse failedAnalysis = new Analyse();
        failedAnalysis.setId(42L);
        failedAnalysis.setDateAnalyse(LocalDateTime.of(2026, 12, 16, 10, 0));
        failedAnalysis.setStatut(StatusAnalyse.ECHEC);
        failedAnalysis.setSyntheseIA("Échec du scanner");
        failedAnalysis.setProjet(project);

        AnalyseDao analyseDao = new AnalyseDao() {
            @Override
            public Map<StatusAnalyse, Long> countByStatus() {
                return counts;
            }

            @Override
            public List<Analyse> findRecentFailures(int limit) {
                assertEquals(5, limit);
                return List.of(failedAnalysis);
            }
        };
        UtilisateurDao utilisateurDao = new UtilisateurDao() {
            @Override
            public long countAll() {
                return 3;
            }
        };
        ProjetDao projetDao = new ProjetDao() {
            @Override
            public long countAll() {
                return 6;
            }
        };

        AdminDashboardService service = new AdminDashboardService();
        setField(service, "analyseDao", analyseDao);
        setField(service, "utilisateurDao", utilisateurDao);
        setField(service, "projetDao", projetDao);

        Map<String, Object> summary = service.resume();
        assertEquals(3L, summary.get("nombreUtilisateurs"));
        assertEquals(6L, summary.get("nombreProjets"));
        assertEquals(6L, summary.get("nombreAnalyses"));

        @SuppressWarnings("unchecked")
        Map<String, Long> statusCounts = (Map<String, Long>) summary.get("analysesParStatut");
        assertEquals(0L, statusCounts.get("EN_ATTENTE"));
        assertEquals(0L, statusCounts.get("EN_COURS"));
        assertEquals(4L, statusCounts.get("TERMINEE"));
        assertEquals(2L, statusCounts.get("ECHEC"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> failures = (List<Map<String, Object>>) summary.get("echecsRecents");
        assertEquals(1, failures.size());
        assertEquals(42L, failures.get(0).get("id"));
        assertEquals("Projet de test", failures.get(0).get("projetNom"));
        assertEquals("Échec du scanner", failures.get(0).get("erreur"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
