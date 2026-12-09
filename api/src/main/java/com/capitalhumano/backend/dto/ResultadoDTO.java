package com.capitalhumano.backend.dto;

/** DTO ResultadoDTO (capa de transferencia). */
public class ResultadoDTO {

    private Long idResultado;
    private Double puntajeTotal;
    private Boolean aprobado;

    public ResultadoDTO() {
    }

    public Long getIdResultado() { return idResultado; }
    public void setIdResultado(Long idResultado) { this.idResultado = idResultado; }

    public Double getPuntajeTotal() { return puntajeTotal; }
    public void setPuntajeTotal(Double puntajeTotal) { this.puntajeTotal = puntajeTotal; }

    public Boolean getAprobado() { return aprobado; }
    public void setAprobado(Boolean aprobado) { this.aprobado = aprobado; }

}
