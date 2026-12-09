package com.capitalhumano.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** DTO CredencialesDTO (capa de transferencia). */
public class CredencialesDTO {

    @NotBlank(message = "Debe ingresar el usuario.")
    private String usuario;
    @NotBlank(message = "Debe ingresar la contraseña.")
    private String clave;

    public CredencialesDTO() {
    }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

}
