package com.capitalhumano.backend.gestores;

import java.util.List;

import com.capitalhumano.backend.dto.PreguntaDTO;

/** Contrato del servicio externo de generacion de preguntas con IA (CU033). */
public interface InterfazGenConIA {

    PreguntaDTO generarPregunta(String competencia, String factor, String descripcion, List<String> opciones);
}
