package com.capitalhumano.backend.dao;

import java.util.List;

import com.capitalhumano.backend.entidades.Evaluacion;

public interface EvaluacionDAO {
    void guardar(Evaluacion e);

    Evaluacion buscarPorId(Long id);

    List<Evaluacion> buscarPorPuesto(String codigoPuesto);
}
