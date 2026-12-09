package com.capitalhumano.backend.dao.impl;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.AuditoriaDAO;
import com.capitalhumano.backend.entidades.Auditoria;
import com.capitalhumano.backend.entidades.Consultor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional
public class AuditoriaDAOImpl implements AuditoriaDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void guardar(Auditoria a) {
        if (a.getUsuario() != null && a.getUsuario().getIdUsuario() != null) {
            String id = a.getUsuario().getIdUsuario().trim();
            Consultor consultor = em.find(Consultor.class, id);
            if (consultor == null) {
                consultor = em.find(Consultor.class, id.toLowerCase());
            }
            if (consultor != null) {
                a.setUsuario(consultor);
            }
        }
        em.persist(a);
    }
}