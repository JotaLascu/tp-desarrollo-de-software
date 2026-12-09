package com.capitalhumano.backend.excepciones;

import java.util.List;

/** El recurso solicitado no existe (HTTP 404). */
public class RecursoNoEncontradoException extends DominioException {

    private static final long serialVersionUID = 1L;

    public RecursoNoEncontradoException(String mensaje) {
        super("NO_ENCONTRADO", mensaje);
    }

    public RecursoNoEncontradoException(String mensaje, List<String> detalles) {
        super("NO_ENCONTRADO", mensaje, detalles);
    }

    public RecursoNoEncontradoException(String codigo, String mensaje, List<String> detalles) {
        super(codigo, mensaje, detalles);
    }
}
