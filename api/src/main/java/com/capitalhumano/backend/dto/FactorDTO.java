package com.capitalhumano.backend.dto;

/** DTO FactorDTO (capa de transferencia). */
public class FactorDTO {

    private String codigo;
    private String nombre;
    private String descripcion;
    private Integer numeroOrden;
    private Boolean activo;
    private String codigoCompetencia;

    public FactorDTO() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Integer getNumeroOrden() { return numeroOrden; }
    public void setNumeroOrden(Integer numeroOrden) { this.numeroOrden = numeroOrden; }

    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }

    public String getCodigoCompetencia() { return codigoCompetencia; }
    public void setCodigoCompetencia(String codigoCompetencia) { this.codigoCompetencia = codigoCompetencia; }

}
