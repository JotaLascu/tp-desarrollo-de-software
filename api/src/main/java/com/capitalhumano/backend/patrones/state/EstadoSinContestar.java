package com.capitalhumano.backend.patrones.state;

/** Cuestionario que vencio sin que el candidato lo iniciara (estado terminal). */
public class EstadoSinContestar extends EstadoCuestionarioState {

    @Override
    public String getCodigo() {
        return "SIN_CONTESTAR";
    }
}
