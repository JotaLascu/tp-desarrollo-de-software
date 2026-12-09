package com.capitalhumano.backend.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "puesto_competencia")
public class CompetenciaRequerida {

    @EmbeddedId
    private CompetenciaRequeridaId id = new CompetenciaRequeridaId();

    @ManyToOne
    @MapsId("codigoPuesto")
    @JoinColumn(name = "codigo_puesto", nullable = false)
    private Puesto puesto;

    @ManyToOne
    @MapsId("codigoCompetencia")
    @JoinColumn(name = "codigo_competencia", nullable = false)
    private Competencia competencia;

    @Column(name = "puntaje_minimo", nullable = false)
    private Double puntajeMinimo;

    public CompetenciaRequerida() {
    }

    public CompetenciaRequerida(Puesto puesto, Competencia competencia, Double puntajeMinimo) {
        this.puesto = puesto;
        this.competencia = competencia;
        this.puntajeMinimo = puntajeMinimo;
        this.id = new CompetenciaRequeridaId(
                puesto != null ? puesto.getCodigo() : null,
                competencia != null ? competencia.getCodigo() : null
        );
    }

    public CompetenciaRequeridaId getId() {
        return id;
    }

    public void setId(CompetenciaRequeridaId id) {
        this.id = id;
    }

    public Puesto getPuesto() {
        return puesto;
    }

    public void setPuesto(Puesto puesto) {
        this.puesto = puesto;
        if (puesto != null) {
            this.id.setCodigoPuesto(puesto.getCodigo());
        }
    }

    public Competencia getCompetencia() {
        return competencia;
    }

    public void setCompetencia(Competencia competencia) {
        this.competencia = competencia;
        if (competencia != null) {
            this.id.setCodigoCompetencia(competencia.getCodigo());
        }
    }

    public Double getPuntajeMinimo() {
        return puntajeMinimo;
    }

    public void setPuntajeMinimo(Double puntajeMinimo) {
        this.puntajeMinimo = puntajeMinimo;
    }
}
