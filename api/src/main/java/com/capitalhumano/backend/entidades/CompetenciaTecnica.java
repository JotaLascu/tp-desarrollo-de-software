package com.capitalhumano.backend.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** Competencia tecnica: se asocia a una tecnologia concreta. */
@Entity
@DiscriminatorValue("TECNICA")
public class CompetenciaTecnica extends Competencia {

    @Column(name = "tecnologia", length = 150)
    private String tecnologia;

    public CompetenciaTecnica() {
    }

    @Override
    public String getTipoCompetencia() {
        return "TECNICA";
    }

    public String getTecnologia() {
        return tecnologia;
    }

    public void setTecnologia(String tecnologia) {
        this.tecnologia = tecnologia;
    }
}
