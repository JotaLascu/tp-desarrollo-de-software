package com.capitalhumano.backend.entidades;

import java.io.Serializable;
import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class CompetenciaRequeridaId implements Serializable {

    @Column(name = "codigo_puesto", length = 50)
    private String codigoPuesto;

    @Column(name = "codigo_competencia", length = 50)
    private String codigoCompetencia;

    public CompetenciaRequeridaId() {
    }

    public CompetenciaRequeridaId(String codigoPuesto, String codigoCompetencia) {
        this.codigoPuesto = codigoPuesto;
        this.codigoCompetencia = codigoCompetencia;
    }

    public String getCodigoPuesto() {
        return codigoPuesto;
    }

    public void setCodigoPuesto(String codigoPuesto) {
        this.codigoPuesto = codigoPuesto;
    }

    public String getCodigoCompetencia() {
        return codigoCompetencia;
    }

    public void setCodigoCompetencia(String codigoCompetencia) {
        this.codigoCompetencia = codigoCompetencia;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CompetenciaRequeridaId that)) return false;
        return Objects.equals(codigoPuesto, that.codigoPuesto)
                && Objects.equals(codigoCompetencia, that.codigoCompetencia);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoPuesto, codigoCompetencia);
    }
}
