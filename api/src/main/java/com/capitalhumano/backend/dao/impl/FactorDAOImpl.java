package com.capitalhumano.backend.dao.impl;

import java.util.List;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.FactorDAO;
import com.capitalhumano.backend.entidades.Factor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional
public class FactorDAOImpl implements FactorDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void guardar(Factor f) {
        em.persist(f);
    }

    @Override
    public void actualizar(Factor f) {
        em.merge(f);
    }

    @Override
    public void desactivar(String codigo) {
        Factor f = em.find(Factor.class, codigo);
        if (f != null) {
            f.setActivo(false);
            em.merge(f);
        }
    }

    @Override
    public Factor buscarPorCodigo(String codigo) {
        return em.find(Factor.class, codigo);
    }

    @Override
    public List<Factor> buscarPorCompetencia(String codigoCompetencia) {
        return em.createQuery(
                "SELECT f FROM Factor f WHERE f.activo = true "
                        + "AND f.competencia.codigo = :codigo "
                        + "ORDER BY f.numeroOrden ASC",
                Factor.class)
                .setParameter("codigo", codigoCompetencia)
                .getResultList();
    }

    @Override
    public List<Factor> buscar(String competencia, String nombre) {
        String comp = competencia == null ? "" : competencia.trim().toLowerCase();
        String nomb = nombre == null ? "" : nombre.trim().toLowerCase();
        return em.createQuery(
                "SELECT f FROM Factor f JOIN f.competencia c WHERE f.activo = true "
                        + "AND (:comp = '' OR LOWER(c.nombre) LIKE :compLike OR LOWER(c.codigo) LIKE :compLike) "
                        + "AND (:nomb = '' OR LOWER(f.nombre) LIKE :nombLike) "
                        + "ORDER BY f.nombre ASC",
                Factor.class)
                .setParameter("comp", comp)
                .setParameter("compLike", "%" + comp + "%")
                .setParameter("nomb", nomb)
                .setParameter("nombLike", "%" + nomb + "%")
                .getResultList();
    }
}