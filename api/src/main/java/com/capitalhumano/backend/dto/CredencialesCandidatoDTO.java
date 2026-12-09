package com.capitalhumano.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** DTO CredencialesCandidatoDTO (capa de transferencia). */
public class CredencialesCandidatoDTO {

    @NotBlank(message = "Debe seleccionar el tipo de documento.")
    private String tipoDocumento;
    @NotBlank(message = "Debe ingresar el número de documento.")
    private String nroDocumento;
    @NotBlank(message = "Debe ingresar la clave de acceso.")
    private String clave;

    public CredencialesCandidatoDTO() {
    }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNroDocumento() { return nroDocumento; }
    public void setNroDocumento(String nroDocumento) { this.nroDocumento = nroDocumento; }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

}
