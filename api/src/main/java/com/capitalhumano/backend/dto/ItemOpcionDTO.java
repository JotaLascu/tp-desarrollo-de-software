package com.capitalhumano.backend.dto;

/** DTO ItemOpcionDTO (capa de transferencia). */
public class ItemOpcionDTO {

    private Long idOpcion;
    private String descripcion;
    private Integer orden;

    public ItemOpcionDTO() {
    }

    public Long getIdOpcion() { return idOpcion; }
    public void setIdOpcion(Long idOpcion) { this.idOpcion = idOpcion; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) { this.orden = orden; }

}
