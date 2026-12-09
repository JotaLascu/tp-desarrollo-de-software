package com.capitalhumano.backend.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.capitalhumano.backend.dao.OpcionRespuestaDAO;
import com.capitalhumano.backend.entidades.OpcionRespuesta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional
public class OpcionRespuestaDAOImpl implements OpcionRespuestaDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void guardar(OpcionRespuesta c) {
        em.persist(c);
    }

    @Override
    public void actualizar(OpcionRespuesta c) {
        em.merge(c);
    }

    @Override
    public void eliminar(Long idOpcionRespuesta) {
        OpcionRespuesta o = em.find(OpcionRespuesta.class, idOpcionRespuesta);
        if (o != null) {
            o.setActivo(false);
            em.merge(o);
        }
    }

    @Override
    public OpcionRespuesta buscarPorId(Long idOpcionRespuesta) {
        return em.find(OpcionRespuesta.class, idOpcionRespuesta);
    }

    @Override
    public List<OpcionRespuesta> buscar(String nombre) {
        String filtro = nombre == null ? "" : nombre.trim().toLowerCase();
        return em.createQuery(
                "SELECT DISTINCT o FROM OpcionRespuesta o LEFT JOIN FETCH o.items "
                        + "WHERE o.activo = true "
                        + "AND (:filtro = '' OR LOWER(o.nombre) LIKE :likeFiltro) "
                        + "ORDER BY o.nombre ASC",
                OpcionRespuesta.class)
                .setParameter("filtro", filtro)
                .setParameter("likeFiltro", "%" + filtro + "%")
                .getResultList();
    }

    @Override
    public Boolean estaEnUso(Long idOpcionRespuesta) {
        Long cant = em.createQuery(
                "SELECT COUNT(p) FROM Pregunta p WHERE p.opcionRespuesta.idOpcionRespuesta = :id AND p.activo = true",
                Long.class)
                .setParameter("id", idOpcionRespuesta)
                .getSingleResult();
        return cant > 0;
    }
}