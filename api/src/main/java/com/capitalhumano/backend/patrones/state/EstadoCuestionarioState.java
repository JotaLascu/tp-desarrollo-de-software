package com.capitalhumano.backend.patrones.state;

import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/**
 * Patron STATE (comportamiento). Cada estado del {@link Cuestionario} define
 * que operaciones admite y a que estado transiciona. Por defecto toda operacion
 * es invalida; los estados concretos sobrescriben solo las que permiten.
 */
public abstract class EstadoCuestionarioState {

    /** Codigo persistido del estado (coincide con {@link EstadoCuestionario#name()}). */
    public abstract String getCodigo();

    public Boolean puedeIniciar() {
        return false;
    }

    public void iniciar(Cuestionario c) {
        rechazar("iniciar");
    }

    public void registrarRespuesta(Cuestionario c) {
        rechazar("registrar respuestas");
    }

    public void vencer(Cuestionario c) {
        rechazar("vencer");
    }

    public void finalizar(Cuestionario c) {
        rechazar("finalizar");
    }

    private void rechazar(String operacion) {
        throw new ReglaNegocioException("TRANSICION_INVALIDA",
                "No se puede " + operacion + " un cuestionario en estado " + getCodigo() + ".");
    }

    /** Factory: resuelve el estado concreto a partir del enum persistido. */
    public static EstadoCuestionarioState desde(EstadoCuestionario estado) {
        if (estado == null) {
            return new EstadoActivo();
        }
        switch (estado) {
            case ACTIVO:
                return new EstadoActivo();
            case EN_PROCESO:
                return new EstadoEnProceso();
            case COMPLETO:
                return new EstadoCompleto();
            case INCOMPLETO:
                return new EstadoIncompleto();
            case SIN_CONTESTAR:
                return new EstadoSinContestar();
            default:
                throw new IllegalStateException("Estado desconocido: " + estado);
        }
    }
}
