package com.capitalhumano.backend.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.capitalhumano.backend.entidades.Resultado;

public interface ResultadoJpaRepository extends JpaRepository<Resultado, Long> {

    Optional<Resultado> findByCuestionarioIdCuestionario(Long idCuestionario);

    List<Resultado> findByCuestionarioEvaluacionPuestoCodigo(String codigoPuesto);
}