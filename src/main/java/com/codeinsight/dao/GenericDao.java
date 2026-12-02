package com.codeinsight.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;

public abstract class GenericDao<T> {

    @PersistenceContext(unitName = "codeinsightPU")
    protected EntityManager em;

    private final Class<T> type;

    protected GenericDao(Class<T> type) {
        this.type = type;
    }

    public T save(T entity) {
        return em.merge(entity);
    }

    public Optional<T> findById(Long id) {
        return Optional.ofNullable(em.find(type, id));
    }

    public List<T> findAll() {
        return em.createQuery("SELECT e FROM " + type.getSimpleName() + " e", type).getResultList();
    }

    public void delete(T entity) {
        em.remove(em.contains(entity) ? entity : em.merge(entity));
    }
}
