package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** DTO PreguntaBloqueDTO (capa de transferencia). */
public class PreguntaBloqueDTO {

    private Long idPreguntaSeleccionada;
    private Integer orden;
    private String enunciado;
    private List<ItemOpcionDTO> opciones = new ArrayList<>();
    private Long idOpcionElegida;

    public PreguntaBloqueDTO() {
    }

    public Long getIdPreguntaSeleccionada() { return idPreguntaSeleccionada; }
    public void setIdPreguntaSeleccionada(Long idPreguntaSeleccionada) { this.idPreguntaSeleccionada = idPreguntaSeleccionada; }

    public Integer getOrden() { return orden; }
    public void setOrden(Integer orden) { this.orden = orden; }

    public String getEnunciado() { return enunciado; }
    public void setEnunciado(String enunciado) { this.enunciado = enunciado; }

    public List<ItemOpcionDTO> getOpciones() { return opciones; }
    public void setOpciones(List<ItemOpcionDTO> opciones) { this.opciones = opciones; }

    public Long getIdOpcionElegida() { return idOpcionElegida; }
    public void setIdOpcionElegida(Long idOpcionElegida) { this.idOpcionElegida = idOpcionElegida; }

}
