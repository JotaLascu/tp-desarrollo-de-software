package com.capitalhumano.backend.dao.impl;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.capitalhumano.backend.dao.ConsultorDAO;
import com.capitalhumano.backend.entidades.Consultor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class ConsultorDAOImpl implements ConsultorDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Optional<Consultor> buscarPorId(String idUsuario) {
        if (idUsuario == null || idUsuario.isBlank()) {
            return Optional.empty();
        }
        Consultor c = em.find(Consultor.class, idUsuario.trim());
        if (c == null) {
            c = em.find(Consultor.class, idUsuario.trim().toLowerCase());
        }
        return Optional.ofNullable(c);
    }
}
