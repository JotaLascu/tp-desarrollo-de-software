package com.capitalhumano.backend.patrones.state;

/** Cuestionario finalizado por el candidato (estado terminal). */
public class EstadoCompleto extends EstadoCuestionarioState {

    @Override
    public String getCodigo() {
        return "COMPLETO";
    }
}
