package com.capitalhumano.backend.dao.impl;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.capitalhumano.backend.dao.EvaluacionDAO;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.repository.EvaluacionRepository;

@Repository
public class EvaluacionDAOImpl implements EvaluacionDAO {

    private final EvaluacionRepository evaluacionRepository;

    public EvaluacionDAOImpl(EvaluacionRepository evaluacionRepository) {
        this.evaluacionRepository = evaluacionRepository;
    }

    @Override
    public void guardar(Evaluacion e) {
        evaluacionRepository.save(e);
    }

    @Override
    public Evaluacion buscarPorId(Long id) {
        if (id == null) {
            return null;
        }
        return evaluacionRepository.findById(id).orElse(null);
    }

    @Override
    public List<Evaluacion> buscarPorPuesto(String codigoPuesto) {
        if (codigoPuesto == null || codigoPuesto.isBlank()) {
            return List.of();
        }

        return evaluacionRepository
                .findByPuesto_CodigoOrderByFechaCreacionDesc(codigoPuesto);
    }
}