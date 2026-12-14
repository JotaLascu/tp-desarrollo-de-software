package com.capitalhumano.backend.gestores;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.dao.EmpresaDAO;
import com.capitalhumano.backend.dao.EvaluacionDAO;
import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.dto.CompetenciaRequeridaDTO;
import com.capitalhumano.backend.dto.FiltroPuestoDTO;
import com.capitalhumano.backend.dto.PuestoDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.CompetenciaRequerida;
import com.capitalhumano.backend.entidades.Empresa;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/** CU09 - Dar de alta puesto (y su modificacion, baja y busqueda). */
@Service
@Transactional
public class GestorPuestos {

    static final double PUNTAJE_MIN = 0.0;
    static final double PUNTAJE_MAX = 10.0;

    private final PuestoDAO puestoDAO;
    private final EmpresaDAO empresaDAO;
    private final CompetenciaDAO competenciaDAO;
    private final EvaluacionDAO evaluacionDAO;
    private final RegistradorAuditoria auditoria;

    public GestorPuestos(PuestoDAO puestoDAO, EmpresaDAO empresaDAO, CompetenciaDAO competenciaDAO,
            EvaluacionDAO evaluacionDAO, RegistradorAuditoria auditoria) {
        this.puestoDAO = puestoDAO;
        this.empresaDAO = empresaDAO;
        this.competenciaDAO = competenciaDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.auditoria = auditoria;
    }

