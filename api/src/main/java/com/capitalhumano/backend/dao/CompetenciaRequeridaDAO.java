package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;

public interface CompetenciaRequeridaDAO {
    void guardar(CompetenciaRequerida cr);
    void actualizar(CompetenciaRequerida cr);
    void eliminar(String codigoPuesto, String codigoCompetencia);
    List<CompetenciaRequerida> buscarPorPuesto(String codigoPuesto);
}
