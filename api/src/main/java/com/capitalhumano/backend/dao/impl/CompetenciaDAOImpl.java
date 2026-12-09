package com.capitalhumano.backend.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.entidades.Competencia;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional
public class CompetenciaDAOImpl implements CompetenciaDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void guardar(Competencia c) {
        em.persist(c);
    }

    @Override
    public void actualizar(Competencia c) {
        em.merge(c);
    }

    @Override
    public void desactivar(String codigo) {
        Competencia c = em.find(Competencia.class, codigo);
        if (c != null) {
            c.setActivo(false);
            em.merge(c);
        }
    }

    @Override
    public Competencia buscarPorCodigo(String codigo) {
        return em.find(Competencia.class, codigo);
    }

    @Override
    public List<Competencia> buscarTodas() {
        return em.createQuery(
                "SELECT c FROM Competencia c WHERE c.activo = true ORDER BY c.nombre ASC",
                Competencia.class)
                .getResultList();
    }

    @Override
    public List<Competencia> buscar(String nombre) {
        String filtro = nombre == null ? "" : nombre.trim().toLowerCase();
        return em.createQuery(
                "SELECT c FROM Competencia c WHERE c.activo = true "
                        + "AND (:filtro = '' OR LOWER(c.nombre) LIKE :likeFiltro) "
                        + "ORDER BY c.nombre ASC",
                Competencia.class)
                .setParameter("filtro", filtro)
                .setParameter("likeFiltro", "%" + filtro + "%")
                .getResultList();
    }

    @Override
    public Boolean estaEnUso(String codigo) {
        Long factores = em.createQuery(
                "SELECT COUNT(f) FROM Factor f WHERE f.competencia.codigo = :codigo AND f.activo = true",
                Long.class)
                .setParameter("codigo", codigo)
                .getSingleResult();
        Long puestos = em.createQuery(
                "SELECT COUNT(cr) FROM CompetenciaRequerida cr WHERE cr.competencia.codigo = :codigo",
                Long.class)
                .setParameter("codigo", codigo)
                .getSingleResult();
        return (factores + puestos) > 0;
    }
}