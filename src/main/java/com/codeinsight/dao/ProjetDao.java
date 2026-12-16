package com.codeinsight.dao;

import jakarta.ejb.Stateless;
import com.codeinsight.model.*;
import java.util.List;
import java.util.Optional;

@Stateless
public class ProjetDao extends GenericDao<Projet> {

    public ProjetDao() {
        super(Projet.class);
    }

    public List<Projet> findByUtilisateur(Long utilisateurId) {
        return em.createQuery("SELECT p FROM Projet p WHERE p.utilisateur.id = :u ORDER BY p.dateCreation DESC", Projet.class)
                 .setParameter("u", utilisateurId).getResultList();
    }

    public long countAll() {
        return em.createQuery("SELECT COUNT(p) FROM Projet p", Long.class).getSingleResult();
    }
}
