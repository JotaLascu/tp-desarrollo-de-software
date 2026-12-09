package com.capitalhumano.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.capitalhumano.backend.entidades.Candidato;

public interface CandidatoRepository extends JpaRepository<Candidato, Integer> {

    @Query(value = """
        SELECT c.*
        FROM candidato c
        WHERE COALESCE(c.eliminado, false) = false

          AND (
              TRIM(:apellido) = ''
              OR unaccent(LOWER(c.apellido))
                 LIKE unaccent(LOWER(CONCAT('%', :apellido, '%')))
          )

          AND (
              TRIM(:nombre) = ''
              OR unaccent(LOWER(c.nombre))
                 LIKE unaccent(LOWER(CONCAT('%', :nombre, '%')))
          )

          AND (
              :nroCandidato = -1
              OR c.nro_candidato = :nroCandidato
          )

        ORDER BY c.apellido ASC, c.nombre ASC
        """, nativeQuery = true)
    List<Candidato> buscarConFiltros(
            @Param("apellido") String apellido,
            @Param("nombre") String nombre,
            @Param("nroCandidato") Integer nroCandidato
    );
}