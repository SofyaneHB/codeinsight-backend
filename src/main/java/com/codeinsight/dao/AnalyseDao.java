package com.codeinsight.dao;

import jakarta.ejb.Stateless;
import com.codeinsight.model.*;
import java.util.List;
import java.util.Optional;

@Stateless
public class AnalyseDao extends GenericDao<Analyse> {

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
}
