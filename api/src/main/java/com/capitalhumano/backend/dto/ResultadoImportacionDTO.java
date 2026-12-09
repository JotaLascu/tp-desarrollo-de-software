package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** DTO ResultadoImportacionDTO (capa de transferencia). */
public class ResultadoImportacionDTO {

    private int cantidadCreados;
    private int cantidadActualizados;
    private int cantidadEliminados;
    private List<String> filasRechazadas = new ArrayList<>();

    public ResultadoImportacionDTO() {
    }

    public int getCantidadCreados() { return cantidadCreados; }
    public void setCantidadCreados(int cantidadCreados) { this.cantidadCreados = cantidadCreados; }

    public int getCantidadActualizados() { return cantidadActualizados; }
    public void setCantidadActualizados(int cantidadActualizados) { this.cantidadActualizados = cantidadActualizados; }

    public int getCantidadEliminados() { return cantidadEliminados; }
    public void setCantidadEliminados(int cantidadEliminados) { this.cantidadEliminados = cantidadEliminados; }

    public List<String> getFilasRechazadas() { return filasRechazadas; }
    public void setFilasRechazadas(List<String> filasRechazadas) { this.filasRechazadas = filasRechazadas; }

}