    public PuestoDTO crearPuesto(PuestoDTO dto) {
        if (dto == null) {
            throw new ReglaNegocioException("Debe enviar los datos del puesto.");
        }
        List<String> errores = new ArrayList<>();
        String codigo = mayusculas(ValidadorCampos.limpiar(dto.getCodigo()));
        String nombre = mayusculas(ValidadorCampos.limpiar(dto.getNombre()));
        ValidadorCampos.requerido(errores, codigo, "el código");
        ValidadorCampos.maximo(errores, codigo, 50, "El código");
        ValidadorCampos.requerido(errores, nombre, "el nombre");
        ValidadorCampos.maximo(errores, nombre, 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        ValidadorCampos.requerido(errores, dto.getEmpresa(), "la empresa");
        validarCaracteristicas(errores, dto.getCaracteristicas());
        ValidadorCampos.lanzarSiHayErrores(errores);

        Empresa empresa = empresaDAO.buscarPorNombre(dto.getEmpresa());
        if (empresa == null) {
            throw new RecursoNoEncontradoException("No existe la empresa '" + dto.getEmpresa() + "'.");
        }
        Puesto existente = puestoDAO.buscarPorCodigo(codigo);
        if (existente != null) {
            errores.add(Boolean.TRUE.equals(existente.getActivo())
                ? "Ya existe un puesto con el código " + codigo + "."
                : "El código " + codigo + " pertenece a un puesto dado de baja y no puede reutilizarse.");
}
        if (existeNombre(nombre, null)) {
            errores.add("Ya existe un puesto con el nombre '" + nombre + "'.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        Puesto puesto = new Puesto();
        puesto.setCodigo(codigo);
        puesto.setNombre(nombre);
        puesto.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        puesto.setEmpresa(empresa);
        puesto.setActivo(true);
        cargarCompetencias(puesto, dto.getCaracteristicas());
        puestoDAO.guardar(puesto);
        return aDTO(puesto);
    }

    public PuestoDTO actualizarPuesto(String codigo, PuestoDTO dto) {
        Puesto puesto = obtenerActivo(codigo);
        List<String> errores = new ArrayList<>();
        String nombre = mayusculas(ValidadorCampos.limpiar(dto.getNombre()));
        ValidadorCampos.requerido(errores, nombre, "el nombre");
        ValidadorCampos.maximo(errores, nombre, 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        ValidadorCampos.requerido(errores, dto.getEmpresa(), "la empresa");
        validarCaracteristicas(errores, dto.getCaracteristicas());
        ValidadorCampos.lanzarSiHayErrores(errores);

        Empresa empresa = empresaDAO.buscarPorNombre(dto.getEmpresa());
        if (empresa == null) {
            throw new RecursoNoEncontradoException("No existe la empresa '" + dto.getEmpresa() + "'.");
        }
        if (existeNombre(nombre, codigo)) {
            errores.add("Ya existe otro puesto con el nombre '" + nombre + "'.");
        }
        boolean cambianCompetencias = cambianCompetencias(puesto, dto.getCaracteristicas());
        if (cambianCompetencias && Boolean.TRUE.equals(puestoDAO.tieneEvaluacionesAsociadas(codigo))) {
            errores.add("El puesto tiene evaluaciones asociadas: no se pueden modificar sus competencias requeridas.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        puesto.setNombre(nombre);
        puesto.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        puesto.setEmpresa(empresa);
        if (cambianCompetencias) {
            sincronizarCompetencias(puesto, dto.getCaracteristicas());
        }
        puestoDAO.actualizar(puesto);
        return aDTO(puesto);
    }

    public void darBajaPuesto(String codigo, String idUsuario) {
        Puesto puesto = obtenerActivo(codigo);
        if (Boolean.TRUE.equals(puestoDAO.tieneEvaluacionesAsociadas(codigo))) {
            throw new ReglaNegocioException("No se puede dar de baja el puesto: tiene evaluaciones asociadas.");
        }
        puestoDAO.eliminar(codigo);
        auditoria.registrar(idUsuario, "BAJA", "PUESTO", codigo, "Baja lógica del puesto " + puesto.getNombre());
    }

    @Transactional(readOnly = true)
    public PuestoDTO obtenerPuesto(String codigo) {
        return aDTO(obtenerActivo(codigo));
    }

    @Transactional(readOnly = true)
    public List<PuestoDTO> buscarPuestos(FiltroPuestoDTO filtro) {
        FiltroPuestoDTO f = filtro == null ? new FiltroPuestoDTO() : filtro;
        List<Puesto> puestos = puestoDAO.buscar(texto(f.getCodigo()), texto(f.getNombre()), texto(f.getEmpresa()));
        if (f.getFechaDesde() != null || f.getFechaHasta() != null) {
            puestos = puestos.stream().filter(p -> tieneEvaluacionEnRango(p, f)).collect(Collectors.toList());
        }
        return puestos.stream().map(this::aDTO).collect(Collectors.toList());
    }

    /** Nombres de las empresas activas (para el desplegable del alta de puesto). */
    @Transactional(readOnly = true)
    public List<String> listarEmpresas() {
        return empresaDAO.buscarTodas().stream().map(Empresa::getNombre).collect(Collectors.toList());
    }

    private boolean tieneEvaluacionEnRango(Puesto p, FiltroPuestoDTO f) {
        return evaluacionDAO.buscarPorPuesto(p.getCodigo()).stream().anyMatch(e -> {
            LocalDate dia = e.getFechaCreacion().toLocalDate();
            return (f.getFechaDesde() == null || !dia.isBefore(f.getFechaDesde()))
                    && (f.getFechaHasta() == null || !dia.isAfter(f.getFechaHasta()));
        });
    }

    private void validarCaracteristicas(List<String> errores, List<CompetenciaRequeridaDTO> caracteristicas) {
        if (caracteristicas == null || caracteristicas.isEmpty()) {
            errores.add("El puesto debe requerir al menos una competencia.");
            return;
        }
        Set<String> vistos = new HashSet<>();
        for (CompetenciaRequeridaDTO c : caracteristicas) {
            if (ValidadorCampos.vacio(c.getCodigoCompetencia())) {
                errores.add("Todas las competencias requeridas deben indicar su código.");
                continue;
            }
            String cod = c.getCodigoCompetencia().trim();
            if (!vistos.add(cod)) {
                errores.add("La competencia " + cod + " está repetida.");
            }
            if (c.getPuntajeMinimo() == null || c.getPuntajeMinimo() < PUNTAJE_MIN || c.getPuntajeMinimo() > PUNTAJE_MAX) {
                errores.add("El puntaje mínimo de la competencia " + cod + " debe estar entre 0 y 10.");
            }
        }
    }

    private void cargarCompetencias(Puesto puesto, List<CompetenciaRequeridaDTO> caracteristicas) {
        for (CompetenciaRequeridaDTO c : caracteristicas) {
            Competencia competencia = competenciaDAO.buscarPorCodigo(c.getCodigoCompetencia().trim());
            if (competencia == null || !Boolean.TRUE.equals(competencia.getActivo())) {
                throw new RecursoNoEncontradoException(
                        "La competencia " + c.getCodigoCompetencia() + " no existe o está inactiva.");
            }
            puesto.getCompetenciasRequeridas().add(new CompetenciaRequerida(puesto, competencia, c.getPuntajeMinimo()));
        }
    }

    /**
     * Actualiza las competencias requeridas en el lugar (sin borrar y reinsertar la misma clave compuesta en
     * el mismo flush): quita las que ya no estan, actualiza el minimo de las que siguen y agrega las nuevas.
     */
    private void sincronizarCompetencias(Puesto puesto, List<CompetenciaRequeridaDTO> nuevas) {
        Set<String> codigosNuevos = nuevas.stream().map(c -> c.getCodigoCompetencia().trim()).collect(Collectors.toSet());
        puesto.getCompetenciasRequeridas().removeIf(cr -> !codigosNuevos.contains(cr.getCompetencia().getCodigo()));
        List<CompetenciaRequeridaDTO> aAgregar = new ArrayList<>();
        for (CompetenciaRequeridaDTO c : nuevas) {
            CompetenciaRequerida existente = puesto.getCompetenciasRequeridas().stream()
                    .filter(cr -> cr.getCompetencia().getCodigo().equals(c.getCodigoCompetencia().trim()))
                    .findFirst().orElse(null);
            if (existente != null) {
                existente.setPuntajeMinimo(c.getPuntajeMinimo());
            } else {
                aAgregar.add(c);
            }
        }
        cargarCompetencias(puesto, aAgregar);
    }

    private boolean cambianCompetencias(Puesto puesto, List<CompetenciaRequeridaDTO> nuevas) {
        Set<String> actuales = puesto.getCompetenciasRequeridas().stream()
                .map(cr -> cr.getCompetencia().getCodigo() + "|" + cr.getPuntajeMinimo())
                .collect(Collectors.toSet());
        Set<String> propuestas = nuevas.stream()
                .map(c -> c.getCodigoCompetencia().trim() + "|" + c.getPuntajeMinimo())
                .collect(Collectors.toSet());
        return !actuales.equals(propuestas);
    }

    private boolean existeNombre(String nombre, String codigoExcluido) {
        return puestoDAO.buscar("", nombre, "").stream()
                .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                .anyMatch(p -> p.getNombre().equalsIgnoreCase(nombre)
                        && (codigoExcluido == null || !p.getCodigo().equals(codigoExcluido)));
    }

    private Puesto obtenerActivo(String codigo) {
        Puesto puesto = puestoDAO.buscarPorCodigo(codigo);
        if (puesto == null || !Boolean.TRUE.equals(puesto.getActivo())) {
            throw new RecursoNoEncontradoException("No existe el puesto con código " + codigo + ".");
        }
        return puesto;
    }

    private String texto(String s) {
        return s == null ? "" : s.trim();
    }

    private String mayusculas(String s) {
        return s == null ? null : s.toUpperCase(Locale.ROOT);
    }

    private PuestoDTO aDTO(Puesto p) {
        PuestoDTO dto = new PuestoDTO();
        dto.setCodigo(p.getCodigo());
        dto.setNombre(p.getNombre());
        dto.setDescripcion(p.getDescripcion());
        dto.setActivo(p.getActivo());
        dto.setEmpresa(p.getEmpresa() != null ? p.getEmpresa().getNombre() : null);
        dto.setCaracteristicas(p.getCompetenciasRequeridas().stream().map(cr -> {
            CompetenciaRequeridaDTO c = new CompetenciaRequeridaDTO();
            c.setCodigoCompetencia(cr.getCompetencia().getCodigo());
            c.setNombreCompetencia(cr.getCompetencia().getNombre());
            c.setPuntajeMinimo(cr.getPuntajeMinimo());
            return c;
        }).collect(Collectors.toList()));
        return dto;
    }
}
