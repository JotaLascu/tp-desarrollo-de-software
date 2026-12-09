package com.capitalhumano.backend.gestores;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dao.ResultadoDAO;
import com.capitalhumano.backend.dto.CandidatoCuestionarioDTO;
import com.capitalhumano.backend.dto.ItemOpcionDTO;
import com.capitalhumano.backend.dto.PreguntaBloqueDTO;
import com.capitalhumano.backend.dto.RespuestaDTO;
import com.capitalhumano.backend.dto.ResultadoDTO;
import com.capitalhumano.backend.entidades.BloqueCuestionario;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.entidades.ItemOpcion;
import com.capitalhumano.backend.entidades.PreguntaSeleccionada;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.entidades.RespuestaCandidato;
import com.capitalhumano.backend.entidades.Resultado;
import com.capitalhumano.backend.entidades.ResultadoCompetencia;
import com.capitalhumano.backend.entidades.ResultadoFactor;
import com.capitalhumano.backend.excepciones.DominioException;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/**
 * CU26 - Completar cuestionario. El comportamiento segun el estado se delega en el patron State
 * ({@link Cuestionario#iniciar()}, {@code finalizar()}, {@code vencer()}).
 */
@Service
@Transactional
public class GestorCuestionario {

    static final String MSJ_VENCIDO = "El cuestionario se encuentra vencido o superó el límite de accesos permitidos.";

    private final CuestionarioDAO cuestionarioDAO;
    private final ResultadoDAO resultadoDAO;

