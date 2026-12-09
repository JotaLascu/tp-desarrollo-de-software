package com.capitalhumano.backend.dao.impl;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.capitalhumano.backend.dao.EmpresaDAO;
import com.capitalhumano.backend.entidades.Empresa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class EmpresaDAOImpl implements EmpresaDAO {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<Empresa> buscarTodas() {
        return em.createQuery("SELECT e FROM Empresa e WHERE e.activo = true ORDER BY e.nombre ASC", Empresa.class)
                .getResultList();
    }

    @Override
    public Empresa buscarPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        List<Empresa> lista = em.createQuery(
                "SELECT e FROM Empresa e WHERE LOWER(e.nombre) = :nombre", Empresa.class)
                .setParameter("nombre", nombre.trim().toLowerCase())
                .getResultList();
        return lista.isEmpty() ? null : lista.get(0);
    }
}
