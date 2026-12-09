package com.capitalhumano.backend.dto;

import java.util.List;

/** DTO ParametrosReporteDTO (capa de transferencia). */
public class ParametrosReporteDTO {

    private String codigoPuesto;
    private List<Long> idsEvaluaciones;
    private String formato;

    public ParametrosReporteDTO() {
    }

    public String getCodigoPuesto() { return codigoPuesto; }
    public void setCodigoPuesto(String codigoPuesto) { this.codigoPuesto = codigoPuesto; }

    public List<Long> getIdsEvaluaciones() { return idsEvaluaciones; }
    public void setIdsEvaluaciones(List<Long> idsEvaluaciones) { this.idsEvaluaciones = idsEvaluaciones; }

    public String getFormato() { return formato; }
    public void setFormato(String formato) { this.formato = formato; }

}