    public GestorCuestionario(CuestionarioDAO cuestionarioDAO, ResultadoDAO resultadoDAO) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.resultadoDAO = resultadoDAO;
    }

    /** Inicia (o retoma) el cuestionario identificado por su clave de acceso. */
    @Transactional(noRollbackFor = DominioException.class)
    public CandidatoCuestionarioDTO iniciarCuestionario(String claveAcceso) {
        Cuestionario c = cuestionarioDAO.buscarPorClave(claveAcceso);
        if (c == null) {
            throw new RecursoNoEncontradoException("No existe un cuestionario con la clave ingresada.");
        }
        EstadoCuestionario estado = c.getEstado();
        if (estado == EstadoCuestionario.COMPLETO) {
            throw new ReglaNegocioException("El cuestionario ya fue completado.");
        }
        if (estado == EstadoCuestionario.INCOMPLETO || estado == EstadoCuestionario.SIN_CONTESTAR) {
            throw new ReglaNegocioException(MSJ_VENCIDO);
        }
        if (Boolean.TRUE.equals(c.estaVencidoPorTiempo())) {
            c.vencer();
            cuestionarioDAO.actualizar(c);
            throw new ReglaNegocioException(MSJ_VENCIDO);
        }
        if (Boolean.TRUE.equals(c.superoLimiteAccesos())) {
            throw new ReglaNegocioException(MSJ_VENCIDO);
        }
        c.setCantidadAccesos(c.getCantidadAccesos() + 1);
        c.setUltimoIngreso(LocalDateTime.now());
        if (Boolean.TRUE.equals(c.getEstadoState().puedeIniciar())) {
            c.iniciar();
        }
        cuestionarioDAO.actualizar(c);
        return aDTO(c);
    }

    /** Preguntas del primer bloque pendiente; lista vacia si ya se completaron todos. */
    @Transactional(noRollbackFor = DominioException.class)
    public List<PreguntaBloqueDTO> obtenerBloqueActual(Long idCuestionario) {
        Cuestionario c = obtenerEnProceso(idCuestionario);
        BloqueCuestionario bloque = bloqueActual(c);
        if (bloque == null) {
            return new ArrayList<>();
        }
        return bloque.getPreguntasSeleccionadas().stream()
                .sorted(Comparator.comparing(PreguntaSeleccionada::getOrden))
                .map(this::aPreguntaBloqueDTO)
                .collect(Collectors.toList());
    }

    /** Guarda (o reemplaza) la respuesta de una pregunta del bloque actual. */
    @Transactional(noRollbackFor = DominioException.class)
    public void guardarRespuesta(RespuestaDTO dto) {
        if (dto == null || dto.getIdPreguntaSeleccionada() == null || dto.getIdOpcion() == null) {
            throw new ReglaNegocioException("Debe indicar la pregunta y la opción elegida.");
        }
        Cuestionario c = cuestionarioDAO.buscarPorPreguntaSeleccionada(dto.getIdPreguntaSeleccionada());
        if (c == null) {
            throw new RecursoNoEncontradoException("No existe la pregunta indicada.");
        }
        controlarEnProceso(c);
        BloqueCuestionario actual = bloqueActual(c);
        PreguntaSeleccionada ps = actual == null ? null : actual.getPreguntasSeleccionadas().stream()
                .filter(p -> p.getIdPreguntaSeleccionada().equals(dto.getIdPreguntaSeleccionada()))
                .findFirst().orElse(null);
        if (ps == null) {
            throw new ReglaNegocioException("La pregunta no pertenece al bloque que se está respondiendo.");
        }
        ItemOpcion item = ps.getPregunta().getOpcionRespuesta().getItems().stream()
                .filter(i -> i.getIdItemOpcion().equals(dto.getIdOpcion()))
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioException("La opción elegida no corresponde a la pregunta."));
        RespuestaCandidato respuesta = ps.getRespuesta();
        if (respuesta == null) {
            respuesta = new RespuestaCandidato();
            respuesta.setPreguntaSeleccionada(ps);
            ps.setRespuesta(respuesta);
        }
        respuesta.setItemOpcion(item);
        respuesta.setFechaRespuesta(LocalDateTime.now());
        c.registrarRespuesta();
        cuestionarioDAO.actualizar(c);
    }

    /**
     * Cierra el bloque actual (todas sus preguntas deben estar respondidas).
     *
     * @return true si quedan bloques pendientes; false si ya se puede finalizar
     */
    @Transactional(noRollbackFor = DominioException.class)
    public Boolean avanzarBloque(Long idCuestionario) {
        Cuestionario c = obtenerEnProceso(idCuestionario);
        BloqueCuestionario actual = bloqueActual(c);
        if (actual == null) {
            return false;
        }
        boolean completo = actual.getPreguntasSeleccionadas().stream().allMatch(p -> p.getRespuesta() != null);
        if (!completo) {
            throw new ReglaNegocioException("Debe responder todas las preguntas del bloque antes de continuar.");
        }
        c.avanzarSiguienteBloque();
        cuestionarioDAO.actualizar(c);
        return bloqueActual(c) != null;
    }

    /** Finaliza el cuestionario: calcula el resultado por factor y competencia y determina la aprobacion. */
    @Transactional(noRollbackFor = DominioException.class)
    public ResultadoDTO finalizarCuestionario(Long idCuestionario) {
        Cuestionario c = obtenerEnProceso(idCuestionario);
        if (bloqueActual(c) != null) {
            throw new ReglaNegocioException("Todavía quedan bloques sin completar.");
        }
        Puesto puesto = c.getEvaluacion().getPuesto();
        Resultado resultado = new Resultado(c);
        List<ResultadoCompetencia> porCompetencia = new ArrayList<>();
        for (CompetenciaRequerida cr : puesto.getCompetenciasRequeridas()) {
            ResultadoCompetencia rc = calcularCompetencia(resultado, cr.getCompetencia(), c);
            if (rc != null) {
                porCompetencia.add(rc);
            }
        }
        resultado.setResultadosCompetencia(porCompetencia);
        c.setResultado(resultado);
        c.calcularPuntajeTotal();
        c.finalizar();
        resultadoDAO.guardar(resultado);
        cuestionarioDAO.actualizar(c);

        ResultadoDTO dto = new ResultadoDTO();
        dto.setIdResultado(resultado.getIdResultado());
        dto.setPuntajeTotal(Math.round(resultado.getPuntajeTotal() * 100.0) / 100.0);
        dto.setAprobado(resultado.evaluarAprobacion(puesto));
        return dto;
    }

    /** Vence los cuestionarios que superaron su plazo (se ejecuta periodicamente). */
    @Scheduled(fixedDelayString = "${capitalhumano.vencimientos.intervalo-ms:60000}")
    public void procesarVencimientos() {
        for (Cuestionario c : cuestionarioDAO.buscarNoFinalizados()) {
            if (Boolean.TRUE.equals(c.estaVencidoPorTiempo())) {
                c.vencer();
                cuestionarioDAO.actualizar(c);
            }
        }
    }

    // ------------------------------------------------------------------ privados

    private ResultadoCompetencia calcularCompetencia(Resultado resultado, Competencia comp, Cuestionario c) {
        Map<Factor, List<RespuestaCandidato>> porFactor = new LinkedHashMap<>();
        for (BloqueCuestionario b : c.getBloques()) {
            for (PreguntaSeleccionada ps : b.getPreguntasSeleccionadas()) {
                Factor f = ps.getPregunta().getFactor();
                if (ps.getRespuesta() != null && f.getCompetencia().getCodigo().equals(comp.getCodigo())) {
                    porFactor.computeIfAbsent(f, k -> new ArrayList<>()).add(ps.getRespuesta());
                }
            }
        }
        if (porFactor.isEmpty()) {
            return null;
        }
        ResultadoCompetencia rc = new ResultadoCompetencia();
        rc.setResultado(resultado);
        rc.setCompetencia(comp);
        List<ResultadoFactor> factores = new ArrayList<>();
        for (Map.Entry<Factor, List<RespuestaCandidato>> e : porFactor.entrySet()) {
            ResultadoFactor rf = new ResultadoFactor();
            rf.setResultadoCompetencia(rc);
            rf.setFactor(e.getKey());
            rf.calcularPuntaje(e.getValue());
            factores.add(rf);
        }
        rc.setResultadosFactor(factores);
        rc.calcularPuntaje(factores);
        return rc;
    }

    private Cuestionario obtenerEnProceso(Long idCuestionario) {
        Cuestionario c = cuestionarioDAO.buscarPorId(idCuestionario);
        if (c == null) {
            throw new RecursoNoEncontradoException("No existe el cuestionario indicado.");
        }
        controlarEnProceso(c);
        return c;
    }

    private void controlarEnProceso(Cuestionario c) {
        if (c.getEstado() != EstadoCuestionario.EN_PROCESO) {
            throw new ReglaNegocioException("El cuestionario no está en proceso (estado: " + c.getEstado() + ").");
        }
        if (Boolean.TRUE.equals(c.estaVencidoPorTiempo())) {
            c.vencer();
            cuestionarioDAO.actualizar(c);
            throw new ReglaNegocioException("Se agotó el tiempo máximo del cuestionario.");
        }
    }

    private BloqueCuestionario bloqueActual(Cuestionario c) {
        return c.getBloques().stream()
                .sorted(Comparator.comparing(BloqueCuestionario::getNumero))
                .filter(b -> !Boolean.TRUE.equals(b.getCompletado()))
                .findFirst()
                .orElse(null);
    }

    private PreguntaBloqueDTO aPreguntaBloqueDTO(PreguntaSeleccionada ps) {
        PreguntaBloqueDTO dto = new PreguntaBloqueDTO();
        dto.setIdPreguntaSeleccionada(ps.getIdPreguntaSeleccionada());
        dto.setOrden(ps.getOrden());
        dto.setEnunciado(ps.getPregunta().getEnunciado());
        dto.setOpciones(ps.getPregunta().getOpcionRespuesta().getItems().stream()
                .sorted(Comparator.comparing(ItemOpcion::getOrden))
                .map(i -> {
                    ItemOpcionDTO x = new ItemOpcionDTO();
                    x.setIdOpcion(i.getIdItemOpcion());
                    x.setDescripcion(i.getDescripcion());
                    x.setOrden(i.getOrden());
                    return x;
                }).collect(Collectors.toList()));
        if (ps.getRespuesta() != null && ps.getRespuesta().getItemOpcion() != null) {
            dto.setIdOpcionElegida(ps.getRespuesta().getItemOpcion().getIdItemOpcion());
        }
        return dto;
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
        dto.setBloquesCompletados((int) c.getBloques().stream()
                .filter(b -> Boolean.TRUE.equals(b.getCompletado())).count());
        return dto;
    }
}
