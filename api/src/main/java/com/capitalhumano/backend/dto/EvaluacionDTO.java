package com.capitalhumano.backend.dto;

import java.time.LocalDateTime;

/** DTO EvaluacionDTO (capa de transferencia). */
public class EvaluacionDTO {

    private Long idEvaluacion;
    private String codigoPuesto;
    private LocalDateTime fechaCreacion;
    private Integer cantidadCuestionarios;

    public EvaluacionDTO() {
    }

    public Long getIdEvaluacion() { return idEvaluacion; }
    public void setIdEvaluacion(Long idEvaluacion) { this.idEvaluacion = idEvaluacion; }

    public String getCodigoPuesto() { return codigoPuesto; }
    public void setCodigoPuesto(String codigoPuesto) { this.codigoPuesto = codigoPuesto; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public Integer getCantidadCuestionarios() { return cantidadCuestionarios; }
    public void setCantidadCuestionarios(Integer cantidadCuestionarios) { this.cantidadCuestionarios = cantidadCuestionarios; }

}
