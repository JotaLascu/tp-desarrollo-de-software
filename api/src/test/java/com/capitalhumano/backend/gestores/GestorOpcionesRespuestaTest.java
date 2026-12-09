package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.OpcionRespuestaDAO;
import com.capitalhumano.backend.dto.ItemOpcionDTO;
import com.capitalhumano.backend.dto.OpcionRespuestaDTO;
import com.capitalhumano.backend.entidades.OpcionRespuesta;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

class GestorOpcionesRespuestaTest {

    private OpcionRespuestaDAO dao;
    private RegistradorAuditoria auditoria;
    private GestorOpcionesRespuesta gestor;

    @BeforeEach
    void setUp() {
        dao = mock(OpcionRespuestaDAO.class);
        auditoria = mock(RegistradorAuditoria.class);
        gestor = new GestorOpcionesRespuesta(dao, auditoria);
    }

    private ItemOpcionDTO item(String d, Integer o) {
        ItemOpcionDTO i = new ItemOpcionDTO();
        i.setDescripcion(d);
        i.setOrden(o);
        return i;
    }

    private OpcionRespuestaDTO dto(ItemOpcionDTO... items) {
        OpcionRespuestaDTO d = new OpcionRespuestaDTO();
        d.setNombre("Escala");
        d.setDescripcion("desc");
        d.setOpciones(new ArrayList<>(List.of(items)));
        return d;
    }

    @Test
    void crearGuardaConItemsOrdenados() {
        OpcionRespuestaDTO r = gestor.crearOpcionRespuesta(dto(item("Alto", 2), item("Bajo", 1)));
        assertEquals("Escala", r.getNombre());
        assertEquals("Bajo", r.getOpciones().get(0).getDescripcion());
        verify(dao).guardar(any(OpcionRespuesta.class));
    }

    @Test
    void crearConDatosInvalidosEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> gestor.crearOpcionRespuesta(null));
        assertThrows(ReglaNegocioException.class, () -> gestor.crearOpcionRespuesta(dto(item("A", 1))));
        OpcionRespuestaDTO sinNombre = dto(item("A", 1), item("B", 2));
        sinNombre.setNombre(" ");
        assertThrows(ReglaNegocioException.class, () -> gestor.crearOpcionRespuesta(sinNombre));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.crearOpcionRespuesta(
                dto(item("A", 1), item("a", 1), item("", 0), item("C", null))));
        assertTrue(ex.getDetalles().size() >= 4);
        verify(dao, never()).guardar(any());
    }

    @Test
    void crearConNombreExistenteEsRechazado() {
        OpcionRespuesta existente = Fixtures.opcionLikert();
        existente.setNombre("escala");
        when(dao.buscar("Escala")).thenReturn(List.of(existente));
        assertThrows(ReglaNegocioException.class, () -> gestor.crearOpcionRespuesta(dto(item("A", 1), item("B", 2))));
    }

    @Test
    void modificarSoloNombreCuandoEstaEnUso() {
        OpcionRespuesta o = Fixtures.opcionLikert();
        when(dao.buscarPorId(1L)).thenReturn(o);
        when(dao.estaEnUso(1L)).thenReturn(true);
        OpcionRespuestaDTO mismosItems = dto(item("Nivel 1", 1), item("Nivel 2", 2), item("Nivel 3", 3),
                item("Nivel 4", 4), item("Nivel 5", 5));
        mismosItems.setNombre("Nuevo nombre");
        assertEquals("Nuevo nombre", gestor.modificarOpcionRespuesta(1L, mismosItems).getNombre());
        verify(dao).actualizar(o);

        OpcionRespuestaDTO otrosItems = dto(item("X", 1), item("Y", 2));
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarOpcionRespuesta(1L, otrosItems));
    }

    @Test
    void modificarItemsCuandoNoEstaEnUsoReutilizaYAgrega() {
        OpcionRespuesta o = Fixtures.opcionLikert();
        when(dao.buscarPorId(1L)).thenReturn(o);
        when(dao.estaEnUso(1L)).thenReturn(false);
        // menos items: se eliminan los sobrantes
        OpcionRespuestaDTO r = gestor.modificarOpcionRespuesta(1L, dto(item("Poco", 1), item("Mucho", 2)));
        assertEquals(2, r.getOpciones().size());
        assertEquals("Poco", r.getOpciones().get(0).getDescripcion());
        // mas items: se agregan
        OpcionRespuestaDTO r2 = gestor.modificarOpcionRespuesta(1L,
                dto(item("A", 1), item("B", 2), item("C", 3)));
        assertEquals(3, r2.getOpciones().size());
    }

    @Test
    void modificarConNombreDeOtraOEnInexistenteFalla() {
        OpcionRespuesta o = Fixtures.opcionLikert();
        OpcionRespuesta otra = Fixtures.opcionLikert();
        otra.setIdOpcionRespuesta(2L);
        otra.setNombre("Escala");
        when(dao.buscarPorId(1L)).thenReturn(o);
        when(dao.buscar("Escala")).thenReturn(List.of(otra));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.modificarOpcionRespuesta(1L, dto(item("A", 1), item("B", 2))));
        assertThrows(RecursoNoEncontradoException.class,
                () -> gestor.modificarOpcionRespuesta(99L, dto(item("A", 1), item("B", 2))));
        assertThrows(RecursoNoEncontradoException.class,
                () -> gestor.modificarOpcionRespuesta(null, dto(item("A", 1), item("B", 2))));
    }

    @Test
    void eliminarAuditaYRespetaUso() {
        OpcionRespuesta o = Fixtures.opcionLikert();
        when(dao.buscarPorId(1L)).thenReturn(o);
        when(dao.estaEnUso(1L)).thenReturn(false);
        gestor.eliminarOpcionRespuesta(1L, "jperez");
        verify(dao).eliminar(1L);
        verify(auditoria).registrar("jperez", "BAJA", "OPCION_RESPUESTA", "1",
                "Baja lógica de la opción de respuesta " + o.getNombre());

        when(dao.estaEnUso(1L)).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> gestor.eliminarOpcionRespuesta(1L, "u"));
        o.setActivo(false);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.eliminarOpcionRespuesta(1L, "u"));
        verify(dao, never()).eliminar(2L);
        verify(dao, never()).estaEnUso(2L);
    }

    @Test
    void buscarMapeaOpciones() {
        when(dao.buscar("")).thenReturn(List.of(Fixtures.opcionLikert()));
        List<OpcionRespuestaDTO> r = gestor.buscarOpcionesRespuesta(null);
        assertEquals(1, r.size());
        assertEquals(5, r.get(0).getOpciones().size());
    }
}
