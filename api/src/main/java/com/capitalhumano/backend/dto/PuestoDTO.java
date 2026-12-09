package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** DTO PuestoDTO (capa de transferencia). */
public class PuestoDTO {

    private String codigo;
    private String nombre;
    private String descripcion;
    private String empresa;
    private Boolean activo;
    private List<CompetenciaRequeridaDTO> caracteristicas = new ArrayList<>();

    public PuestoDTO() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getEmpresa() { return empresa; }
    public void setEmpresa(String empresa) { this.empresa = empresa; }

    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }

    public List<CompetenciaRequeridaDTO> getCaracteristicas() { return caracteristicas; }
    public void setCaracteristicas(List<CompetenciaRequeridaDTO> caracteristicas) { this.caracteristicas = caracteristicas; }

}
