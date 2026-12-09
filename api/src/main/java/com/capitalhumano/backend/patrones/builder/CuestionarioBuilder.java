package com.capitalhumano.backend.patrones.builder;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import com.capitalhumano.backend.entidades.BloqueCuestionario;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.entidades.PreguntaSeleccionada;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/**
 * Patron BUILDER (creacional). Arma paso a paso un {@link Cuestionario} complejo: candidato, evaluacion,
 * tiempo maximo, bloques con preguntas en orden aleatorio y clave de acceso unica.
 */
public class CuestionarioBuilder {

    private static final String CARACTERES_CLAVE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int LONGITUD_CLAVE = 8;

    private final Random random;
    private Cuestionario cuestionario = new Cuestionario();
    private List<Pregunta> preguntasDisponibles = new ArrayList<>();

    public CuestionarioBuilder() {
        this(new SecureRandom());
    }

    /** Permite inyectar un generador (determinista en los tests). */
    public CuestionarioBuilder(Random random) {
        this.random = random;
        this.cuestionario.setEstado(EstadoCuestionario.ACTIVO);
        this.cuestionario.setCantidadAccesos(0);
    }

    public CuestionarioBuilder paraCandidato(Candidato c) {
        cuestionario.setCandidato(c);
        return this;
    }

    public CuestionarioBuilder paraEvaluacion(Evaluacion e) {
        cuestionario.setEvaluacion(e);
        return this;
    }

    public CuestionarioBuilder conTiempoMaximo(Integer minutos) {
        if (minutos == null || minutos <= 0) {
            throw new ReglaNegocioException("El tiempo máximo del cuestionario debe ser positivo.");
        }
        cuestionario.setTiempoMaximo(minutos);
        return this;
    }

    public CuestionarioBuilder conPreguntasDisponibles(List<Pregunta> preguntas) {
        this.preguntasDisponibles = preguntas == null ? new ArrayList<>() : new ArrayList<>(preguntas);
        return this;
    }

    /** Mezcla las preguntas y las reparte en bloques consecutivos de {@code preguntasPorBloque}. */
    public CuestionarioBuilder armarBloquesAleatorios(Integer preguntasPorBloque) {
        if (preguntasPorBloque == null || preguntasPorBloque <= 0) {
            throw new ReglaNegocioException("La cantidad de preguntas por bloque debe ser positiva.");
        }
        if (preguntasDisponibles.isEmpty()) {
            throw new ReglaNegocioException("No hay preguntas disponibles para armar el cuestionario.");
        }
        List<Pregunta> mezcladas = new ArrayList<>(preguntasDisponibles);
        Collections.shuffle(mezcladas, random);
        cuestionario.getBloques().clear();
        int numeroBloque = 1;
        for (int i = 0; i < mezcladas.size(); i += preguntasPorBloque) {
            BloqueCuestionario bloque = new BloqueCuestionario();
            bloque.setNumero(numeroBloque++);
            bloque.setCompletado(false);
            bloque.setCuestionario(cuestionario);
            int fin = Math.min(i + preguntasPorBloque, mezcladas.size());
            int orden = 1; // el orden es unico dentro de cada bloque (uq_preg_sel_bloque_orden)
            for (int j = i; j < fin; j++) {
                PreguntaSeleccionada ps = new PreguntaSeleccionada();
                ps.setOrden(orden++);
                ps.setBloque(bloque);
                ps.setCuestionario(cuestionario);
                ps.setPregunta(mezcladas.get(j));
                bloque.getPreguntasSeleccionadas().add(ps);
            }
            cuestionario.getBloques().add(bloque);
        }
        return this;
    }

    /** Genera una clave alfanumerica de 8 caracteres. */
    public CuestionarioBuilder generarClaveAcceso() {
        return generarClaveAcceso(clave -> false);
    }

    /** Genera una clave y reintenta mientras {@code yaExiste} indique que esta en uso. */
    public CuestionarioBuilder generarClaveAcceso(Predicate<String> yaExiste) {
        String clave;
        do {
            StringBuilder sb = new StringBuilder(LONGITUD_CLAVE);
            for (int i = 0; i < LONGITUD_CLAVE; i++) {
                sb.append(CARACTERES_CLAVE.charAt(random.nextInt(CARACTERES_CLAVE.length())));
            }
            clave = sb.toString();
        } while (yaExiste.test(clave));
        cuestionario.setClaveAcceso(clave);
        return this;
    }

    /** Entrega el cuestionario y reinicia el builder para un nuevo armado. */
    public Cuestionario build() {
        if (cuestionario.getCandidato() == null || cuestionario.getEvaluacion() == null) {
            throw new ReglaNegocioException("El cuestionario requiere un candidato y una evaluación.");
        }
        if (cuestionario.getClaveAcceso() == null) {
            throw new ReglaNegocioException("El cuestionario requiere una clave de acceso.");
        }
        Cuestionario resultado = cuestionario;
        this.cuestionario = new Cuestionario();
        this.cuestionario.setEstado(EstadoCuestionario.ACTIVO);
        this.cuestionario.setCantidadAccesos(0);
        this.preguntasDisponibles = new ArrayList<>();
        return resultado;
    }
}
