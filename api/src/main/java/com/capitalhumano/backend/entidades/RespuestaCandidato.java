package com.capitalhumano.backend.entidades;

import java.time.LocalDateTime;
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
@Table(name = "respuesta_candidato")
public class RespuestaCandidato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_respuesta")
    private Long idRespuesta;

    @Column(name = "fecha_respuesta", nullable = false)
    private LocalDateTime fechaRespuesta = LocalDateTime.now();

    @OneToOne
    @JoinColumn(name = "id_pregunta_seleccionada", nullable = false, unique = true)
    private PreguntaSeleccionada preguntaSeleccionada;

    @ManyToOne
    @JoinColumn(name = "id_item_opcion", nullable = false)
    private ItemOpcion itemOpcion;

    public RespuestaCandidato() {
    }

    public Long getIdRespuesta() {
        return idRespuesta;
    }

    public void setIdRespuesta(Long idRespuesta) {
        this.idRespuesta = idRespuesta;
    }

    public LocalDateTime getFechaRespuesta() {
        return fechaRespuesta;
    }

    public void setFechaRespuesta(LocalDateTime fechaRespuesta) {
        this.fechaRespuesta = fechaRespuesta;
    }

    public PreguntaSeleccionada getPreguntaSeleccionada() {
        return preguntaSeleccionada;
    }

    public void setPreguntaSeleccionada(PreguntaSeleccionada preguntaSeleccionada) {
        this.preguntaSeleccionada = preguntaSeleccionada;
    }

    public ItemOpcion getItemOpcion() {
        return itemOpcion;
    }

    public void setItemOpcion(ItemOpcion itemOpcion) {
        this.itemOpcion = itemOpcion;
    }
}
