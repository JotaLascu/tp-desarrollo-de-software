package com.capitalhumano.backend.gestores;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.dto.CompetenciaDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.CompetenciaActitudinal;
import com.capitalhumano.backend.entidades.CompetenciaTecnica;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/** CU13 - Dar de alta competencia (y su modificacion, baja y busqueda). */
@Service
@Transactional
public class GestorCompetencias {

    static final String TECNICA = "TECNICA";
    static final String ACTITUDINAL = "ACTITUDINAL";

    private final CompetenciaDAO competenciaDAO;
    private final RegistradorAuditoria auditoria;

    public GestorCompetencias(CompetenciaDAO competenciaDAO, RegistradorAuditoria auditoria) {
        this.competenciaDAO = competenciaDAO;
        this.auditoria = auditoria;
    }

    public CompetenciaDTO darAltaCompetencia(CompetenciaDTO dto) {
        List<String> errores = new ArrayList<>();
        if (dto == null) {
            throw new ReglaNegocioException("Debe enviar los datos de la competencia.");
        }
        String codigo = mayusculas(ValidadorCampos.limpiar(dto.getCodigo()));
        String nombre = mayusculas(ValidadorCampos.limpiar(dto.getNombre()));
        String tipo = dto.getTipoCompetencia() == null ? "" : dto.getTipoCompetencia().trim().toUpperCase();
        ValidadorCampos.requerido(errores, codigo, "el código");
        ValidadorCampos.maximo(errores, codigo, 50, "El código");
        ValidadorCampos.requerido(errores, nombre, "el nombre");
        ValidadorCampos.maximo(errores, nombre, 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        validarTipo(errores, tipo, dto);
        ValidadorCampos.lanzarSiHayErrores(errores);

        Competencia existente = competenciaDAO.buscarPorCodigo(codigo);
        if (existente != null) {
            errores.add(Boolean.TRUE.equals(existente.getActivo())
                    ? "Ya existe una competencia con el código " + codigo + "."
                    : "El código " + codigo + " pertenece a una competencia dada de baja y no puede reutilizarse.");
        }
        if (existeNombre(nombre, null)) {
            errores.add("Ya existe una competencia con el nombre '" + nombre + "'.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        Competencia competencia;
        if (TECNICA.equals(tipo)) {
            CompetenciaTecnica tecnica = new CompetenciaTecnica();
            tecnica.setTecnologia(dto.getTecnologia().trim());
            competencia = tecnica;
        } else {
            CompetenciaActitudinal actitudinal = new CompetenciaActitudinal();
            actitudinal.setComportamiento(dto.getComportamiento().trim());
            competencia = actitudinal;
        }
        competencia.setCodigo(codigo);
        competencia.setNombre(nombre);
        competencia.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        competencia.setActivo(true);
        competenciaDAO.guardar(competencia);
        return aDTO(competencia);
    }

    public CompetenciaDTO modificarCompetencia(String codigo, CompetenciaDTO dto) {
        Competencia competencia = obtenerActiva(codigo);
        List<String> errores = new ArrayList<>();
        String nombre = mayusculas(ValidadorCampos.limpiar(dto.getNombre()));
        ValidadorCampos.requerido(errores, nombre, "el nombre");
        ValidadorCampos.maximo(errores, nombre, 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        if (dto.getTipoCompetencia() != null && !dto.getTipoCompetencia().isBlank()
                && !competencia.getTipoCompetencia().equalsIgnoreCase(dto.getTipoCompetencia().trim())) {
            errores.add("No se puede cambiar el tipo de una competencia existente.");
        }
        if (competencia instanceof CompetenciaTecnica) {
            ValidadorCampos.requerido(errores, dto.getTecnologia(), "la tecnología");
            ValidadorCampos.maximo(errores, dto.getTecnologia(), 150, "La tecnología");
        } else {
            ValidadorCampos.requerido(errores, dto.getComportamiento(), "el comportamiento");
            ValidadorCampos.maximo(errores, dto.getComportamiento(), 255, "El comportamiento");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
        if (existeNombre(nombre, codigo)) {
            throw new ReglaNegocioException(ValidadorCampos.MENSAJE_INVALIDO,
                    List.of("Ya existe otra competencia con el nombre '" + nombre + "'."));
        }
        competencia.setNombre(nombre);
        competencia.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        if (competencia instanceof CompetenciaTecnica tecnica) {
            tecnica.setTecnologia(dto.getTecnologia().trim());
        } else if (competencia instanceof CompetenciaActitudinal actitudinal) {
            actitudinal.setComportamiento(dto.getComportamiento().trim());
        }
        competenciaDAO.actualizar(competencia);
        return aDTO(competencia);
    }

    public void darBajaCompetencia(String codigo, String idUsuario) {
        Competencia competencia = obtenerActiva(codigo);
        if (Boolean.TRUE.equals(competenciaDAO.estaEnUso(codigo))) {
            throw new ReglaNegocioException("No se puede dar de baja la competencia: tiene factores activos "
                    + "o está requerida por algún puesto.");
        }
        competenciaDAO.desactivar(codigo);
        auditoria.registrar(idUsuario, "BAJA", "COMPETENCIA", codigo,
                "Baja lógica de la competencia " + competencia.getNombre());
    }

    @Transactional(readOnly = true)
    public List<CompetenciaDTO> buscarCompetencias(String nombre) {
        return competenciaDAO.buscar(nombre == null ? "" : nombre).stream()
                .map(this::aDTO)
                .collect(Collectors.toList());
    }

    private void validarTipo(List<String> errores, String tipo, CompetenciaDTO dto) {
        if (TECNICA.equals(tipo)) {
            ValidadorCampos.requerido(errores, dto.getTecnologia(), "la tecnología");
            ValidadorCampos.maximo(errores, dto.getTecnologia(), 150, "La tecnología");
        } else if (ACTITUDINAL.equals(tipo)) {
            ValidadorCampos.requerido(errores, dto.getComportamiento(), "el comportamiento");
            ValidadorCampos.maximo(errores, dto.getComportamiento(), 255, "El comportamiento");
        } else {
            errores.add("El tipo de competencia debe ser TECNICA o ACTITUDINAL.");
        }
    }

    private boolean existeNombre(String nombre, String codigoExcluido) {
        return competenciaDAO.buscar(nombre).stream()
            .filter(c -> Boolean.TRUE.equals(c.getActivo()))
            .anyMatch(c -> c.getNombre().equalsIgnoreCase(nombre)
                    && (codigoExcluido == null || !c.getCodigo().equals(codigoExcluido)));
    }

    private Competencia obtenerActiva(String codigo) {
        Competencia competencia = competenciaDAO.buscarPorCodigo(codigo);
        if (competencia == null || !Boolean.TRUE.equals(competencia.getActivo())) {
            throw new RecursoNoEncontradoException("No existe la competencia con código " + codigo + ".");
        }
        return competencia;
    }

    private String mayusculas(String s) {
        return s == null ? null : s.toUpperCase(Locale.ROOT);
    }

    private CompetenciaDTO aDTO(Competencia c) {
        CompetenciaDTO dto = new CompetenciaDTO();
        dto.setCodigo(c.getCodigo());
        dto.setNombre(c.getNombre());
        dto.setDescripcion(c.getDescripcion());
        dto.setActivo(c.getActivo());
        dto.setTipoCompetencia(c.getTipoCompetencia());
        if (c instanceof CompetenciaTecnica tecnica) {
            dto.setTecnologia(tecnica.getTecnologia());
        } else if (c instanceof CompetenciaActitudinal actitudinal) {
            dto.setComportamiento(actitudinal.getComportamiento());
        }
        return dto;
    }
}
