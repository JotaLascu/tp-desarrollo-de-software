package com.capitalhumano.backend.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** Competencia actitudinal: se asocia a un comportamiento observable. */
@Entity
@DiscriminatorValue("ACTITUDINAL")
public class CompetenciaActitudinal extends Competencia {

    @Column(name = "comportamiento", length = 255)
    private String comportamiento;

    public CompetenciaActitudinal() {
    }

    @Override
    public String getTipoCompetencia() {
        return "ACTITUDINAL";
    }

    public String getComportamiento() {
        return comportamiento;
    }

    public void setComportamiento(String comportamiento) {
        this.comportamiento = comportamiento;
    }
}
