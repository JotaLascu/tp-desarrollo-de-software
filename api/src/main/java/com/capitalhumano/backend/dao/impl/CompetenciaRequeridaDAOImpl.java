package com.capitalhumano.backend.dao.impl;

import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CompetenciaRequeridaDAO;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional
public class CompetenciaRequeridaDAOImpl implements CompetenciaRequeridaDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void guardar(CompetenciaRequerida cr) {
        em.persist(cr);
    }

    @Override
    public void actualizar(CompetenciaRequerida cr) {
        em.merge(cr);
    }

    @Override
    public void eliminar(String codigoPuesto, String codigoCompetencia) {
        em.createQuery("DELETE FROM CompetenciaRequerida cr WHERE cr.puesto.codigo = :p "
                + "AND cr.competencia.codigo = :c")
                .setParameter("p", codigoPuesto)
                .setParameter("c", codigoCompetencia)
                .executeUpdate();
    }

    @Override
    public List<CompetenciaRequerida> buscarPorPuesto(String codigoPuesto) {
        return em.createQuery("SELECT cr FROM CompetenciaRequerida cr WHERE cr.puesto.codigo = :p",
                CompetenciaRequerida.class)
                .setParameter("p", codigoPuesto)
                .getResultList();
    }
}
