package com.capitalhumano.backend.entidades;

import java.io.Serializable;
import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class PonderacionPreguntaId implements Serializable {

    @Column(name = "id_pregunta")
    private Long idPregunta;

    @Column(name = "id_item_opcion")
    private Long idItemOpcion;

    public PonderacionPreguntaId() {
    }

    public PonderacionPreguntaId(Long idPregunta, Long idItemOpcion) {
        this.idPregunta = idPregunta;
        this.idItemOpcion = idItemOpcion;
    }

    public Long getIdPregunta() {
        return idPregunta;
    }

    public void setIdPregunta(Long idPregunta) {
        this.idPregunta = idPregunta;
    }

    public Long getIdItemOpcion() {
        return idItemOpcion;
    }

    public void setIdItemOpcion(Long idItemOpcion) {
        this.idItemOpcion = idItemOpcion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PonderacionPreguntaId that)) return false;
        return Objects.equals(idPregunta, that.idPregunta)
                && Objects.equals(idItemOpcion, that.idItemOpcion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPregunta, idItemOpcion);
    }
}
