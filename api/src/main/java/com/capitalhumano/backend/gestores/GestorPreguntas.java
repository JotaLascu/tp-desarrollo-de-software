package com.capitalhumano.backend.gestores;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.FactorDAO;
import com.capitalhumano.backend.dao.OpcionRespuestaDAO;
import com.capitalhumano.backend.dao.PreguntaDAO;
import com.capitalhumano.backend.dto.PonderacionPreguntaDTO;
import com.capitalhumano.backend.dto.PreguntaDTO;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.entidades.ItemOpcion;
import com.capitalhumano.backend.entidades.OpcionRespuesta;
import com.capitalhumano.backend.entidades.PonderacionPregunta;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/** CU20 a CU23 y CU33 - Gestionar preguntas: alta, modificacion, baja, busqueda y generacion con IA. */
@Service
@Transactional
public class GestorPreguntas {

    static final int MAX_NOMBRE = 150;
    static final int MAX_ENUNCIADO = 500;
    static final int MAX_DESCRIPCION = 500;
    static final double SUMA_PONDERACIONES = 10.0;
    static final double TOLERANCIA = 0.001;

    private final FactorDAO factorDAO;
    private final OpcionRespuestaDAO opcionRespuestaDAO;
    private final PreguntaDAO preguntaDAO;
    private final RegistradorAuditoria auditoria;
    private final InterfazGenConIA generadorIA;

    public GestorPreguntas(FactorDAO factorDAO, OpcionRespuestaDAO opcionRespuestaDAO, PreguntaDAO preguntaDAO,
            RegistradorAuditoria auditoria, InterfazGenConIA generadorIA) {
        this.factorDAO = factorDAO;
        this.opcionRespuestaDAO = opcionRespuestaDAO;
        this.preguntaDAO = preguntaDAO;
        this.auditoria = auditoria;
        this.generadorIA = generadorIA;
    }

    @Transactional(readOnly = true)
    public List<PreguntaDTO> buscarPreguntas(String competencia, String factor, String nombre) {
        return preguntaDAO.buscar(texto(competencia), texto(factor), texto(nombre)).stream()
                .map(this::aDTO)
                .collect(Collectors.toList());
    }

