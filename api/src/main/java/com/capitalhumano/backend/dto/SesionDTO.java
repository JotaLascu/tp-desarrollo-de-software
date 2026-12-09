package com.capitalhumano.backend.dto;

import java.time.LocalDateTime;

/** DTO SesionDTO (capa de transferencia). */
public class SesionDTO {

    private String token;
    private String rol;
    private String usuario;
    private LocalDateTime expiraEn;

    public SesionDTO() {
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public LocalDateTime getExpiraEn() { return expiraEn; }
    public void setExpiraEn(LocalDateTime expiraEn) { this.expiraEn = expiraEn; }

}
