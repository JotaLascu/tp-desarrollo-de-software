package com.capitalhumano.backend.infraestructura;

import java.util.List;

import org.springframework.stereotype.Service;

import com.capitalhumano.backend.dto.PreguntaDTO;
import com.capitalhumano.backend.gestores.InterfazGenConIA;

/**
 * Servicio de IA simulado (CU033, opcional). Punto de integracion con una API
 * externa de generacion de preguntas.
 */
@Service
public class ServicioIA implements InterfazGenConIA {

    private Long id = 1L;
    private String nombreIA = "MockIA";

    private void conectarAPI() {
        // Punto de integracion con la API externa de IA.
    }

    private Boolean autenticarServicio() {
        return true;
    }

    @Override
    public PreguntaDTO generarPregunta(String competencia, String factor, String descripcion, List<String> opciones) {
        conectarAPI();
        if (!Boolean.TRUE.equals(autenticarServicio())) {
            throw new IllegalStateException(
                    "Ocurrió un error al comunicarse con el servicio de IA. Intente nuevamente más tarde");
        }
        PreguntaDTO dto = new PreguntaDTO();
        dto.setNombre(("PREG_IA_" + factor).toUpperCase());
        dto.setEnunciado(("Pregunta generada por IA para " + competencia + " - " + factor).toUpperCase());
        dto.setDescripcion(descripcion != null && !descripcion.isBlank()
                ? descripcion.toUpperCase()
                : "GENERADA AUTOMATICAMENTE POR SERVICIO DE IA");
        dto.setCodigoFactor(factor);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombreIA() {
        return nombreIA;
    }

    public void setNombreIA(String nombreIA) {
        this.nombreIA = nombreIA;
    }
}
