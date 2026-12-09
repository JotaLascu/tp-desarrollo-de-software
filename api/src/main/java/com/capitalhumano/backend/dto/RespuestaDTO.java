package com.capitalhumano.backend.dto;

/** DTO RespuestaDTO (capa de transferencia). */
public class RespuestaDTO {

    private Long idPreguntaSeleccionada;
    private Long idOpcion;

    public RespuestaDTO() {
    }

    public Long getIdPreguntaSeleccionada() { return idPreguntaSeleccionada; }
    public void setIdPreguntaSeleccionada(Long idPreguntaSeleccionada) { this.idPreguntaSeleccionada = idPreguntaSeleccionada; }

    public Long getIdOpcion() { return idOpcion; }
    public void setIdOpcion(Long idOpcion) { this.idOpcion = idOpcion; }

}
