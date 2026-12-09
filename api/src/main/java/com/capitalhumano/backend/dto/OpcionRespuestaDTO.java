package com.capitalhumano.backend.dto;

import java.util.ArrayList;
import java.util.List;

/** DTO OpcionRespuestaDTO (capa de transferencia). */
public class OpcionRespuestaDTO {

    private Long idOpcionRespuesta;
    private String nombre;
    private String descripcion;
    private List<ItemOpcionDTO> opciones = new ArrayList<>();

    public OpcionRespuestaDTO() {
    }

    public Long getIdOpcionRespuesta() { return idOpcionRespuesta; }
    public void setIdOpcionRespuesta(Long idOpcionRespuesta) { this.idOpcionRespuesta = idOpcionRespuesta; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public List<ItemOpcionDTO> getOpciones() { return opciones; }
    public void setOpciones(List<ItemOpcionDTO> opciones) { this.opciones = opciones; }

}
