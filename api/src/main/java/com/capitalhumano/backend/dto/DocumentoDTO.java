package com.capitalhumano.backend.dto;

/** DTO DocumentoDTO (capa de transferencia). */
public class DocumentoDTO {

    private byte[] contenido;
    private String nombreArchivo;
    private String extension;
    private String contentType;

    public DocumentoDTO() {
    }

    public byte[] getContenido() { return contenido; }
    public void setContenido(byte[] contenido) { this.contenido = contenido; }

    public String getNombreArchivo() { return nombreArchivo; }
    public void setNombreArchivo(String nombreArchivo) { this.nombreArchivo = nombreArchivo; }

    public String getExtension() { return extension; }
    public void setExtension(String extension) { this.extension = extension; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

}
