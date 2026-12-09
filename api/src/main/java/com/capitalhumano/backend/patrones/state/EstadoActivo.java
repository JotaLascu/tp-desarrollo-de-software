package com.capitalhumano.backend.patrones.state;

import java.time.LocalDateTime;

import com.capitalhumano.backend.entidades.Cuestionario;

/** Cuestionario generado que todavia no fue iniciado por el candidato. */
public class EstadoActivo extends EstadoCuestionarioState {

    @Override
    public String getCodigo() {
        return "ACTIVO";
    }

    @Override
    public Boolean puedeIniciar() {
        return true;
    }

    @Override
    public void iniciar(Cuestionario c) {
        c.setFechaInicio(LocalDateTime.now());
        c.cambiarEstado(new EstadoEnProceso());
    }

    @Override
    public void vencer(Cuestionario c) {
        c.cambiarEstado(new EstadoSinContestar());
    }
}
