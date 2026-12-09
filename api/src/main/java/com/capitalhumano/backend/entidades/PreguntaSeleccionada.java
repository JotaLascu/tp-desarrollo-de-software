package com.capitalhumano.backend.entidades;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "pregunta_seleccionada")
public class PreguntaSeleccionada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pregunta_seleccionada")
    private Long idPreguntaSeleccionada;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @ManyToOne
    @JoinColumn(name = "id_bloque", nullable = false)
    private BloqueCuestionario bloque;

    @ManyToOne
    @JoinColumn(name = "id_cuestionario", nullable = false)
    private Cuestionario cuestionario;

    @ManyToOne
    @JoinColumn(name = "id_pregunta", nullable = false)
    private Pregunta pregunta;

    @OneToOne(mappedBy = "preguntaSeleccionada", cascade = CascadeType.ALL)
    private RespuestaCandidato respuesta;

    public PreguntaSeleccionada() {
    }

    public Long getIdPreguntaSeleccionada() {
        return idPreguntaSeleccionada;
    }

    public void setIdPreguntaSeleccionada(Long idPreguntaSeleccionada) {
        this.idPreguntaSeleccionada = idPreguntaSeleccionada;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public BloqueCuestionario getBloque() {
        return bloque;
    }

    public void setBloque(BloqueCuestionario bloque) {
        this.bloque = bloque;
    }

    public Cuestionario getCuestionario() {
        return cuestionario;
    }

    public void setCuestionario(Cuestionario cuestionario) {
        this.cuestionario = cuestionario;
    }

    public Pregunta getPregunta() {
        return pregunta;
    }

    public void setPregunta(Pregunta pregunta) {
        this.pregunta = pregunta;
    }

    public RespuestaCandidato getRespuesta() {
        return respuesta;
    }

    public void setRespuesta(RespuestaCandidato respuesta) {
        this.respuesta = respuesta;
    }
}
