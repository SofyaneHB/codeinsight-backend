package com.codeinsight.service;

import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.enums.Gravite;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ScoreServiceTest {
    @Test
    void calculateCriticalPenalty() {
        assertEquals(90.0, new ScoreService().calculer(List.of(probleme(Gravite.CRITIQUE))));
    }

    @Test
    void capsScoreAtZero() {
        assertEquals(0.0, new ScoreService().calculer(List.of(
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE),
                probleme(Gravite.CRITIQUE))));
    }

    private ProblemeDetecte probleme(Gravite gravite) {
        ProblemeDetecte p = new ProblemeDetecte();
        p.setGravite(gravite);
        return p;
    }
}
