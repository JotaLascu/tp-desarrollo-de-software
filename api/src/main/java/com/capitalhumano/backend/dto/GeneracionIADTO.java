package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** Datos de entrada para generar una pregunta con IA (CU33). */
public class GeneracionIADTO {

    private String competencia;
    private String factor;
    private String descripcion;
    private List<String> opciones = new ArrayList<>();

    public GeneracionIADTO() {
    }

    public String getCompetencia() { return competencia; }
    public void setCompetencia(String competencia) { this.competencia = competencia; }
    public String getFactor() { return factor; }
    public void setFactor(String factor) { this.factor = factor; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public List<String> getOpciones() { return opciones; }
    public void setOpciones(List<String> opciones) { this.opciones = opciones; }
}
