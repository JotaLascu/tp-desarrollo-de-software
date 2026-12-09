package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.Resultado;

public interface ResultadoDAO {
    void guardar(Resultado r);
    Resultado buscarPorCuestionario(Long idCuestionario);
    List<Resultado> listarPorPuesto(String codigoPuesto);
}
