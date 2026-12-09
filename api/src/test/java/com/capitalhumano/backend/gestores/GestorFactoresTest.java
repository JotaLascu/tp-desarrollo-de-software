package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CompetenciaDAO;
import com.capitalhumano.backend.dao.FactorDAO;
import com.capitalhumano.backend.dto.FactorDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

class GestorFactoresTest {

    private FactorDAO factorDAO;
    private CompetenciaDAO competenciaDAO;
    private RegistradorAuditoria auditoria;
    private GestorFactores gestor;
    private Competencia competencia;

    @BeforeEach
    void setUp() {
        factorDAO = mock(FactorDAO.class);
        competenciaDAO = mock(CompetenciaDAO.class);
        auditoria = mock(RegistradorAuditoria.class);
        gestor = new GestorFactores(factorDAO, competenciaDAO, auditoria);
        competencia = Fixtures.competencia("C1", "Comp");
        when(competenciaDAO.buscarPorCodigo("C1")).thenReturn(competencia);
    }

    private FactorDTO dto() {
        FactorDTO d = new FactorDTO();
        d.setCodigo("F1");
        d.setNombre("Factor uno");
        d.setNumeroOrden(1);
        d.setCodigoCompetencia("C1");
        return d;
    }

    @Test
    void altaCorrectaGuardaFactor() {
        FactorDTO r = gestor.darAltaFactor(dto());
        assertEquals("F1", r.getCodigo());
        assertEquals("C1", r.getCodigoCompetencia());
        assertTrue(r.getActivo());
        verify(factorDAO).guardar(any(Factor.class));
    }

    @Test
    void altaConCamposInvalidosEsRechazada() {
        assertThrows(ReglaNegocioException.class, () -> gestor.darAltaFactor(null));
        FactorDTO vacio = new FactorDTO();
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.darAltaFactor(vacio));
        assertTrue(ex.getDetalles().size() >= 4);
        FactorDTO ordenNegativo = dto();
        ordenNegativo.setNumeroOrden(0);
        assertThrows(ReglaNegocioException.class, () -> gestor.darAltaFactor(ordenNegativo));
    }

    @Test
    void altaConCompetenciaInexistenteOInactivaDaNoEncontrado() {
        FactorDTO d = dto();
        d.setCodigoCompetencia("NO");
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.darAltaFactor(d));
        competencia.setActivo(false);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.darAltaFactor(dto()));
    }

    @Test
    void altaConDuplicadosEsRechazada() {
        Factor otro = Fixtures.factor(competencia, "F9", 1, 0, Fixtures.opcionLikert());
        otro.setNombre("factor UNO");
        when(factorDAO.buscarPorCodigo("F1")).thenReturn(otro);
        when(factorDAO.buscar("", "Factor uno")).thenReturn(List.of(otro));
        when(factorDAO.buscarPorCompetencia("C1")).thenReturn(List.of(otro));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.darAltaFactor(dto()));
        assertEquals(3, ex.getDetalles().size());
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void modificarActualizaFactor() {
        Factor f = Fixtures.factor(competencia, "F1", 1, 0, Fixtures.opcionLikert());
        when(factorDAO.buscarPorCodigo("F1")).thenReturn(f);
        FactorDTO d = dto();
        d.setNombre("Nuevo nombre");
        d.setNumeroOrden(2);
        FactorDTO r = gestor.modificarFactor("F1", d);
        assertEquals("Nuevo nombre", r.getNombre());
        assertEquals(2, r.getNumeroOrden());
        verify(factorDAO).actualizar(f);
    }

    @Test
    void modificarConDatosInvalidosOConflictosEsRechazado() {
        Factor f = Fixtures.factor(competencia, "F1", 1, 0, Fixtures.opcionLikert());
        Factor otro = Fixtures.factor(competencia, "F2", 2, 0, Fixtures.opcionLikert());
        otro.setNombre("Repetido");
        when(factorDAO.buscarPorCodigo("F1")).thenReturn(f);
        when(factorDAO.buscar("", "Repetido")).thenReturn(List.of(otro));
        when(factorDAO.buscarPorCompetencia("C1")).thenReturn(List.of(f, otro));

        FactorDTO invalido = new FactorDTO();
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarFactor("F1", invalido));

        FactorDTO conflicto = dto();
        conflicto.setNombre("Repetido");
        conflicto.setNumeroOrden(2);
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> gestor.modificarFactor("F1", conflicto));
        assertEquals(2, ex.getDetalles().size());
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.modificarFactor("NO", dto()));
    }

    @Test
    void bajaDesactivaYAuditaSiNoTienePreguntasActivas() {
        Factor f = Fixtures.factor(competencia, "F1", 1, 0, Fixtures.opcionLikert());
        when(factorDAO.buscarPorCodigo("F1")).thenReturn(f);
        gestor.darBajaFactor("F1", "jperez");
        verify(factorDAO).desactivar("F1");
        verify(auditoria).registrar(anyString(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void bajaConPreguntasActivasEsRechazada() {
        Factor f = Fixtures.factor(competencia, "F1", 1, 2, Fixtures.opcionLikert());
        when(factorDAO.buscarPorCodigo("F1")).thenReturn(f);
        assertThrows(ReglaNegocioException.class, () -> gestor.darBajaFactor("F1", "u"));
        verify(factorDAO, never()).desactivar(anyString());
    }

    @Test
    void buscarDevuelveDTOsYTolerarNulos() {
        Factor f = Fixtures.factor(competencia, "F1", 1, 0, Fixtures.opcionLikert());
        when(factorDAO.buscar("", "")).thenReturn(List.of(f));
        List<FactorDTO> r = gestor.buscarFactores(null, null);
        assertEquals(1, r.size());
        assertEquals("C1", r.get(0).getCodigoCompetencia());
    }
}
