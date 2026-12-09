package com.capitalhumano.backend.dto;

/** DTO CandidatoCuestionarioDTO (capa de transferencia). */
public class CandidatoCuestionarioDTO {

    private Long idCuestionario;
    private String nombreCompleto;
    private String tipoDocumento;
    private String nroDocumento;
    private String claveAcceso;
    private String estado;
    private Integer bloquesTotales;
    private Integer bloquesCompletados;

    public CandidatoCuestionarioDTO() {
    }

    public Long getIdCuestionario() { return idCuestionario; }
    public void setIdCuestionario(Long idCuestionario) { this.idCuestionario = idCuestionario; }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }

    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNroDocumento() { return nroDocumento; }
    public void setNroDocumento(String nroDocumento) { this.nroDocumento = nroDocumento; }

    public String getClaveAcceso() { return claveAcceso; }
    public void setClaveAcceso(String claveAcceso) { this.claveAcceso = claveAcceso; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public Integer getBloquesTotales() { return bloquesTotales; }
    public void setBloquesTotales(Integer bloquesTotales) { this.bloquesTotales = bloquesTotales; }

    public Integer getBloquesCompletados() { return bloquesCompletados; }
    public void setBloquesCompletados(Integer bloquesCompletados) { this.bloquesCompletados = bloquesCompletados; }

}
