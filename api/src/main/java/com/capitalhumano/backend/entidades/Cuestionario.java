package com.capitalhumano.backend.entidades;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.capitalhumano.backend.patrones.state.EstadoCuestionarioState;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "cuestionario")
public class Cuestionario {

    private static final String CARACTERES_CLAVE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int LONGITUD_CLAVE = 8;
    private static final int MAX_ACCESOS_DEFAULT = 3;
    private static final int DIAS_MAX_ACTIVO_DEFAULT = 7;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cuestionario")
    private Long idCuestionario;

    @Column(name = "clave_acceso", nullable = false, unique = true, length = 8)
    private String claveAcceso;

    @Column(name = "fecha_inicio")
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    @Column(name = "tiempo_maximo")
    private Integer tiempoMaximo;

    @Column(name = "cantidad_accesos", nullable = false)
    private Integer cantidadAccesos = 0;

    @Column(name = "ultimo_ingreso")
    private LocalDateTime ultimoIngreso;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoCuestionario estado = EstadoCuestionario.ACTIVO;

    @Column(name = "fecha_estado", nullable = false)
    private LocalDateTime fechaEstado = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "id_evaluacion", nullable = false)
    private Evaluacion evaluacion;

    @ManyToOne
    @JoinColumn(name = "nro_candidato", nullable = false)
    private Candidato candidato;

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero ASC")
    private List<BloqueCuestionario> bloques = new ArrayList<>();

    @OneToOne(mappedBy = "cuestionario", cascade = CascadeType.ALL)
    private Resultado resultado;

    public Cuestionario() {
    }

    public Cuestionario(Candidato candidato, Evaluacion evaluacion) {
        this.candidato = candidato;
        this.evaluacion = evaluacion;
        this.estado = EstadoCuestionario.ACTIVO;
        this.fechaEstado = LocalDateTime.now();
        this.cantidadAccesos = 0;
        this.tiempoMaximo = 60;
        this.claveAcceso = generarClaveAcceso();
    }

    private String generarClaveAcceso() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(LONGITUD_CLAVE);
        for (int i = 0; i < LONGITUD_CLAVE; i++) {
            sb.append(CARACTERES_CLAVE.charAt(random.nextInt(CARACTERES_CLAVE.length())));
        }
        return sb.toString();
    }

    /** Vencido por tiempo o por haber superado el limite de accesos. */
    public Boolean estaVencido() {
        return superoLimiteAccesos() || estaVencidoPorTiempo();
    }

    /** true si ya se usaron todos los accesos permitidos. */
    public Boolean superoLimiteAccesos() {
        return cantidadAccesos != null && cantidadAccesos >= MAX_ACCESOS_DEFAULT;
    }

    /**
     * Vencimiento temporal: EN_PROCESO supera el tiempo maximo desde el inicio; ACTIVO supera los dias
     * maximos desde que fue generado.
     */
    public Boolean estaVencidoPorTiempo() {
        LocalDateTime ahora = LocalDateTime.now();
        if (estado == EstadoCuestionario.EN_PROCESO && fechaInicio != null && tiempoMaximo != null) {
            return Duration.between(fechaInicio, ahora).toMinutes() > tiempoMaximo;
        }
        if (estado == EstadoCuestionario.ACTIVO && fechaEstado != null) {
            return Duration.between(fechaEstado, ahora).toDays() > DIAS_MAX_ACTIVO_DEFAULT;
        }
        return false;
    }

    public void avanzarSiguienteBloque() {
        if (bloques == null) {
            return;
        }
        for (BloqueCuestionario bloque : bloques) {
            if (!Boolean.TRUE.equals(bloque.getCompletado())) {
                bloque.setCompletado(true);
                break;
            }
        }
    }

    public Double calcularPuntajeTotal() {
        if (resultado == null || resultado.getResultadosCompetencia() == null
                || resultado.getResultadosCompetencia().isEmpty()) {
            return 0.0;
        }
        double suma = 0.0;
        for (ResultadoCompetencia rc : resultado.getResultadosCompetencia()) {
            suma += rc.getPuntajeObtenido() != null ? rc.getPuntajeObtenido() : 0.0;
        }
        double promedio = suma / resultado.getResultadosCompetencia().size();
        resultado.setPuntajeTotal(promedio);
        return promedio;
    }

    // ------------------------------------------------------------------
    // Patron STATE: el comportamiento depende del estado actual.
    // El estado se persiste como enum (columna estado) y se resuelve a su
    // objeto de comportamiento mediante EstadoCuestionarioState.desde(...).
    // ------------------------------------------------------------------

    /** Objeto de comportamiento correspondiente al estado persistido. */
    public EstadoCuestionarioState getEstadoState() {
        return EstadoCuestionarioState.desde(estado);
    }

    /** Cambia el estado (usado por los estados concretos al transicionar). */
    public void cambiarEstado(EstadoCuestionarioState nuevo) {
        this.estado = EstadoCuestionario.valueOf(nuevo.getCodigo());
        this.fechaEstado = LocalDateTime.now();
    }

    /** ACTIVO -> EN_PROCESO. */
    public void iniciar() {
        getEstadoState().iniciar(this);
    }

    /** Registra una respuesta (solo valido EN_PROCESO). */
    public void registrarRespuesta() {
        getEstadoState().registrarRespuesta(this);
    }

    /** ACTIVO -> SIN_CONTESTAR, EN_PROCESO -> INCOMPLETO. */
    public void vencer() {
        getEstadoState().vencer(this);
    }

    /** EN_PROCESO -> COMPLETO. */
    public void finalizar() {
        getEstadoState().finalizar(this);
    }

    public Long getIdCuestionario() {
        return idCuestionario;
    }

    public void setIdCuestionario(Long idCuestionario) {
        this.idCuestionario = idCuestionario;
    }

    public String getClaveAcceso() {
        return claveAcceso;
    }

    public void setClaveAcceso(String claveAcceso) {
        this.claveAcceso = claveAcceso;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDateTime fechaFin) {
        this.fechaFin = fechaFin;
    }

    public Integer getTiempoMaximo() {
        return tiempoMaximo;
    }

    public void setTiempoMaximo(Integer tiempoMaximo) {
        this.tiempoMaximo = tiempoMaximo;
    }

    public Integer getCantidadAccesos() {
        return cantidadAccesos;
    }

    public void setCantidadAccesos(Integer cantidadAccesos) {
        this.cantidadAccesos = cantidadAccesos;
    }

    public LocalDateTime getUltimoIngreso() {
        return ultimoIngreso;
    }

    public void setUltimoIngreso(LocalDateTime ultimoIngreso) {
        this.ultimoIngreso = ultimoIngreso;
    }

    public EstadoCuestionario getEstado() {
        return estado;
    }

    public void setEstado(EstadoCuestionario estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaEstado() {
        return fechaEstado;
    }

    public void setFechaEstado(LocalDateTime fechaEstado) {
        this.fechaEstado = fechaEstado;
    }

    public Evaluacion getEvaluacion() {
        return evaluacion;
    }

    public void setEvaluacion(Evaluacion evaluacion) {
        this.evaluacion = evaluacion;
    }

    public Candidato getCandidato() {
        return candidato;
    }

    public void setCandidato(Candidato candidato) {
        this.candidato = candidato;
    }

    public List<BloqueCuestionario> getBloques() {
        return bloques;
    }

    public void setBloques(List<BloqueCuestionario> bloques) {
        this.bloques = bloques;
    }

    public Resultado getResultado() {
        return resultado;
    }

    public void setResultado(Resultado resultado) {
        this.resultado = resultado;
    }
}
