package com.capitalhumano.backend.patrones.state;

import java.time.LocalDateTime;

import com.capitalhumano.backend.entidades.Cuestionario;

/** Cuestionario iniciado y en curso. */
public class EstadoEnProceso extends EstadoCuestionarioState {

    @Override
    public String getCodigo() {
        return "EN_PROCESO";
    }

    @Override
    public void registrarRespuesta(Cuestionario c) {
        // Admitido: no cambia de estado.
    }

    @Override
    public void vencer(Cuestionario c) {
        c.setFechaFin(LocalDateTime.now());
        c.cambiarEstado(new EstadoIncompleto());
    }

    @Override
    public void finalizar(Cuestionario c) {
        c.setFechaFin(LocalDateTime.now());
        c.cambiarEstado(new EstadoCompleto());
    }
}
