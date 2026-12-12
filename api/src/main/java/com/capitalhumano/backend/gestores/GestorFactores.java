package com.capitalhumano.backend.gestores;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.dao.FactorDAO;
import com.capitalhumano.backend.dto.FactorDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/** CU17 - Dar de alta factor (y su modificacion, baja y busqueda). */
@Service
@Transactional
public class GestorFactores {

    private final FactorDAO factorDAO;
    private final CompetenciaDAO competenciaDAO;
    private final RegistradorAuditoria auditoria;

    public GestorFactores(FactorDAO factorDAO, CompetenciaDAO competenciaDAO, RegistradorAuditoria auditoria) {
        this.factorDAO = factorDAO;
        this.competenciaDAO = competenciaDAO;
        this.auditoria = auditoria;
    }

    public FactorDTO darAltaFactor(FactorDTO dto) {
        if (dto == null) {
            throw new ReglaNegocioException("Debe enviar los datos del factor.");
        }
        List<String> errores = new ArrayList<>();
        String codigo = mayusculas(ValidadorCampos.limpiar(dto.getCodigo()));
        String nombre = mayusculas(ValidadorCampos.limpiar(dto.getNombre()));
        ValidadorCampos.requerido(errores, codigo, "el código");
        ValidadorCampos.maximo(errores, codigo, 50, "El código");
        ValidadorCampos.requerido(errores, nombre, "el nombre");
        ValidadorCampos.maximo(errores, nombre, 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        ValidadorCampos.requerido(errores, dto.getCodigoCompetencia(), "la competencia");
        if (dto.getNumeroOrden() == null || dto.getNumeroOrden() <= 0) {
            errores.add("El número de orden debe ser un entero positivo.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        Competencia competencia = competenciaDAO.buscarPorCodigo(dto.getCodigoCompetencia().trim());
        if (competencia == null || !Boolean.TRUE.equals(competencia.getActivo())) {
            throw new RecursoNoEncontradoException(
                    "La competencia " + dto.getCodigoCompetencia() + " no existe o está inactiva.");
        }
        Factor existente = factorDAO.buscarPorCodigo(codigo);
        if (existente != null) {
            errores.add(Boolean.TRUE.equals(existente.getActivo())
                    ? "Ya existe un factor con el código " + codigo + "."
                    : "El código " + codigo + " pertenece a un factor dado de baja y no puede reutilizarse.");
        }
        if (existeNombre(nombre, null)) {
            errores.add("Ya existe un factor con el nombre '" + nombre + "'.");
        }
        if (ordenOcupado(competencia.getCodigo(), dto.getNumeroOrden(), null)) {
            errores.add("La competencia ya tiene un factor con el número de orden " + dto.getNumeroOrden() + ".");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        Factor factor = new Factor();
        factor.setCodigo(codigo);
        factor.setNombre(nombre);
        factor.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        factor.setNumeroOrden(dto.getNumeroOrden());
        factor.setCompetencia(competencia);
        factor.setActivo(true);
        factorDAO.guardar(factor);
        return aDTO(factor);
    }

    public FactorDTO modificarFactor(String codigo, FactorDTO dto) {
        Factor factor = obtenerActivo(codigo);
        List<String> errores = new ArrayList<>();
        String nombre = mayusculas(ValidadorCampos.limpiar(dto.getNombre()));
        ValidadorCampos.requerido(errores, nombre, "el nombre");
        ValidadorCampos.maximo(errores, nombre, 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        if (dto.getNumeroOrden() == null || dto.getNumeroOrden() <= 0) {
            errores.add("El número de orden debe ser un entero positivo.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
        if (existeNombre(nombre, codigo)) {
            errores.add("Ya existe otro factor con el nombre '" + nombre + "'.");
        }
        if (ordenOcupado(factor.getCompetencia().getCodigo(), dto.getNumeroOrden(), codigo)) {
            errores.add("La competencia ya tiene un factor con el número de orden " + dto.getNumeroOrden() + ".");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
        factor.setNombre(nombre);
        factor.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        factor.setNumeroOrden(dto.getNumeroOrden());
        factorDAO.actualizar(factor);
        return aDTO(factor);
    }

    public void darBajaFactor(String codigo, String idUsuario) {
        Factor factor = obtenerActivo(codigo);
        boolean tienePreguntasActivas = factor.getPreguntas() != null
                && factor.getPreguntas().stream().anyMatch(p -> Boolean.TRUE.equals(p.getActivo()));
        if (tienePreguntasActivas) {
            throw new ReglaNegocioException("No se puede dar de baja el factor: tiene preguntas activas asociadas.");
        }
        factorDAO.desactivar(codigo);
        auditoria.registrar(idUsuario, "BAJA", "FACTOR", codigo, "Baja lógica del factor " + factor.getNombre());
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscarFactores(String competencia, String nombre) {
        return factorDAO.buscar(competencia == null ? "" : competencia, nombre == null ? "" : nombre).stream()
                .map(this::aDTO)
                .collect(Collectors.toList());
    }

    private boolean existeNombre(String nombre, String codigoExcluido) {
        return factorDAO.buscar("", nombre).stream()
                .filter(f -> Boolean.TRUE.equals(f.getActivo()))
                .anyMatch(f -> f.getNombre().equalsIgnoreCase(nombre)
                        && (codigoExcluido == null || !f.getCodigo().equals(codigoExcluido)));
    }

    private boolean ordenOcupado(String codigoCompetencia, Integer orden, String codigoExcluido) {
        return factorDAO.buscarPorCompetencia(codigoCompetencia).stream()
                .filter(f -> Boolean.TRUE.equals(f.getActivo()))
                .anyMatch(f -> f.getNumeroOrden().equals(orden)
                        && (codigoExcluido == null || !f.getCodigo().equals(codigoExcluido)));
    }

    private Factor obtenerActivo(String codigo) {
        Factor factor = factorDAO.buscarPorCodigo(codigo);
        if (factor == null || !Boolean.TRUE.equals(factor.getActivo())) {
            throw new RecursoNoEncontradoException("No existe el factor con código " + codigo + ".");
        }
        return factor;
    }

    private FactorDTO aDTO(Factor f) {
        FactorDTO dto = new FactorDTO();
        dto.setCodigo(f.getCodigo());
        dto.setNombre(f.getNombre());
        dto.setDescripcion(f.getDescripcion());
        dto.setNumeroOrden(f.getNumeroOrden());
        dto.setActivo(f.getActivo());
        dto.setCodigoCompetencia(f.getCompetencia() != null ? f.getCompetencia().getCodigo() : null);
        return dto;
    }
    private String mayusculas(String s) {
        return s == null ? null : s.toUpperCase(Locale.ROOT);
    }
}
