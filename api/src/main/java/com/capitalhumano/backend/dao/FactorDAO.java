package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.Factor;

public interface FactorDAO {
    void guardar(Factor f);
    void actualizar(Factor f);
    void desactivar(String codigo);
    Factor buscarPorCodigo(String codigo);
    List<Factor> buscarPorCompetencia(String codigoCompetencia);
    List<Factor> buscar(String competencia, String nombre);
}
