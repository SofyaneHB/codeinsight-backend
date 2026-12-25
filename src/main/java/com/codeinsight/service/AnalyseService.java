package com.codeinsight.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import com.codeinsight.dao.AnalyseDao;
import com.codeinsight.model.*;
import com.codeinsight.model.enums.StatusAnalyse;
import java.nio.file.Path;
import java.util.List;

/** Orchestre : analyse statique -> IA -> score -> sauvegarde. */
@Stateless
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class AnalyseService {

    @Inject private AnalyseDao analyseDao;
    @Inject private StaticAnalysisService staticAnalysis;
    @Inject private GeminiService gemini;
    @Inject private ScoreService scoreService;
    @Inject private GitHubRepositoryService gitHubRepository;

    public Analyse creer(Projet projet) {
        Analyse a = new Analyse();
        a.setProjet(projet);
        a.setStatut(StatusAnalyse.EN_ATTENTE);
        return analyseDao.save(a);
    }

    public void executer(Long analyseId) {
        Analyse a = analyseDao.findById(analyseId)
                .orElseThrow(() -> new IllegalArgumentException("Analyse introuvable."));
        a.setStatut(StatusAnalyse.EN_COURS);
        a = analyseDao.save(a);
        try {
            List<ProblemeDetecte> problemes = analyserSources(a.getProjet().getCheminStockage());
            for (ProblemeDetecte p : problemes) p.setAnalyse(a);
            a.getProblemes().addAll(problemes);
            a.setSyntheseIA(gemini.expliquer(problemes));
            a.setScoreGlobal(scoreService.calculer(problemes));
            a.setStatut(StatusAnalyse.TERMINEE);
        } catch (Exception e) {
            a.setStatut(StatusAnalyse.ECHEC);
            a.setSyntheseIA("L'analyse a echoue : " + e.getMessage());
        }
        analyseDao.save(a);
    }

    private List<ProblemeDetecte> analyserSources(String source) throws Exception {
        if (!GitHubRepositoryService.estSourceGitHub(source)) return staticAnalysis.analyser(Path.of(source));
        try (var clone = gitHubRepository.cloner(source)) {
            return staticAnalysis.analyser(clone.racine());
        }
    }
}
