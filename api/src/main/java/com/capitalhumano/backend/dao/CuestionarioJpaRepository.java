package com.capitalhumano.backend.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;

public interface CuestionarioJpaRepository extends JpaRepository<Cuestionario, Long> {

    Optional<Cuestionario> findByClaveAcceso(String claveAcceso);

    List<Cuestionario> findByEvaluacionIdEvaluacionIn(List<Long> idsEvaluaciones);

    List<Cuestionario> findByEstadoIn(List<EstadoCuestionario> estados);

    @Query("SELECT DISTINCT c FROM Cuestionario c JOIN c.bloques b JOIN b.preguntasSeleccionadas ps "
            + "WHERE ps.idPreguntaSeleccionada = :id")
    Optional<Cuestionario> buscarPorPreguntaSeleccionada(@Param("id") Long id);
}
