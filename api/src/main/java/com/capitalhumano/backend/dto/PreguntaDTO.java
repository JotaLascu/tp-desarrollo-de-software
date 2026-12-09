package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** DTO PreguntaDTO (capa de transferencia). */
public class PreguntaDTO {

    private Long idPregunta;
    private String enunciado;
    private String nombre;
    private String descripcion;
    private String codigoFactor;
    private Long idOpcionRespuesta;
    private Boolean activo;
    private List<PonderacionPreguntaDTO> ponderaciones = new ArrayList<>();

    public PreguntaDTO() {
    }

    public Long getIdPregunta() { return idPregunta; }
    public void setIdPregunta(Long idPregunta) { this.idPregunta = idPregunta; }

    public String getEnunciado() { return enunciado; }
    public void setEnunciado(String enunciado) { this.enunciado = enunciado; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getCodigoFactor() { return codigoFactor; }
    public void setCodigoFactor(String codigoFactor) { this.codigoFactor = codigoFactor; }

    public Long getIdOpcionRespuesta() { return idOpcionRespuesta; }
    public void setIdOpcionRespuesta(Long idOpcionRespuesta) { this.idOpcionRespuesta = idOpcionRespuesta; }

    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }

    public List<PonderacionPreguntaDTO> getPonderaciones() { return ponderaciones; }
    public void setPonderaciones(List<PonderacionPreguntaDTO> ponderaciones) { this.ponderaciones = ponderaciones; }

}
