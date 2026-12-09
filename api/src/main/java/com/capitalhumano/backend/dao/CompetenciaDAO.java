package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.Competencia;

public interface CompetenciaDAO {
    void guardar(Competencia c);
    void actualizar(Competencia c);
    void desactivar(String codigo);
    Competencia buscarPorCodigo(String codigo);
    List<Competencia> buscarTodas();
    List<Competencia> buscar(String nombre);
    Boolean estaEnUso(String codigo);
}
