package com.capitalhumano.backend.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Payload estandar de respuesta. En caso de error lo arma el
 * {@code GlobalExceptionHandler}; los gestores nunca lo construyen directamente.
 */
public class ResultadoValidacionDTO {

    private Boolean exitoso;
    private String codigo;
    private String mensaje;
    private List<String> detalles = new ArrayList<>();
    private Integer status;
    private LocalDateTime timestamp;

    public ResultadoValidacionDTO() {
    }

    /** Respuesta exitosa (sin detalles). */
    public static ResultadoValidacionDTO ok() {
        ResultadoValidacionDTO dto = new ResultadoValidacionDTO();
        dto.exitoso = true;
        dto.codigo = "OK";
        dto.mensaje = "Operaci\u00f3n realizada correctamente";
        dto.status = 200;
        dto.timestamp = LocalDateTime.now();
        return dto;
    }

    /** Respuesta de error con codigo de negocio, mensaje, detalles y estado HTTP. */
    public static ResultadoValidacionDTO error(String codigo, String mensaje, List<String> detalles, Integer status) {
        ResultadoValidacionDTO dto = new ResultadoValidacionDTO();
        dto.exitoso = false;
        dto.codigo = codigo;
        dto.mensaje = mensaje;
        dto.detalles = detalles == null ? new ArrayList<>() : new ArrayList<>(detalles);
        dto.status = status;
        dto.timestamp = LocalDateTime.now();
        return dto;
    }

    public Boolean getExitoso() { return exitoso; }
    public void setExitoso(Boolean exitoso) { this.exitoso = exitoso; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public List<String> getDetalles() { return detalles; }
    public void setDetalles(List<String> detalles) { this.detalles = detalles; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
