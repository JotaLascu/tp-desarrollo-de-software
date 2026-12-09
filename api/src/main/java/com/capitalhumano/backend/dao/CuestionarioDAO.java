package com.capitalhumano.backend.dao;

import java.util.List;

import com.capitalhumano.backend.entidades.Cuestionario;

public interface CuestionarioDAO {
    void guardar(Cuestionario c);

    void actualizar(Cuestionario c);

    Cuestionario buscarPorId(Long id);

    Cuestionario buscarPorClave(String claveAcceso);

    /** Cuestionarios en estado ACTIVO o EN_PROCESO (candidatos a vencer). */
    List<Cuestionario> buscarNoFinalizados();

    /** Cuestionario que contiene la pregunta seleccionada indicada. */
    Cuestionario buscarPorPreguntaSeleccionada(Long idPreguntaSeleccionada);

    /** Cuestionarios de las evaluaciones indicadas. */
    List<Cuestionario> buscarPorEvaluaciones(List<Long> idsEvaluaciones);
}
