package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.dao.EmpresaDAO;
import com.capitalhumano.backend.dao.EvaluacionDAO;
import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.dto.CompetenciaRequeridaDTO;
import com.capitalhumano.backend.dto.FiltroPuestoDTO;
import com.capitalhumano.backend.dto.PuestoDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

class GestorPuestosTest {

    private PuestoDAO puestoDAO;
    private EmpresaDAO empresaDAO;
    private CompetenciaDAO competenciaDAO;
    private EvaluacionDAO evaluacionDAO;
    private RegistradorAuditoria auditoria;
    private GestorPuestos gestor;

    @BeforeEach
    void setUp() {
        puestoDAO = mock(PuestoDAO.class);
        empresaDAO = mock(EmpresaDAO.class);
        competenciaDAO = mock(CompetenciaDAO.class);
        evaluacionDAO = mock(EvaluacionDAO.class);
        auditoria = mock(RegistradorAuditoria.class);
        gestor = new GestorPuestos(puestoDAO, empresaDAO, competenciaDAO, evaluacionDAO, auditoria);
        when(empresaDAO.buscarPorNombre("ACME")).thenReturn(Fixtures.empresa("ACME"));
        when(competenciaDAO.buscarPorCodigo("C1")).thenReturn(Fixtures.competencia("C1", "Comp 1"));
        when(competenciaDAO.buscarPorCodigo("C2")).thenReturn(Fixtures.competencia("C2", "Comp 2"));
    }

    private CompetenciaRequeridaDTO req(String cod, Double min) {
        CompetenciaRequeridaDTO c = new CompetenciaRequeridaDTO();
        c.setCodigoCompetencia(cod);
        c.setPuntajeMinimo(min);
        return c;
    }

    private PuestoDTO dto() {
        PuestoDTO d = new PuestoDTO();
        d.setCodigo("DEV");
        d.setNombre("Desarrollador");
        d.setDescripcion("desc");
        d.setEmpresa("ACME");
        d.setCaracteristicas(new ArrayList<>(List.of(req("C1", 6.0), req("C2", 7.5))));
        return d;
    }

    @Test
    void crearPuestoGuardaConCompetencias() {
        PuestoDTO r = gestor.crearPuesto(dto());
        assertEquals("DEV", r.getCodigo());
        assertEquals("ACME", r.getEmpresa());
        assertEquals(2, r.getCaracteristicas().size());
        verify(puestoDAO).guardar(any(Puesto.class));
    }

