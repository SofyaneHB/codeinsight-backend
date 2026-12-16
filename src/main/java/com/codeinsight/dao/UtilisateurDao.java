package com.codeinsight.dao;

import jakarta.ejb.Stateless;
import com.codeinsight.model.*;
import java.util.List;
import java.util.Optional;

@Stateless
public class UtilisateurDao extends GenericDao<Utilisateur> {

    public UtilisateurDao() {
        super(Utilisateur.class);
    }

    public Optional<Utilisateur> findByEmail(String email) {
        return em.createQuery("SELECT u FROM Utilisateur u WHERE LOWER(u.email) = :e", Utilisateur.class)
                 .setParameter("e", email).getResultStream().findFirst();
    }

    public long countAll() {
        return em.createQuery("SELECT COUNT(u) FROM Utilisateur u", Long.class).getSingleResult();
    }
}
