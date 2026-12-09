package com.capitalhumano.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** Clave de acceso de un cuestionario (se envia en el cuerpo para no exponerla en la URL). */
public class ClaveAccesoDTO {

    @NotBlank(message = "Debe ingresar la clave de acceso.")
    private String claveAcceso;

    public ClaveAccesoDTO() {
    }

    public String getClaveAcceso() { return claveAcceso; }
    public void setClaveAcceso(String claveAcceso) { this.claveAcceso = claveAcceso; }
}