    /** CU21. */
    public PreguntaDTO agregarPregunta(PreguntaDTO dto) {
        if (dto == null) {
            throw new ReglaNegocioException("Debe enviar los datos de la pregunta.");
        }
        normalizar(dto);
        List<String> errores = validarCampos(dto);
        ValidadorCampos.requerido(errores, dto.getCodigoFactor(), "el factor");
        if (dto.getIdOpcionRespuesta() == null) {
            errores.add("Debe seleccionar una opción de respuesta.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        Factor factor = factorDAO.buscarPorCodigo(dto.getCodigoFactor().trim());
        if (factor == null || !Boolean.TRUE.equals(factor.getActivo())) {
            throw new RecursoNoEncontradoException("El factor seleccionado no existe o está inactivo.");
        }
        OpcionRespuesta opcion = opcionRespuestaDAO.buscarPorId(dto.getIdOpcionRespuesta());
        if (opcion == null || !Boolean.TRUE.equals(opcion.getActivo())) {
            throw new RecursoNoEncontradoException("La opción de respuesta seleccionada no existe o está inactiva.");
        }
        validarDuplicados(dto, factor.getCodigo(), null);
        Map<Long, ItemOpcion> items = itemsPorId(opcion);
        validarPonderacionesContraItems(dto.getPonderaciones(), items);

        Pregunta pregunta = new Pregunta();
        pregunta.setNombre(dto.getNombre());
        pregunta.setEnunciado(dto.getEnunciado());
        pregunta.setDescripcion(dto.getDescripcion());
        pregunta.setActivo(true);
        pregunta.setFactor(factor);
        pregunta.setOpcionRespuesta(opcion);
        for (PonderacionPreguntaDTO p : dto.getPonderaciones()) {
            pregunta.getPonderaciones().add(new PonderacionPregunta(pregunta, items.get(p.getIdOpcion()), p.getPonderacion()));
        }
        preguntaDAO.guardar(pregunta);
        return aDTO(pregunta);
    }

    /** CU22: modifica nombre, enunciado, descripcion y ponderaciones (factor y opcion de respuesta no cambian). */
    public PreguntaDTO modificarPregunta(PreguntaDTO dto) {
        if (dto == null || dto.getIdPregunta() == null) {
            throw new ReglaNegocioException("Debe indicar la pregunta a modificar.");
        }
        Pregunta pregunta = preguntaDAO.buscarPorId(dto.getIdPregunta());
        if (pregunta == null || !Boolean.TRUE.equals(pregunta.getActivo())) {
            throw new RecursoNoEncontradoException("La pregunta no existe o ya fue eliminada.");
        }
        normalizar(dto);
        List<String> errores = validarCampos(dto);
        if (dto.getCodigoFactor() != null && !dto.getCodigoFactor().equals(pregunta.getFactor().getCodigo())) {
            errores.add("No se puede cambiar el factor de una pregunta existente.");
        }
        if (dto.getIdOpcionRespuesta() != null
                && !dto.getIdOpcionRespuesta().equals(pregunta.getOpcionRespuesta().getIdOpcionRespuesta())) {
            errores.add("No se puede cambiar la opción de respuesta de una pregunta existente.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
        validarDuplicados(dto, pregunta.getFactor().getCodigo(), pregunta.getIdPregunta());
        Map<Long, ItemOpcion> items = itemsPorId(pregunta.getOpcionRespuesta());
        validarPonderacionesContraItems(dto.getPonderaciones(), items);

        pregunta.setNombre(dto.getNombre());
        pregunta.setEnunciado(dto.getEnunciado());
        pregunta.setDescripcion(dto.getDescripcion());
        Map<Long, Double> nuevas = new HashMap<>();
        dto.getPonderaciones().forEach(p -> nuevas.put(p.getIdOpcion(), p.getPonderacion()));
        for (PonderacionPregunta pp : pregunta.getPonderaciones()) {
            Double valor = nuevas.get(pp.getItemOpcion().getIdItemOpcion());
            if (valor != null) {
                pp.setPonderacion(valor);
            }
        }
        preguntaDAO.actualizar(pregunta);
        return aDTO(pregunta);
    }

    /** CU23. */
    public void eliminarPregunta(Long idPregunta, String idUsuario) {
        Pregunta pregunta = idPregunta == null ? null : preguntaDAO.buscarPorId(idPregunta);
        if (pregunta == null || !Boolean.TRUE.equals(pregunta.getActivo())) {
            throw new RecursoNoEncontradoException("La pregunta no existe o ya fue eliminada.");
        }
        preguntaDAO.desactivar(idPregunta);
        auditoria.registrar(idUsuario, "BAJA", "PREGUNTA", String.valueOf(idPregunta),
                "Eliminación lógica de la pregunta " + pregunta.getNombre());
    }

    /** CU33 (opcional): genera una pregunta sugerida por el servicio de IA. No la persiste. */
    @Transactional(readOnly = true)
    public PreguntaDTO generarPreguntaConIA(String competencia, String factor, String descripcion,
            List<String> opciones) {
        if (ValidadorCampos.vacio(competencia) || ValidadorCampos.vacio(factor)) {
            throw new ReglaNegocioException("Para generar con IA debe seleccionar competencia y factor.");
        }
        return generadorIA.generarPregunta(competencia.trim(), factor.trim(), descripcion, opciones);
    }

    // ------------------------------------------------------------------ validaciones

    private List<String> validarCampos(PreguntaDTO dto) {
        List<String> errores = new ArrayList<>();
        ValidadorCampos.requerido(errores, dto.getNombre(), "el nombre de la pregunta");
        ValidadorCampos.requerido(errores, dto.getEnunciado(), "la pregunta (enunciado)");
        ValidadorCampos.maximo(errores, dto.getNombre(), MAX_NOMBRE, "El nombre");
        ValidadorCampos.maximo(errores, dto.getEnunciado(), MAX_ENUNCIADO, "El enunciado");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), MAX_DESCRIPCION, "La descripción");
        List<PonderacionPreguntaDTO> pond = dto.getPonderaciones();
        if (pond == null || pond.isEmpty()) {
            errores.add("Debe cargar las ponderaciones de los ítems de la opción de respuesta.");
        } else {
            boolean invalida = pond.stream().anyMatch(p -> p.getIdOpcion() == null
                    || p.getPonderacion() == null || p.getPonderacion() < 0);
            if (invalida) {
                errores.add("Todas las ponderaciones deben ser números mayores o iguales a 0.");
            } else {
                double suma = pond.stream().mapToDouble(PonderacionPreguntaDTO::getPonderacion).sum();
                if (Math.abs(suma - SUMA_PONDERACIONES) > TOLERANCIA) {
                    errores.add("La suma de las ponderaciones debe ser exactamente 10 (suma actual: " + suma + ").");
                }
            }
        }
        return errores;
    }

    private void validarDuplicados(PreguntaDTO dto, String codigoFactor, Long idExcluido) {
        List<String> errores = new ArrayList<>();
        for (Pregunta existente : preguntaDAO.buscarPorFactor(codigoFactor)) {
            if (idExcluido != null && idExcluido.equals(existente.getIdPregunta())) {
                continue;
            }
            if (existente.getNombre() != null && existente.getNombre().equalsIgnoreCase(dto.getNombre())) {
                errores.add("Ya existe una pregunta con el nombre '" + dto.getNombre() + "' para ese factor.");
            }
            if (existente.getEnunciado() != null && existente.getEnunciado().equalsIgnoreCase(dto.getEnunciado())) {
                errores.add("Ya existe una pregunta con el mismo enunciado para ese factor.");
            }
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
    }

    private void validarPonderacionesContraItems(List<PonderacionPreguntaDTO> ponderaciones,
            Map<Long, ItemOpcion> items) {
        List<String> errores = new ArrayList<>();
        if (ponderaciones.size() != items.size()) {
            errores.add("Debe ingresar la ponderación de todos los ítems de la opción de respuesta.");
        }
        long distintos = ponderaciones.stream().map(PonderacionPreguntaDTO::getIdOpcion).distinct().count();
        if (distintos != ponderaciones.size()) {
            errores.add("Hay ítems con ponderación repetida.");
        }
        for (PonderacionPreguntaDTO p : ponderaciones) {
            if (!items.containsKey(p.getIdOpcion())) {
                errores.add("El ítem " + p.getIdOpcion() + " no pertenece a la opción de respuesta seleccionada.");
            }
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
    }

    private Map<Long, ItemOpcion> itemsPorId(OpcionRespuesta opcion) {
        Map<Long, ItemOpcion> mapa = new HashMap<>();
        for (ItemOpcion i : opcion.getItems()) {
            mapa.put(i.getIdItemOpcion(), i);
        }
        return mapa;
    }

    private void normalizar(PreguntaDTO dto) {
        if (dto.getNombre() != null) {
            dto.setNombre(dto.getNombre().trim().toUpperCase());
        }
        if (dto.getEnunciado() != null) {
            dto.setEnunciado(dto.getEnunciado().trim().toUpperCase());
        }
        if (dto.getDescripcion() != null) {
            dto.setDescripcion(dto.getDescripcion().isBlank() ? null : dto.getDescripcion().trim().toUpperCase());
        }
    }

    private String texto(String s) {
        return s == null ? "" : s.trim();
    }

    PreguntaDTO aDTO(Pregunta p) {
        PreguntaDTO dto = new PreguntaDTO();
        dto.setIdPregunta(p.getIdPregunta());
        dto.setNombre(p.getNombre());
        dto.setEnunciado(p.getEnunciado());
        dto.setDescripcion(p.getDescripcion());
        dto.setActivo(p.getActivo());
        if (p.getFactor() != null) {
            dto.setCodigoFactor(p.getFactor().getCodigo());
        }
        if (p.getOpcionRespuesta() != null) {
            dto.setIdOpcionRespuesta(p.getOpcionRespuesta().getIdOpcionRespuesta());
        }
        dto.setPonderaciones(p.getPonderaciones().stream().map(pp -> {
            PonderacionPreguntaDTO x = new PonderacionPreguntaDTO();
            x.setIdOpcion(pp.getItemOpcion().getIdItemOpcion());
            x.setPonderacion(pp.getPonderacion());
            return x;
        }).collect(Collectors.toList()));
        return dto;
    }
}
