package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.Puesto;

public interface PuestoDAO {
    void guardar(Puesto p);
    void actualizar(Puesto p);
    void eliminar(String codigo);
    Puesto buscarPorCodigo(String codigo);
    List<Puesto> buscar(String codigo, String nombre, String empresa);
    Boolean tieneEvaluacionesAsociadas(String codigo);
}
