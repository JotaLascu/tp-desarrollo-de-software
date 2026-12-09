package com.capitalhumano.backend.entidades;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "resultado")
public class Resultado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado")
    private Long idResultado;

    @Column(name = "fecha_calculo", nullable = false)
    private LocalDateTime fechaCalculo = LocalDateTime.now();

    @Column(name = "puntaje_total", nullable = false)
    private Double puntajeTotal = 0.0;

    @OneToOne
    @JoinColumn(name = "id_cuestionario", nullable = false, unique = true)
    private Cuestionario cuestionario;

    @OneToMany(mappedBy = "resultado", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<>();

    public Resultado() {
    }

    public Resultado(Cuestionario cuestionario) {
        this.cuestionario = cuestionario;
        this.fechaCalculo = LocalDateTime.now();
        this.puntajeTotal = 0.0;
    }

    public Boolean evaluarAprobacion(Puesto puesto) {
        if (puesto == null || puesto.getCompetenciasRequeridas() == null
                || resultadosCompetencia == null || resultadosCompetencia.isEmpty()) {
            return false;
        }
        for (CompetenciaRequerida cr : puesto.getCompetenciasRequeridas()) {
            String codComp = cr.getCompetencia().getCodigo();
            Double minimo = cr.getPuntajeMinimo();
            ResultadoCompetencia rcEncontrado = resultadosCompetencia.stream()
                    .filter(rc -> rc.getCompetencia() != null && codComp.equals(rc.getCompetencia().getCodigo()))
                    .findFirst()
                    .orElse(null);
            if (rcEncontrado == null || rcEncontrado.getPuntajeObtenido() == null
                    || rcEncontrado.getPuntajeObtenido() < minimo) {
                return false;
            }
        }
        return true;
    }

    public Long getIdResultado() {
        return idResultado;
    }

    public void setIdResultado(Long idResultado) {
        this.idResultado = idResultado;
    }

    public LocalDateTime getFechaCalculo() {
        return fechaCalculo;
    }

    public void setFechaCalculo(LocalDateTime fechaCalculo) {
        this.fechaCalculo = fechaCalculo;
    }

    public Double getPuntajeTotal() {
        return puntajeTotal;
    }

    public void setPuntajeTotal(Double puntajeTotal) {
        this.puntajeTotal = puntajeTotal;
    }

    public Cuestionario getCuestionario() {
        return cuestionario;
    }

    public void setCuestionario(Cuestionario cuestionario) {
        this.cuestionario = cuestionario;
    }

    public List<ResultadoCompetencia> getResultadosCompetencia() {
        return resultadosCompetencia;
    }

    public void setResultadosCompetencia(List<ResultadoCompetencia> resultadosCompetencia) {
        this.resultadosCompetencia = resultadosCompetencia;
    }
}
