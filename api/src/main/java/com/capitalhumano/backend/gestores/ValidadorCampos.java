package com.capitalhumano.backend.gestores;

import java.util.List;

import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/** Utilidades de validacion compartidas por los gestores. */
final class ValidadorCampos {

    static final String MENSAJE_INVALIDO = "Los datos ingresados no son válidos.";

    private ValidadorCampos() {
    }

    static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    /** Agrega un error si el valor es nulo o en blanco. */
    static void requerido(List<String> errores, String valor, String campo) {
        if (vacio(valor)) {
            errores.add("Debe ingresar " + campo + ".");
        }
    }

    /** Agrega un error si el valor supera la longitud maxima. */
    static void maximo(List<String> errores, String valor, int max, String campo) {
        if (valor != null && valor.trim().length() > max) {
            errores.add(campo + " supera el máximo de " + max + " caracteres.");
        }
    }

    /** Lanza {@link ReglaNegocioException} con todos los errores acumulados, si hay alguno. */
    static void lanzarSiHayErrores(List<String> errores) {
        if (!errores.isEmpty()) {
            throw new ReglaNegocioException(MENSAJE_INVALIDO, errores);
        }
    }

    static String limpiar(String s) {
        return s == null ? null : s.trim();
    }
}
