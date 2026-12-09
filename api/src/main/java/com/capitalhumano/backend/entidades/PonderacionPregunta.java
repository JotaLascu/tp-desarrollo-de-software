package com.capitalhumano.backend.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "ponderacion_pregunta")
public class PonderacionPregunta {

    @EmbeddedId
    private PonderacionPreguntaId id = new PonderacionPreguntaId();

    @ManyToOne
    @MapsId("idPregunta")
    @JoinColumn(name = "id_pregunta", nullable = false)
    private Pregunta pregunta;

    @ManyToOne
    @MapsId("idItemOpcion")
    @JoinColumn(name = "id_item_opcion", nullable = false)
    private ItemOpcion itemOpcion;

    @Column(name = "ponderacion", nullable = false)
    private Double ponderacion;

    public PonderacionPregunta() {
    }

    public PonderacionPregunta(Pregunta pregunta, ItemOpcion itemOpcion, Double ponderacion) {
        this.pregunta = pregunta;
        this.itemOpcion = itemOpcion;
        this.ponderacion = ponderacion;
        this.id = new PonderacionPreguntaId(
                pregunta != null ? pregunta.getIdPregunta() : null,
                itemOpcion != null ? itemOpcion.getIdItemOpcion() : null
        );
    }

    public PonderacionPreguntaId getId() {
        return id;
    }

    public void setId(PonderacionPreguntaId id) {
        this.id = id;
    }

    public Pregunta getPregunta() {
        return pregunta;
    }

    public void setPregunta(Pregunta pregunta) {
        this.pregunta = pregunta;
        if (pregunta != null) {
            this.id.setIdPregunta(pregunta.getIdPregunta());
        }
    }

    public ItemOpcion getItemOpcion() {
        return itemOpcion;
    }

    public void setItemOpcion(ItemOpcion itemOpcion) {
        this.itemOpcion = itemOpcion;
        if (itemOpcion != null) {
            this.id.setIdItemOpcion(itemOpcion.getIdItemOpcion());
        }
    }

    public Double getPonderacion() {
        return ponderacion;
    }

    public void setPonderacion(Double ponderacion) {
        this.ponderacion = ponderacion;
    }
}
