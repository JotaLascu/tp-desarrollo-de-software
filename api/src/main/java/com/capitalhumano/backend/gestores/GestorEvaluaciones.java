package com.capitalhumano.backend.gestores;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.dao.ConsultorDAO;
import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dao.EvaluacionDAO;
import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.dto.CandidatoCuestionarioDTO;
import com.capitalhumano.backend.dto.EvaluacionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;
import com.capitalhumano.backend.entidades.Consultor;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.patrones.builder.CuestionarioBuilder;

/** CU25 - Evaluar candidatos: genera una evaluacion con un cuestionario (clave incluida) por candidato. */
@Service
@Transactional
public class GestorEvaluaciones {

    static final int PREGUNTAS_POR_FACTOR = 2;
    static final int PREGUNTAS_POR_BLOQUE = 3;
    static final int TIEMPO_MAXIMO_MINUTOS = 60;

    private final PuestoDAO puestoDAO;
    private final CandidatoDAO candidatoDAO;
    private final ConsultorDAO consultorDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final CuestionarioDAO cuestionarioDAO;

    public GestorEvaluaciones(PuestoDAO puestoDAO, CandidatoDAO candidatoDAO, ConsultorDAO consultorDAO,
            EvaluacionDAO evaluacionDAO, CuestionarioDAO cuestionarioDAO) {
        this.puestoDAO = puestoDAO;
        this.candidatoDAO = candidatoDAO;
        this.consultorDAO = consultorDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }

