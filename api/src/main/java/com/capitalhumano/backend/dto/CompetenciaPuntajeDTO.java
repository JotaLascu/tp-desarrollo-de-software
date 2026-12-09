package com.capitalhumano.backend.dto;

/** DTO CompetenciaPuntajeDTO (capa de transferencia). */
public class CompetenciaPuntajeDTO {

    private String codigo;
    private String nombre;
    private Double puntaje;
    private Double puntajeMinimo;

    public CompetenciaPuntajeDTO() {
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Double getPuntaje() { return puntaje; }
    public void setPuntaje(Double puntaje) { this.puntaje = puntaje; }

    public Double getPuntajeMinimo() { return puntajeMinimo; }
    public void setPuntajeMinimo(Double puntajeMinimo) { this.puntajeMinimo = puntajeMinimo; }

}
