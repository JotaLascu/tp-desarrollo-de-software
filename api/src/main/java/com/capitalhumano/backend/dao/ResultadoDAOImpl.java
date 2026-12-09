package com.capitalhumano.backend.dao;

import java.util.List;
import org.springframework.stereotype.Repository;
import com.capitalhumano.backend.entidades.Resultado;

@Repository
public class ResultadoDAOImpl implements ResultadoDAO {

    private final ResultadoJpaRepository jpaRepository;

    public ResultadoDAOImpl(ResultadoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void guardar(Resultado r) {
        jpaRepository.save(r);
    }

    @Override
    public Resultado buscarPorCuestionario(Long idCuestionario) {
        Resultado encontrado = jpaRepository.findByCuestionarioIdCuestionario(idCuestionario).orElse(null);
        return encontrado;
    }

    @Override
    public List<Resultado> listarPorPuesto(String codigoPuesto) {
        List<Resultado> lista = jpaRepository.findByCuestionarioEvaluacionPuestoCodigo(codigoPuesto);
        return lista;
    }
}