    public List<CandidatoCuestionarioDTO> generarEvaluaciones(List<String> nrosCandidatos, String codigoPuesto,
            String idUsuarioConsultor) {
        if (nrosCandidatos == null || nrosCandidatos.isEmpty()) {
            throw new ReglaNegocioException("Debe seleccionar al menos un candidato para evaluar.");
        }
        Puesto puesto = puestoDAO.buscarPorCodigo(codigoPuesto);
        if (puesto == null) {
            throw new RecursoNoEncontradoException("No existe el puesto con código " + codigoPuesto + ".");
        }
        validarPuestoEvaluable(puesto);
        Consultor consultor = consultorDAO.buscarPorId(idUsuarioConsultor)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el consultor '" + idUsuarioConsultor + "'."));

        List<Candidato> candidatos = validarCandidatos(new ArrayList<>(new LinkedHashSet<>(nrosCandidatos)));

        Evaluacion evaluacion = new Evaluacion(puesto, consultor);
        for (Candidato candidato : candidatos) {
            CuestionarioBuilder builder = new CuestionarioBuilder();
            Cuestionario cuestionario = builder
                    .paraCandidato(candidato)
                    .paraEvaluacion(evaluacion)
                    .conTiempoMaximo(TIEMPO_MAXIMO_MINUTOS)
                    .conPreguntasDisponibles(seleccionarPreguntas(puesto))
                    .armarBloquesAleatorios(PREGUNTAS_POR_BLOQUE)
                    .generarClaveAcceso(clave -> cuestionarioDAO.buscarPorClave(clave) != null
                            || claveUsadaEnEvaluacion(evaluacion, clave))
                    .build();
            evaluacion.getCuestionarios().add(cuestionario);
        }
        evaluacionDAO.guardar(evaluacion);
        return evaluacion.getCuestionarios().stream().map(this::aDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EvaluacionDTO> buscarEvaluacionesPorPuesto(String codigoPuesto) {
        return evaluacionDAO.buscarPorPuesto(codigoPuesto).stream().map(ev -> {
            EvaluacionDTO dto = new EvaluacionDTO();
            dto.setIdEvaluacion(ev.getIdEvaluacion());
            dto.setCodigoPuesto(codigoPuesto);
            dto.setFechaCreacion(ev.getFechaCreacion());
            dto.setCantidadCuestionarios(ev.getCuestionarios() == null ? 0 : ev.getCuestionarios().size());
            return dto;
        }).collect(Collectors.toList());
    }

    /** El puesto debe estar activo y todas sus competencias requeridas deben ser evaluables. */
    void validarPuestoEvaluable(Puesto puesto) {
        if (!Boolean.TRUE.equals(puesto.getActivo())) {
            throw new ReglaNegocioException("El puesto seleccionado no se encuentra activo.");
        }
        if (!Boolean.TRUE.equals(puesto.esEvaluable())) {
            List<String> detalles = puesto.obtenerCompetenciasNoEvaluables().stream()
                    .map(c -> "La competencia '" + c.getNombre()
                            + "' no tiene factores activos con al menos " + PREGUNTAS_POR_FACTOR + " preguntas activas.")
                    .collect(Collectors.toList());
            throw new ReglaNegocioException("El puesto " + puesto.getCodigo() + " no es evaluable.", detalles);
        }
    }

    private List<Candidato> validarCandidatos(List<String> nros) {
        List<String> errores = new ArrayList<>();
        List<Candidato> candidatos = new ArrayList<>();
        for (String nro : nros) {
            Candidato c = candidatoDAO.buscarPorNro(nro);
            if (c == null || Boolean.TRUE.equals(c.getEliminado())) {
                errores.add("El candidato " + nro + " no existe.");
            } else if (tieneCuestionarioVigente(c)) {
                errores.add("El candidato " + nro + " (" + c.getApellido() + ", " + c.getNombre()
                        + ") ya tiene un cuestionario ACTIVO o EN_PROCESO.");
            } else {
                candidatos.add(c);
            }
        }
        if (!errores.isEmpty()) {
            throw new ReglaNegocioException("Hay candidatos que no se pueden evaluar.", errores);
        }
        return candidatos;
    }

    private boolean tieneCuestionarioVigente(Candidato c) {
        return c.getCuestionarios() != null && c.getCuestionarios().stream()
                .anyMatch(q -> q.getEstado() == EstadoCuestionario.ACTIVO
                        || q.getEstado() == EstadoCuestionario.EN_PROCESO);
    }

    /** Elige al azar {@value #PREGUNTAS_POR_FACTOR} preguntas activas por cada factor activo requerido. */
    List<Pregunta> seleccionarPreguntas(Puesto puesto) {
        List<Pregunta> seleccion = new ArrayList<>();
        for (CompetenciaRequerida cr : puesto.getCompetenciasRequeridas()) {
            Competencia comp = cr.getCompetencia();
            if (comp == null || !Boolean.TRUE.equals(comp.getActivo())) {
                continue;
            }
            for (Factor factor : comp.getFactores()) {
                if (!Boolean.TRUE.equals(factor.getActivo())) {
                    continue;
                }
                List<Pregunta> activas = factor.getPreguntas().stream()
                        .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                        .collect(Collectors.toCollection(ArrayList::new));
                if (activas.size() >= PREGUNTAS_POR_FACTOR) {
                    Collections.shuffle(activas);
                    seleccion.addAll(activas.subList(0, PREGUNTAS_POR_FACTOR));
                }
            }
        }
        return seleccion;
    }

    private boolean claveUsadaEnEvaluacion(Evaluacion evaluacion, String clave) {
        return evaluacion.getCuestionarios().stream().anyMatch(c -> clave.equals(c.getClaveAcceso()));
    }

    private CandidatoCuestionarioDTO aDTO(Cuestionario c) {
        CandidatoCuestionarioDTO dto = new CandidatoCuestionarioDTO();
        dto.setIdCuestionario(c.getIdCuestionario());
        dto.setNombreCompleto(c.getCandidato().getApellido() + ", " + c.getCandidato().getNombre());
        dto.setTipoDocumento(c.getCandidato().getTipoDocumento() != null
                ? c.getCandidato().getTipoDocumento().name() : null);
        dto.setNroDocumento(c.getCandidato().getNroDocumento());
        dto.setClaveAcceso(c.getClaveAcceso());
        dto.setEstado(c.getEstado().name());
        dto.setBloquesTotales(c.getBloques().size());
        dto.setBloquesCompletados(0);
        return dto;
    }
}
