package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.dto.CompetenciaDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.CompetenciaActitudinal;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

class GestorCompetenciasTest {

    private CompetenciaDAO dao;
    private RegistradorAuditoria auditoria;
    private GestorCompetencias gestor;

    @BeforeEach
    void setUp() {
        dao = mock(CompetenciaDAO.class);
        auditoria = mock(RegistradorAuditoria.class);
        gestor = new GestorCompetencias(dao, auditoria);
    }

    private CompetenciaDTO dtoTecnica() {
        CompetenciaDTO d = new CompetenciaDTO();
        d.setCodigo("JAVA");
        d.setNombre("Java avanzado");
        d.setDescripcion("desc");
        d.setTipoCompetencia("tecnica");
        d.setTecnologia("Java 21");
        return d;
    }

    @Test
    void altaTecnicaGuardaYDevuelveDTO() {
        CompetenciaDTO r = gestor.darAltaCompetencia(dtoTecnica());
        assertEquals("TECNICA", r.getTipoCompetencia());
        assertEquals("Java 21", r.getTecnologia());
        assertTrue(r.getActivo());
        verify(dao).guardar(any(Competencia.class));
    }

    @Test
    void altaActitudinalGuardaComportamiento() {
        CompetenciaDTO d = new CompetenciaDTO();
        d.setCodigo("EQ");
        d.setNombre("Trabajo en equipo");
        d.setTipoCompetencia("ACTITUDINAL");
        d.setComportamiento("Colabora con otros");
        CompetenciaDTO r = gestor.darAltaCompetencia(d);
        assertEquals("ACTITUDINAL", r.getTipoCompetencia());
        assertEquals("Colabora con otros", r.getComportamiento());
    }

    @Test
    void altaConDatosInvalidosAcumulaErrores() {
        CompetenciaDTO d = new CompetenciaDTO();
        d.setTipoCompetencia("OTRA");
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.darAltaCompetencia(d));
        assertTrue(ex.getDetalles().size() >= 3);
        verify(dao, never()).guardar(any());

        assertThrows(ReglaNegocioException.class, () -> gestor.darAltaCompetencia(null));

        CompetenciaDTO sinTecnologia = dtoTecnica();
        sinTecnologia.setTecnologia(" ");
        assertThrows(ReglaNegocioException.class, () -> gestor.darAltaCompetencia(sinTecnologia));

        CompetenciaDTO sinComportamiento = dtoTecnica();
        sinComportamiento.setTipoCompetencia("ACTITUDINAL");
        assertThrows(ReglaNegocioException.class, () -> gestor.darAltaCompetencia(sinComportamiento));
    }

    @Test
    void altaConCodigoONombreDuplicadoEsRechazada() {
        when(dao.buscarPorCodigo("JAVA")).thenReturn(Fixtures.competencia("JAVA", "x"));
        when(dao.buscar("JAVA AVANZADO")).thenReturn(List.of(Fixtures.competencia("OTRO", "java AVANZADO")));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> gestor.darAltaCompetencia(dtoTecnica()));
        assertEquals(2, ex.getDetalles().size());
        verify(dao, never()).guardar(any());
    }

    @Test
    void modificarActualizaCamposDeCompetenciaTecnica() {
        Competencia existente = Fixtures.competencia("JAVA", "Java");
        when(dao.buscarPorCodigo("JAVA")).thenReturn(existente);
        CompetenciaDTO d = dtoTecnica();
        d.setNombre("Java 2");
        d.setTecnologia("Kotlin");
        CompetenciaDTO r = gestor.modificarCompetencia("JAVA", d);
        assertEquals("JAVA 2", r.getNombre());
        assertEquals("Kotlin", r.getTecnologia());
        verify(dao).actualizar(existente);
    }

    @Test
    void modificarActitudinalYValidaciones() {
        CompetenciaActitudinal act = new CompetenciaActitudinal();
        act.setCodigo("EQ");
        act.setNombre("Equipo");
        act.setActivo(true);
        when(dao.buscarPorCodigo("EQ")).thenReturn(act);
        CompetenciaDTO d = new CompetenciaDTO();
        d.setNombre("Equipo 2");
        d.setComportamiento("Escucha");
        assertEquals("Escucha", gestor.modificarCompetencia("EQ", d).getComportamiento());

        CompetenciaDTO sinComp = new CompetenciaDTO();
        sinComp.setNombre("x");
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarCompetencia("EQ", sinComp));

        CompetenciaDTO otroTipo = new CompetenciaDTO();
        otroTipo.setNombre("x");
        otroTipo.setTipoCompetencia("TECNICA");
        otroTipo.setComportamiento("c");
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarCompetencia("EQ", otroTipo));
    }

    @Test
    void modificarConNombreDeOtraCompetenciaEsRechazado() {
        Competencia existente = Fixtures.competencia("JAVA", "Java");
        when(dao.buscarPorCodigo("JAVA")).thenReturn(existente);
        when(dao.buscar("REPETIDO")).thenReturn(List.of(Fixtures.competencia("OTRA", "Repetido")));
        CompetenciaDTO d = dtoTecnica();
        d.setNombre("Repetido");
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarCompetencia("JAVA", d));
    }

    @Test
    void modificarOBajaDeCompetenciaInexistenteDaNoEncontrado() {
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.modificarCompetencia("NO", dtoTecnica()));
        Competencia inactiva = Fixtures.competencia("X", "x");
        inactiva.setActivo(false);
        when(dao.buscarPorCodigo("X")).thenReturn(inactiva);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.darBajaCompetencia("X", "u"));
    }

    @Test
    void bajaDesactivaYAudita() {
        Competencia c = Fixtures.competencia("JAVA", "Java");
        when(dao.buscarPorCodigo("JAVA")).thenReturn(c);
        when(dao.estaEnUso("JAVA")).thenReturn(false);
        gestor.darBajaCompetencia("JAVA", "jperez");
        verify(dao).desactivar("JAVA");
        verify(auditoria).registrar(eq("jperez"), eq("BAJA"), eq("COMPETENCIA"), eq("JAVA"), anyString());
    }

    @Test
    void bajaDeCompetenciaEnUsoEsRechazada() {
        when(dao.buscarPorCodigo("JAVA")).thenReturn(Fixtures.competencia("JAVA", "Java"));
        when(dao.estaEnUso("JAVA")).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> gestor.darBajaCompetencia("JAVA", "u"));
        verify(dao, never()).desactivar(anyString());
    }

    @Test
    void buscarMapeaResultadosYTolereNombreNulo() {
        when(dao.buscar("")).thenReturn(List.of(Fixtures.competencia("A", "Alfa")));
        List<CompetenciaDTO> r = gestor.buscarCompetencias(null);
        assertEquals(1, r.size());
        assertEquals("Alfa", r.get(0).getNombre());
    }
}