    @Test
    void crearPuestoConDatosInvalidosEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> gestor.crearPuesto(null));
        PuestoDTO vacio = new PuestoDTO();
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.crearPuesto(vacio));
        assertTrue(ex.getDetalles().size() >= 4);

        PuestoDTO malas = dto();
        malas.setCaracteristicas(new ArrayList<>(List.of(req("C1", 11.0), req("C1", 5.0), req(" ", 5.0), req("C2", null))));
        ReglaNegocioException ex2 = assertThrows(ReglaNegocioException.class, () -> gestor.crearPuesto(malas));
        assertTrue(ex2.getDetalles().size() >= 3);
    }

    @Test
    void crearPuestoConEmpresaOCompetenciaInexistenteDaNoEncontrado() {
        PuestoDTO d = dto();
        d.setEmpresa("NO");
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.crearPuesto(d));
        PuestoDTO d2 = dto();
        d2.setCaracteristicas(new ArrayList<>(List.of(req("ZZ", 5.0))));
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.crearPuesto(d2));
    }

    @Test
    void crearPuestoDuplicadoEsRechazado() {
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(Fixtures.puestoEvaluable());
        Puesto otro = Fixtures.puestoEvaluable();
        otro.setCodigo("OTRO");
        when(puestoDAO.buscar("", "DESARROLLADOR", "")).thenReturn(List.of(otro));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.crearPuesto(dto()));
        assertEquals(2, ex.getDetalles().size());
        verify(puestoDAO, never()).guardar(any());
    }

    @Test
    void actualizarCambiaDatosYCompetenciasSiNoHayEvaluaciones() {
        Puesto p = Fixtures.puestoEvaluable();
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(p);
        when(puestoDAO.tieneEvaluacionesAsociadas("DEV")).thenReturn(false);
        PuestoDTO d = dto();
        d.setNombre("Nuevo");
        PuestoDTO r = gestor.actualizarPuesto("DEV", d);
        assertEquals("NUEVO", r.getNombre());
        assertEquals(2, r.getCaracteristicas().size());
        verify(puestoDAO).actualizar(p);
    }

    @Test
    void actualizarConEvaluacionesNoPermiteCambiarCompetencias() {
        Puesto p = Fixtures.puestoEvaluable();
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(p);
        when(puestoDAO.tieneEvaluacionesAsociadas("DEV")).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> gestor.actualizarPuesto("DEV", dto()));

        // mismas competencias y minimos: solo cambia el nombre, se permite
        PuestoDTO igual = dto();
        igual.setCaracteristicas(new ArrayList<>(List.of(req("C1", 5.0), req("C2", 5.0))));
        igual.setNombre("Solo nombre");
        assertEquals("SOLO NOMBRE", gestor.actualizarPuesto("DEV", igual).getNombre());
    }

    @Test
    void actualizarValidacionesYNoEncontrado() {
        Puesto p = Fixtures.puestoEvaluable();
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(p);
        assertThrows(ReglaNegocioException.class, () -> gestor.actualizarPuesto("DEV", new PuestoDTO()));
        PuestoDTO empresaMala = dto();
        empresaMala.setEmpresa("NO");
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.actualizarPuesto("DEV", empresaMala));
        Puesto otro = Fixtures.puestoEvaluable();
        otro.setCodigo("OTRO");
        when(puestoDAO.buscar("", "DESARROLLADOR", "")).thenReturn(List.of(otro));
        assertThrows(ReglaNegocioException.class, () -> gestor.actualizarPuesto("DEV", dto()));
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.actualizarPuesto("NO", dto()));
    }

    @Test
    void bajaRespetaEvaluacionesYAudita() {
        Puesto p = Fixtures.puestoEvaluable();
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(p);
        when(puestoDAO.tieneEvaluacionesAsociadas("DEV")).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> gestor.darBajaPuesto("DEV", "u"));
        when(puestoDAO.tieneEvaluacionesAsociadas("DEV")).thenReturn(false);
        gestor.darBajaPuesto("DEV", "jperez");
        verify(puestoDAO).eliminar("DEV");
        verify(auditoria).registrar("jperez", "BAJA", "PUESTO", "DEV", "Baja lógica del puesto Desarrollador");
        p.setActivo(false);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.darBajaPuesto("DEV", "u"));
    }

    @Test
    void obtenerYListarEmpresas() {
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(Fixtures.puestoEvaluable());
        assertEquals("Desarrollador", gestor.obtenerPuesto("DEV").getNombre());
        when(empresaDAO.buscarTodas()).thenReturn(List.of(Fixtures.empresa("ACME")));
        assertEquals(List.of("ACME"), gestor.listarEmpresas());
    }

    @Test
    void buscarSinFiltroYConFiltroDeFechas() {
        Puesto p = Fixtures.puestoEvaluable();
        when(puestoDAO.buscar("", "", "")).thenReturn(List.of(p));
        assertEquals(1, gestor.buscarPuestos(null).size());

        Evaluacion ev = new Evaluacion();
        ev.setFechaCreacion(LocalDateTime.of(2026, 5, 10, 10, 0));
        when(evaluacionDAO.buscarPorPuesto("DEV")).thenReturn(List.of(ev));
        FiltroPuestoDTO dentro = new FiltroPuestoDTO();
        dentro.setFechaDesde(LocalDate.of(2026, 5, 1));
        dentro.setFechaHasta(LocalDate.of(2026, 5, 31));
        assertEquals(1, gestor.buscarPuestos(dentro).size());
        FiltroPuestoDTO fuera = new FiltroPuestoDTO();
        fuera.setFechaDesde(LocalDate.of(2026, 6, 1));
        assertTrue(gestor.buscarPuestos(fuera).isEmpty());
        FiltroPuestoDTO antes = new FiltroPuestoDTO();
        antes.setFechaHasta(LocalDate.of(2026, 4, 30));
        assertTrue(gestor.buscarPuestos(antes).isEmpty());
        Competencia unused = null;
    }
}
