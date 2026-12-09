package com.capitalhumano.backend.dto;

/** DTO CompetenciaRequeridaDTO (capa de transferencia). */
public class CompetenciaRequeridaDTO {

    private String codigoCompetencia;
    private String nombreCompetencia;
    private Double puntajeMinimo;

    public CompetenciaRequeridaDTO() {
    }

    public String getCodigoCompetencia() { return codigoCompetencia; }
    public void setCodigoCompetencia(String codigoCompetencia) { this.codigoCompetencia = codigoCompetencia; }

    public String getNombreCompetencia() { return nombreCompetencia; }
    public void setNombreCompetencia(String nombreCompetencia) { this.nombreCompetencia = nombreCompetencia; }

    public Double getPuntajeMinimo() { return puntajeMinimo; }
    public void setPuntajeMinimo(Double puntajeMinimo) { this.puntajeMinimo = puntajeMinimo; }

}
