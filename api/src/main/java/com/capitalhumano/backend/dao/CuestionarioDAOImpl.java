package com.capitalhumano.backend.dao;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;

@Repository
public class CuestionarioDAOImpl implements CuestionarioDAO {

    private final CuestionarioJpaRepository jpaRepository;

    public CuestionarioDAOImpl(CuestionarioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void guardar(Cuestionario c) {
        jpaRepository.save(c);
    }

    @Override
    public void actualizar(Cuestionario c) {
        jpaRepository.save(c);
    }

    @Override
    public Cuestionario buscarPorId(Long id) {
        if (id == null) {
            return null;
        }
        return jpaRepository.findById(id).orElse(null);
    }

    @Override
    public Cuestionario buscarPorClave(String claveAcceso) {
        if (claveAcceso == null || claveAcceso.isBlank()) {
            return null;
        }
        return jpaRepository.findByClaveAcceso(claveAcceso.trim()).orElse(null);
    }

    @Override
    public List<Cuestionario> buscarNoFinalizados() {
        return jpaRepository.findByEstadoIn(List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO));
    }

    @Override
    public Cuestionario buscarPorPreguntaSeleccionada(Long idPreguntaSeleccionada) {
        if (idPreguntaSeleccionada == null) {
            return null;
        }
        return jpaRepository.buscarPorPreguntaSeleccionada(idPreguntaSeleccionada).orElse(null);
    }

    @Override
    public List<Cuestionario> buscarPorEvaluaciones(List<Long> idsEvaluaciones) {
        if (idsEvaluaciones == null || idsEvaluaciones.isEmpty()) {
            return new ArrayList<>();
        }
        return jpaRepository.findByEvaluacionIdEvaluacionIn(idsEvaluaciones);
    }
}
