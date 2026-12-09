package com.capitalhumano.backend.excepciones;

import java.util.ArrayList;
import java.util.List;

/** Raiz de las excepciones de negocio. Es una RuntimeException para no ensuciar las firmas. */
public abstract class DominioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String codigo;
    private final transient List<String> detalles;

    protected DominioException(String codigo, String mensaje) {
        this(codigo, mensaje, new ArrayList<>());
    }

    protected DominioException(String codigo, String mensaje, List<String> detalles) {
        super(mensaje);
        this.codigo = codigo;
        this.detalles = detalles == null ? new ArrayList<>() : new ArrayList<>(detalles);
    }

    public String getCodigo() {
        return codigo;
    }

    public List<String> getDetalles() {
        return detalles;
    }
}
