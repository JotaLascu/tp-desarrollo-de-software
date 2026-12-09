
package com.capitalhumano.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.capitalhumano.backend.entidades.Evaluacion;

public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {

    @EntityGraph(attributePaths = {"puesto", "consultor"})
    List<Evaluacion> findByPuesto_CodigoOrderByFechaCreacionDesc(
            String codigoPuesto
    );
}
