package com.capitalhumano.backend.entidades;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "puesto")
public class Puesto {

    @Id
    @Column(name = "codigo", nullable = false, length = 50)
    private String codigo;

    @Column(name = "nombre", nullable = false, unique = true, length = 150)
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @ManyToOne
    @JoinColumn(name = "id_empresa", nullable = false)
    private Empresa empresa;

    @OneToMany(mappedBy = "puesto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CompetenciaRequerida> competenciasRequeridas = new ArrayList<>();

    public Puesto() {
    }

    public Boolean esEvaluable() {
        if (competenciasRequeridas == null || competenciasRequeridas.isEmpty()) {
            return false;
        }
        return obtenerCompetenciasNoEvaluables().isEmpty();
    }

    public List<Competencia> obtenerCompetenciasNoEvaluables() {
        List<Competencia> noEvaluables = new ArrayList<>();
        if (competenciasRequeridas == null) {
            return noEvaluables;
        }
        for (CompetenciaRequerida cr : competenciasRequeridas) {
            Competencia comp = cr.getCompetencia();
            if (comp == null || !Boolean.TRUE.equals(comp.getActivo())) {
                if (comp != null) {
                    noEvaluables.add(comp);
                }
                continue;
            }
            boolean tieneFactorEvaluable = false;
            if (comp.getFactores() != null) {
                for (Factor factor : comp.getFactores()) {
                    if (!Boolean.TRUE.equals(factor.getActivo())) {
                        continue;
                    }
                    long preguntasActivas = factor.getPreguntas() == null ? 0 : factor.getPreguntas().stream()
                            .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                            .count();
                    if (preguntasActivas >= 2) {
                        tieneFactorEvaluable = true;
                        break;
                    }
                }
            }
            if (!tieneFactorEvaluable) {
                noEvaluables.add(comp);
            }
        }
        return noEvaluables;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    public List<CompetenciaRequerida> getCompetenciasRequeridas() {
        return competenciasRequeridas;
    }

    public void setCompetenciasRequeridas(List<CompetenciaRequerida> competenciasRequeridas) {
        this.competenciasRequeridas = competenciasRequeridas;
    }
}
