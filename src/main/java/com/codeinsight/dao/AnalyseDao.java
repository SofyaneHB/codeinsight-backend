package com.codeinsight.dao;

import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import com.codeinsight.model.*;
import com.codeinsight.model.enums.StatusAnalyse;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Stateless
public class AnalyseDao extends GenericDao<Analyse> {
    private static final SecureRandom SHARE_TOKEN_RANDOM = new SecureRandom();

    public AnalyseDao() {
        super(Analyse.class);
    }

    @Override
    public Optional<Analyse> findById(Long id) {
        return em.createQuery(
                        "SELECT DISTINCT a FROM Analyse a " +
                        "JOIN FETCH a.projet " +
                        "JOIN FETCH a.projet.utilisateur " +
                        "LEFT JOIN FETCH a.problemes " +
                        "LEFT JOIN FETCH a.rapport " +
                        "WHERE a.id = :id",
                        Analyse.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    public String getOrCreateShareToken(Long analyseId) {
        Analyse analyse = em.find(Analyse.class, analyseId, LockModeType.PESSIMISTIC_WRITE);
        if (analyse == null || analyse.getStatut() != StatusAnalyse.TERMINEE) return null;
        if (analyse.getShareToken() == null) {
            byte[] token = new byte[32];
            SHARE_TOKEN_RANDOM.nextBytes(token);
            analyse.setShareToken(HexFormat.of().formatHex(token));
        }
        return analyse.getShareToken();
    }

    public Optional<Analyse> findByShareToken(String token) {
        return em.createQuery(
                        "SELECT DISTINCT a FROM Analyse a " +
                        "JOIN FETCH a.projet " +
                        "LEFT JOIN FETCH a.problemes " +
                        "LEFT JOIN FETCH a.rapport " +
                        "WHERE a.shareToken = :token AND a.statut = :statut",
                        Analyse.class)
                .setParameter("token", token)
                .setParameter("statut", StatusAnalyse.TERMINEE)
                .getResultStream()
                .findFirst();
    }

    public List<Analyse> findByProjet(Long projetId) {
        return em.createQuery(
                        "SELECT DISTINCT a FROM Analyse a " +
                        "JOIN FETCH a.projet " +
                        "JOIN FETCH a.projet.utilisateur " +
                        "LEFT JOIN FETCH a.problemes " +
                        "LEFT JOIN FETCH a.rapport " +
                        "WHERE a.projet.id = :p ORDER BY a.dateAnalyse DESC",
                        Analyse.class)
                 .setParameter("p", projetId).getResultList();
    }

    public Map<StatusAnalyse, Long> countByStatus() {
        Map<StatusAnalyse, Long> counts = new EnumMap<>(StatusAnalyse.class);
        List<Object[]> results = em.createQuery(
                        "SELECT a.statut, COUNT(a) FROM Analyse a GROUP BY a.statut",
                        Object[].class)
                .getResultList();
        for (Object[] result : results) {
            counts.put((StatusAnalyse) result[0], (Long) result[1]);
        }
        return counts;
    }

    public List<Analyse> findRecentFailures(int limit) {
        return em.createQuery(
                        "SELECT a FROM Analyse a JOIN FETCH a.projet " +
                        "WHERE a.statut = :statut ORDER BY a.dateAnalyse DESC",
                        Analyse.class)
                .setParameter("statut", StatusAnalyse.ECHEC)
                .setMaxResults(limit)
                .getResultList();
    }
}
