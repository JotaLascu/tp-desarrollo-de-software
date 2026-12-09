package com.capitalhumano.backend.gestores;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.OpcionRespuestaDAO;
import com.capitalhumano.backend.dto.ItemOpcionDTO;
import com.capitalhumano.backend.dto.OpcionRespuestaDTO;
import com.capitalhumano.backend.entidades.ItemOpcion;
import com.capitalhumano.backend.entidades.OpcionRespuesta;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

/** CU24 / CU29 - Gestionar y dar de alta opciones de respuesta (escalas de items ordenados). */
@Service
@Transactional
public class GestorOpcionesRespuesta {

    static final int MIN_ITEMS = 2;

    private final OpcionRespuestaDAO opcionRespuestaDAO;
    private final RegistradorAuditoria auditoria;

    public GestorOpcionesRespuesta(OpcionRespuestaDAO opcionRespuestaDAO, RegistradorAuditoria auditoria) {
        this.opcionRespuestaDAO = opcionRespuestaDAO;
        this.auditoria = auditoria;
    }

    public OpcionRespuestaDTO crearOpcionRespuesta(OpcionRespuestaDTO dto) {
        if (dto == null) {
            throw new ReglaNegocioException("Debe enviar los datos de la opción de respuesta.");
        }
        List<String> errores = validar(dto);
        String nombre = ValidadorCampos.limpiar(dto.getNombre());
        if (errores.isEmpty() && existeNombre(nombre, null)) {
            errores.add("Ya existe una opción de respuesta con el nombre '" + nombre + "'.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);

        OpcionRespuesta opcion = new OpcionRespuesta();
        opcion.setNombre(nombre);
        opcion.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        opcion.setActivo(true);
        cargarItems(opcion, dto.getOpciones());
        opcionRespuestaDAO.guardar(opcion);
        return aDTO(opcion);
    }

    public OpcionRespuestaDTO modificarOpcionRespuesta(Long idOpcionRespuesta, OpcionRespuestaDTO dto) {
        OpcionRespuesta opcion = obtenerActiva(idOpcionRespuesta);
        List<String> errores = validar(dto);
        String nombre = ValidadorCampos.limpiar(dto.getNombre());
        if (errores.isEmpty() && existeNombre(nombre, idOpcionRespuesta)) {
            errores.add("Ya existe otra opción de respuesta con el nombre '" + nombre + "'.");
        }
        ValidadorCampos.lanzarSiHayErrores(errores);
        if (Boolean.TRUE.equals(opcionRespuestaDAO.estaEnUso(idOpcionRespuesta)) && cambianLosItems(opcion, dto)) {
            throw new ReglaNegocioException("La opción de respuesta está en uso por preguntas activas: "
                    + "solo se puede modificar su nombre y descripción, no sus ítems.");
        }
        opcion.setNombre(nombre);
        opcion.setDescripcion(ValidadorCampos.limpiar(dto.getDescripcion()));
        if (cambianLosItems(opcion, dto)) {
            actualizarItems(opcion, dto.getOpciones());
        }
        opcionRespuestaDAO.actualizar(opcion);
        return aDTO(opcion);
    }

    public void eliminarOpcionRespuesta(Long idOpcionRespuesta, String idUsuario) {
        OpcionRespuesta opcion = obtenerActiva(idOpcionRespuesta);
        if (Boolean.TRUE.equals(opcionRespuestaDAO.estaEnUso(idOpcionRespuesta))) {
            throw new ReglaNegocioException(
                    "No se puede eliminar la opción de respuesta: está en uso por preguntas activas.");
        }
        opcionRespuestaDAO.eliminar(idOpcionRespuesta);
        auditoria.registrar(idUsuario, "BAJA", "OPCION_RESPUESTA", String.valueOf(idOpcionRespuesta),
                "Baja lógica de la opción de respuesta " + opcion.getNombre());
    }

    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> buscarOpcionesRespuesta(String nombre) {
        return opcionRespuestaDAO.buscar(nombre == null ? "" : nombre).stream()
                .map(this::aDTO)
                .collect(Collectors.toList());
    }

    private List<String> validar(OpcionRespuestaDTO dto) {
        List<String> errores = new ArrayList<>();
        ValidadorCampos.requerido(errores, dto.getNombre(), "el nombre");
        ValidadorCampos.maximo(errores, dto.getNombre(), 150, "El nombre");
        ValidadorCampos.maximo(errores, dto.getDescripcion(), 500, "La descripción");
        List<ItemOpcionDTO> items = dto.getOpciones();
        if (items == null || items.size() < MIN_ITEMS) {
            errores.add("La opción de respuesta debe tener al menos " + MIN_ITEMS + " ítems.");
            return errores;
        }
        Set<String> descripciones = new HashSet<>();
        Set<Integer> ordenes = new HashSet<>();
        for (ItemOpcionDTO item : items) {
            if (ValidadorCampos.vacio(item.getDescripcion())) {
                errores.add("Todos los ítems deben tener descripción.");
            } else {
                ValidadorCampos.maximo(errores, item.getDescripcion(), 255, "La descripción del ítem");
                if (!descripciones.add(item.getDescripcion().trim().toLowerCase())) {
                    errores.add("La descripción '" + item.getDescripcion().trim() + "' está repetida entre los ítems.");
                }
            }
            if (item.getOrden() == null || item.getOrden() <= 0) {
                errores.add("El orden de cada ítem debe ser un entero positivo.");
            } else if (!ordenes.add(item.getOrden())) {
                errores.add("El orden " + item.getOrden() + " está repetido entre los ítems.");
            }
        }
        return errores;
    }

    private void cargarItems(OpcionRespuesta opcion, List<ItemOpcionDTO> items) {
        for (ItemOpcionDTO i : items) {
            ItemOpcion item = new ItemOpcion();
            item.setDescripcion(i.getDescripcion().trim());
            item.setOrden(i.getOrden());
            item.setOpcionRespuesta(opcion);
            opcion.getItems().add(item);
        }
    }

    /**
     * Actualiza los items reutilizando las filas existentes (por orden de aparicion) para no violar las
     * restricciones de unicidad al borrar y reinsertar en el mismo flush.
     */
    private void actualizarItems(OpcionRespuesta opcion, List<ItemOpcionDTO> nuevos) {
        List<ItemOpcion> existentes = opcion.getItems().stream()
                .sorted(Comparator.comparing(ItemOpcion::getOrden))
                .collect(Collectors.toList());
        List<ItemOpcionDTO> ordenados = nuevos.stream()
                .sorted(Comparator.comparing(ItemOpcionDTO::getOrden))
                .collect(Collectors.toList());
        int comunes = Math.min(existentes.size(), ordenados.size());
        for (int i = 0; i < comunes; i++) {
            existentes.get(i).setDescripcion(ordenados.get(i).getDescripcion().trim());
            existentes.get(i).setOrden(ordenados.get(i).getOrden());
        }
        for (int i = comunes; i < existentes.size(); i++) {
            opcion.getItems().remove(existentes.get(i));
        }
        cargarItems(opcion, ordenados.subList(comunes, ordenados.size()));
    }

    private boolean cambianLosItems(OpcionRespuesta opcion, OpcionRespuestaDTO dto) {
        if (dto.getOpciones() == null || opcion.getItems().size() != dto.getOpciones().size()) {
            return true;
        }
        Set<String> actuales = opcion.getItems().stream()
                .map(i -> i.getOrden() + "|" + i.getDescripcion().trim().toLowerCase())
                .collect(Collectors.toSet());
        Set<String> nuevos = dto.getOpciones().stream()
                .map(i -> i.getOrden() + "|" + i.getDescripcion().trim().toLowerCase())
                .collect(Collectors.toSet());
        return !actuales.equals(nuevos);
    }

    private boolean existeNombre(String nombre, Long idExcluido) {
        return opcionRespuestaDAO.buscar(nombre).stream()
                .anyMatch(o -> o.getNombre().equalsIgnoreCase(nombre)
                        && (idExcluido == null || !o.getIdOpcionRespuesta().equals(idExcluido)));
    }

    private OpcionRespuesta obtenerActiva(Long id) {
        OpcionRespuesta opcion = id == null ? null : opcionRespuestaDAO.buscarPorId(id);
        if (opcion == null || !Boolean.TRUE.equals(opcion.getActivo())) {
            throw new RecursoNoEncontradoException("No existe la opción de respuesta con id " + id + ".");
        }
        return opcion;
    }

    OpcionRespuestaDTO aDTO(OpcionRespuesta o) {
        OpcionRespuestaDTO dto = new OpcionRespuestaDTO();
        dto.setIdOpcionRespuesta(o.getIdOpcionRespuesta());
        dto.setNombre(o.getNombre());
        dto.setDescripcion(o.getDescripcion());
        dto.setOpciones(o.getItems().stream()
                .sorted(Comparator.comparing(ItemOpcion::getOrden))
                .map(i -> {
                    ItemOpcionDTO idto = new ItemOpcionDTO();
                    idto.setIdOpcion(i.getIdItemOpcion());
                    idto.setDescripcion(i.getDescripcion());
                    idto.setOrden(i.getOrden());
                    return idto;
                })
                .collect(Collectors.toList()));
        return dto;
    }
}
