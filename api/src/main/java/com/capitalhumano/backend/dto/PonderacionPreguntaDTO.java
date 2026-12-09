package com.capitalhumano.backend.dto;

/** DTO PonderacionPreguntaDTO (capa de transferencia). */
public class PonderacionPreguntaDTO {

    private Long idOpcion;
    private Double ponderacion;

    public PonderacionPreguntaDTO() {
    }

    public Long getIdOpcion() { return idOpcion; }
    public void setIdOpcion(Long idOpcion) { this.idOpcion = idOpcion; }

    public Double getPonderacion() { return ponderacion; }
    public void setPonderacion(Double ponderacion) { this.ponderacion = ponderacion; }

}
