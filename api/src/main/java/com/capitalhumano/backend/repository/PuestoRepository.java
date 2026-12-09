
package com.capitalhumano.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.capitalhumano.backend.entidades.Puesto;

public interface PuestoRepository extends JpaRepository<Puesto, String> {

    @Query("""
        SELECT p
        FROM Puesto p
        WHERE p.activo = true
          AND (:codigo IS NULL OR :codigo = ''
               OR LOWER(p.codigo) LIKE LOWER(CONCAT('%', :codigo, '%')))
          AND (:nombre IS NULL OR :nombre = ''
               OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
          AND (:empresa IS NULL OR :empresa = ''
               OR LOWER(p.empresa.nombre) LIKE LOWER(CONCAT('%', :empresa, '%')))
        ORDER BY p.nombre ASC
    """)
    List<Puesto> buscarConFiltros(
            @Param("codigo") String codigo,
            @Param("nombre") String nombre,
            @Param("empresa") String empresa
    );

    @Query("""
        SELECT p
        FROM Puesto p
        LEFT JOIN FETCH p.competenciasRequeridas cr
        LEFT JOIN FETCH cr.competencia c
        WHERE p.codigo = :codigo
    """)
    Puesto buscarConCompetencias(@Param("codigo") String codigo);
}
