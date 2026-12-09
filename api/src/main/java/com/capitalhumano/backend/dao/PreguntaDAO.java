package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.Pregunta;

public interface PreguntaDAO {
    void guardar(Pregunta p);
    void actualizar(Pregunta p);
    void desactivar(Long idPregunta);
    Pregunta buscarPorId(Long idPregunta);
    List<Pregunta> buscarPorFactor(String codigoFactor);
    List<Pregunta> buscar(String competencia, String factor, String nombre);
}
