package com.capitalhumano.backend.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/** Solicitud de generacion de evaluaciones (CU25). */
public class SolicitudEvaluacionDTO {

    @NotEmpty(message = "Debe seleccionar al menos un candidato.")
    private List<String> nrosCandidatos;

    @NotBlank(message = "Debe seleccionar un puesto.")
    private String codigoPuesto;

    @NotBlank(message = "Falta el consultor que genera la evaluación.")
    private String idUsuarioConsultor;

    public SolicitudEvaluacionDTO() {
    }

    public List<String> getNrosCandidatos() { return nrosCandidatos; }
    public void setNrosCandidatos(List<String> nrosCandidatos) { this.nrosCandidatos = nrosCandidatos; }
    public String getCodigoPuesto() { return codigoPuesto; }
    public void setCodigoPuesto(String codigoPuesto) { this.codigoPuesto = codigoPuesto; }
    public String getIdUsuarioConsultor() { return idUsuarioConsultor; }
    public void setIdUsuarioConsultor(String idUsuarioConsultor) { this.idUsuarioConsultor = idUsuarioConsultor; }
}
