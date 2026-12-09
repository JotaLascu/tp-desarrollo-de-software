package com.capitalhumano.backend.excepciones;

import java.util.List;

/** Credenciales invalidas o acceso no permitido (HTTP 401). */
public class AutenticacionException extends DominioException {

    private static final long serialVersionUID = 1L;

    public AutenticacionException(String mensaje) {
        super("NO_AUTENTICADO", mensaje);
    }

    public AutenticacionException(String mensaje, List<String> detalles) {
        super("NO_AUTENTICADO", mensaje, detalles);
    }

    public AutenticacionException(String codigo, String mensaje, List<String> detalles) {
        super(codigo, mensaje, detalles);
    }
}
