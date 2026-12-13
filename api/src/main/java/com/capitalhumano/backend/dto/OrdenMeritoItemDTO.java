package com.capitalhumano.backend.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** DTO OrdenMeritoItemDTO (capa de transferencia). */
public class OrdenMeritoItemDTO {

    private int posicion;
    private Integer nroCandidato;
    private String apellido;
    private String nombre;
    private String tipoDocumento;
    private String nroDocumento;
    private String email;
    private Double puntajeTotal;
    private Boolean aprobado;
    private String estadoCuestionario;
    private LocalDateTime fechaCalculo;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private LocalDateTime ultimoIngreso;
    private Integer cantidadAccesos;
    private List<CompetenciaPuntajeDTO> detalleCompetencias = new ArrayList<>();

    public OrdenMeritoItemDTO() {
    }

    public int getPosicion() { return posicion; }
    public void setPosicion(int posicion) { this.posicion = posicion; }

    public Integer getNroCandidato() { return nroCandidato; }
    public void setNroCandidato(Integer nroCandidato) { this.nroCandidato = nroCandidato; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNroDocumento() { return nroDocumento; }
    public void setNroDocumento(String nroDocumento) { this.nroDocumento = nroDocumento; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Double getPuntajeTotal() { return puntajeTotal; }
    public void setPuntajeTotal(Double puntajeTotal) { this.puntajeTotal = puntajeTotal; }

    public Boolean getAprobado() { return aprobado; }
    public void setAprobado(Boolean aprobado) { this.aprobado = aprobado; }

    public String getEstadoCuestionario() { return estadoCuestionario; }
    public void setEstadoCuestionario(String estadoCuestionario) { this.estadoCuestionario = estadoCuestionario; }

    public LocalDateTime getFechaCalculo() { return fechaCalculo; }
    public void setFechaCalculo(LocalDateTime fechaCalculo) { this.fechaCalculo = fechaCalculo; }

    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDateTime getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDateTime fechaFin) { this.fechaFin = fechaFin; }

    public LocalDateTime getUltimoIngreso() { return ultimoIngreso; }
    public void setUltimoIngreso(LocalDateTime ultimoIngreso) { this.ultimoIngreso = ultimoIngreso; }

    public Integer getCantidadAccesos() { return cantidadAccesos; }
    public void setCantidadAccesos(Integer cantidadAccesos) { this.cantidadAccesos = cantidadAccesos; }

    public List<CompetenciaPuntajeDTO> getDetalleCompetencias() { return detalleCompetencias; }
    public void setDetalleCompetencias(List<CompetenciaPuntajeDTO> detalleCompetencias) { this.detalleCompetencias = detalleCompetencias; }

}
