package com.capitalhumano.backend.dto;

/** DTO CandidatoGestionDTO (capa de transferencia). */
public class CandidatoGestionDTO {

    private String nroCandidato;
    private String apellido;
    private String nombre;
    private String tipoDocumento;
    private String nroDocumento;

    public CandidatoGestionDTO() {
    }

    public String getNroCandidato() { return nroCandidato; }
    public void setNroCandidato(String nroCandidato) { this.nroCandidato = nroCandidato; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNroDocumento() { return nroDocumento; }
    public void setNroDocumento(String nroDocumento) { this.nroDocumento = nroDocumento; }

}
