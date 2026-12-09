package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.OpcionRespuesta;

public interface OpcionRespuestaDAO {
    void guardar(OpcionRespuesta c);
    void actualizar(OpcionRespuesta c);
    void eliminar(Long idOpcionRespuesta);
    OpcionRespuesta buscarPorId(Long idOpcionRespuesta);
    List<OpcionRespuesta> buscar(String nombre);
    Boolean estaEnUso(Long idOpcionRespuesta);
}
