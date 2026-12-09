package com.capitalhumano.backend.entidades;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "resultado_competencia")
public class ResultadoCompetencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_competencia")
    private Long idResultadoCompetencia;

    @Column(name = "puntaje_obtenido", nullable = false)
    private Double puntajeObtenido = 0.0;

    @ManyToOne
    @JoinColumn(name = "id_resultado", nullable = false)
    private Resultado resultado;

    @ManyToOne
    @JoinColumn(name = "codigo_competencia", nullable = false)
    private Competencia competencia;

    @OneToMany(mappedBy = "resultadoCompetencia", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ResultadoFactor> resultadosFactor = new ArrayList<>();

    public ResultadoCompetencia() {
    }

    public void calcularPuntaje(List<ResultadoFactor> factores) {
        if (factores == null || factores.isEmpty()) {
            this.puntajeObtenido = 0.0;
            return;
        }
        double suma = 0.0;
        for (ResultadoFactor rf : factores) {
            suma += rf.getPuntajeObtenido() != null ? rf.getPuntajeObtenido() : 0.0;
        }
        this.puntajeObtenido = suma / factores.size();
    }

    public Long getIdResultadoCompetencia() {
        return idResultadoCompetencia;
    }

    public void setIdResultadoCompetencia(Long idResultadoCompetencia) {
        this.idResultadoCompetencia = idResultadoCompetencia;
    }

    public Double getPuntajeObtenido() {
        return puntajeObtenido;
    }

    public void setPuntajeObtenido(Double puntajeObtenido) {
        this.puntajeObtenido = puntajeObtenido;
    }

    public Resultado getResultado() {
        return resultado;
    }

    public void setResultado(Resultado resultado) {
        this.resultado = resultado;
    }

    public Competencia getCompetencia() {
        return competencia;
    }

    public void setCompetencia(Competencia competencia) {
        this.competencia = competencia;
    }

    public List<ResultadoFactor> getResultadosFactor() {
        return resultadosFactor;
    }

    public void setResultadosFactor(List<ResultadoFactor> resultadosFactor) {
        this.resultadosFactor = resultadosFactor;
    }
}
