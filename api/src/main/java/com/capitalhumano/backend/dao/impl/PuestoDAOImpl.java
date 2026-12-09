package com.capitalhumano.backend.dao.impl;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.repository.PuestoRepository;
import com.capitalhumano.backend.repository.EvaluacionRepository;

@Repository
public class PuestoDAOImpl implements PuestoDAO {

    private final PuestoRepository puestoRepository;
    private final EvaluacionRepository evaluacionRepository;

    public PuestoDAOImpl(
            PuestoRepository puestoRepository,
            EvaluacionRepository evaluacionRepository) {
        this.puestoRepository = puestoRepository;
        this.evaluacionRepository = evaluacionRepository;
    }

    @Override
    public void guardar(Puesto p) {
        puestoRepository.save(p);
    }

    @Override
    public void actualizar(Puesto p) {
        puestoRepository.save(p);
    }

    @Override
    public void eliminar(String codigo) {
        puestoRepository.findById(codigo).ifPresent(puesto -> {
            puesto.setActivo(false);
            puestoRepository.save(puesto);
        });
    }

    @Override
    public Puesto buscarPorCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }

        return puestoRepository.buscarConCompetencias(codigo);
    }

    @Override
    public List<Puesto> buscar(String codigo, String nombre, String empresa) {
        return puestoRepository.buscarConFiltros(codigo, nombre, empresa);
    }

    @Override
    public Boolean tieneEvaluacionesAsociadas(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return false;
        }

        return !evaluacionRepository
                .findByPuesto_CodigoOrderByFechaCreacionDesc(codigo)
                .isEmpty();
    }
}