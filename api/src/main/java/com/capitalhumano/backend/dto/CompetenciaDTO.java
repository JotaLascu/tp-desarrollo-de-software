package com.capitalhumano.backend.dto;

/** DTO CompetenciaDTO (capa de transferencia). */
public class CompetenciaDTO {

    private String codigo;
    private String nombre;
    private String descripcion;
    private Boolean activo;
    private String tipoCompetencia;
    private String tecnologia;
    private String comportamiento;

    public CompetenciaDTO() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }

    public String getTipoCompetencia() { return tipoCompetencia; }
    public void setTipoCompetencia(String tipoCompetencia) { this.tipoCompetencia = tipoCompetencia; }

    public String getTecnologia() { return tecnologia; }
    public void setTecnologia(String tecnologia) { this.tecnologia = tecnologia; }

    public String getComportamiento() { return comportamiento; }
    public void setComportamiento(String comportamiento) { this.comportamiento = comportamiento; }

}
