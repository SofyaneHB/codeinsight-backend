package com.codeinsight.service;

import jakarta.ejb.Stateless;
import com.codeinsight.model.ProblemeDetecte;
import java.util.List;

/** Score global sur 100 : on retire des points selon la gravite. */
@Stateless
public class ScoreService {

    public double calculer(List<ProblemeDetecte> problemes) {
        double penalite = 0;
        for (ProblemeDetecte p : problemes) {
            penalite += switch (p.getGravite()) {
                case CRITIQUE -> 10;
                case HAUTE -> 5;
                case MOYENNE -> 2;
                case FAIBLE -> 0.5;
            };
        }
        return Math.max(0, 100 - penalite);
    }
}
