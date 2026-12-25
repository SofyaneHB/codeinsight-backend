package com.codeinsight.service;

import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.model.Analyse;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.Projet;
import com.codeinsight.model.enums.Gravite;
import com.codeinsight.model.enums.StatusAnalyse;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalyseServiceTest {

    @Test
    void completesStaticAnalysisAndScoreWhenGeminiIsNotConfigured() throws Exception {
        Analyse analyse = new Analyse();
        Projet projet = new Projet();
        projet.setCheminStockage("/tmp/projet-test");
        analyse.setProjet(projet);

        ProblemeDetecte problem = new ProblemeDetecte();
        problem.setGravite(Gravite.HAUTE);
        problem.setFichier("Example.java");
        problem.setLigne(12);
        problem.setMessage("Test finding");

        AnalyseDao dao = new AnalyseDao() {
            @Override
            public Optional<Analyse> findById(Long id) {
                return Optional.of(analyse);
            }

            @Override
            public Analyse save(Analyse entity) {
                return entity;
            }
        };
        StaticAnalysisService staticAnalysis = new StaticAnalysisService() {
            @Override
            public List<ProblemeDetecte> analyser(Path racineProjet) {
                return List.of(problem);
            }
        };

        AnalyseService service = new AnalyseService();
        inject(service, "analyseDao", dao);
        inject(service, "staticAnalysis", staticAnalysis);
        inject(service, "gemini", new GeminiService(null));
        inject(service, "scoreService", new ScoreService());
        inject(service, "gitHubRepository", new GitHubRepositoryService());

        service.executer(1L);

        assertEquals(StatusAnalyse.TERMINEE, analyse.getStatut());
        assertEquals(1, analyse.getProblemes().size());
        assertEquals(95.0, analyse.getScoreGlobal());
        assertTrue(analyse.getSyntheseIA().contains("GEMINI_API_KEY"));
        assertTrue(analyse.getSyntheseIA().contains("score restent disponibles"));
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}