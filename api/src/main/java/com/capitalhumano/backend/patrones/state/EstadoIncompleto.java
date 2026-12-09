package com.capitalhumano.backend.patrones.state;

/** Cuestionario iniciado que vencio sin completarse (estado terminal). */
public class EstadoIncompleto extends EstadoCuestionarioState {

    @Override
    public String getCodigo() {
        return "INCOMPLETO";
    }
}
