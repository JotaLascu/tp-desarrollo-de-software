package com.capitalhumano.backend.excepciones;

import java.util.List;

/** Se viola una regla de negocio o falla una validacion de datos (HTTP 400). */
public class ReglaNegocioException extends DominioException {

    private static final long serialVersionUID = 1L;

    public ReglaNegocioException(String mensaje) {
        super("REGLA_NEGOCIO", mensaje);
    }

    public ReglaNegocioException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    public ReglaNegocioException(String mensaje, List<String> detalles) {
        super("REGLA_NEGOCIO", mensaje, detalles);
    }

    public ReglaNegocioException(String codigo, String mensaje, List<String> detalles) {
        super(codigo, mensaje, detalles);
    }
}
