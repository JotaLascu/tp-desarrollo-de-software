package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** DTO OrdenMeritoDTO (capa de transferencia). */
public class OrdenMeritoDTO {

    private String codigoPuesto;
    private String nombrePuesto;
    private String nombreEmpresa;
    private int totalEvaluados;
    private int totalAprobados;
    private List<OrdenMeritoItemDTO> ranking = new ArrayList<>();
    /** Cuestionarios no completos (activos, en proceso, incompletos, sin contestar), ordenados por estado. */
    private List<OrdenMeritoItemDTO> otros = new ArrayList<>();

    public OrdenMeritoDTO() {
    }

    public String getCodigoPuesto() { return codigoPuesto; }
    public void setCodigoPuesto(String codigoPuesto) { this.codigoPuesto = codigoPuesto; }

    public String getNombrePuesto() { return nombrePuesto; }
    public void setNombrePuesto(String nombrePuesto) { this.nombrePuesto = nombrePuesto; }

    public String getNombreEmpresa() { return nombreEmpresa; }
    public void setNombreEmpresa(String nombreEmpresa) { this.nombreEmpresa = nombreEmpresa; }

    public int getTotalEvaluados() { return totalEvaluados; }
    public void setTotalEvaluados(int totalEvaluados) { this.totalEvaluados = totalEvaluados; }

    public int getTotalAprobados() { return totalAprobados; }
    public void setTotalAprobados(int totalAprobados) { this.totalAprobados = totalAprobados; }

    public List<OrdenMeritoItemDTO> getOtros() { return otros; }
    public void setOtros(List<OrdenMeritoItemDTO> otros) { this.otros = otros; }

    public List<OrdenMeritoItemDTO> getRanking() { return ranking; }
    public void setRanking(List<OrdenMeritoItemDTO> ranking) { this.ranking = ranking; }

}
