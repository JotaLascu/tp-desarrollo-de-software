package com.capitalhumano.backend.entidades;

import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "resultado_factor")
public class ResultadoFactor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_factor")
    private Long idResultadoFactor;

    @Column(name = "puntaje_obtenido", nullable = false)
    private Double puntajeObtenido = 0.0;

    @ManyToOne
    @JoinColumn(name = "id_resultado_competencia", nullable = false)
    private ResultadoCompetencia resultadoCompetencia;

    @ManyToOne
    @JoinColumn(name = "codigo_factor", nullable = false)
    private Factor factor;

    public ResultadoFactor() {
    }

    public void calcularPuntaje(List<RespuestaCandidato> respuestas) {
        if (respuestas == null || respuestas.isEmpty()) {
            this.puntajeObtenido = 0.0;
            return;
        }
        double sumaPonderaciones = 0.0;
        for (RespuestaCandidato resp : respuestas) {
            if (resp.getPreguntaSeleccionada() == null
                    || resp.getPreguntaSeleccionada().getPregunta() == null
                    || resp.getItemOpcion() == null) {
                continue;
            }
            Pregunta preg = resp.getPreguntaSeleccionada().getPregunta();
            Long idItemElegido = resp.getItemOpcion().getIdItemOpcion();
            if (preg.getPonderaciones() != null) {
                for (PonderacionPregunta pp : preg.getPonderaciones()) {
                    if (pp.getItemOpcion() != null
                            && idItemElegido.equals(pp.getItemOpcion().getIdItemOpcion())
                            && pp.getPonderacion() != null) {
                        sumaPonderaciones += pp.getPonderacion();
                        break;
                    }
                }
            }
        }
        this.puntajeObtenido = sumaPonderaciones / 2.0;
    }

    public Long getIdResultadoFactor() {
        return idResultadoFactor;
    }

    public void setIdResultadoFactor(Long idResultadoFactor) {
        this.idResultadoFactor = idResultadoFactor;
    }

    public Double getPuntajeObtenido() {
        return puntajeObtenido;
    }

    public void setPuntajeObtenido(Double puntajeObtenido) {
        this.puntajeObtenido = puntajeObtenido;
    }

    public ResultadoCompetencia getResultadoCompetencia() {
        return resultadoCompetencia;
    }

    public void setResultadoCompetencia(ResultadoCompetencia resultadoCompetencia) {
        this.resultadoCompetencia = resultadoCompetencia;
    }

    public Factor getFactor() {
        return factor;
    }

    public void setFactor(Factor factor) {
        this.factor = factor;
    }
}
