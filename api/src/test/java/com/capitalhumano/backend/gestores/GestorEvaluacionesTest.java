package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.dao.ConsultorDAO;
import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dao.EvaluacionDAO;
import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.dto.CandidatoCuestionarioDTO;
import com.capitalhumano.backend.dto.EvaluacionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

class GestorEvaluacionesTest {

    private PuestoDAO puestoDAO;
    private CandidatoDAO candidatoDAO;
    private ConsultorDAO consultorDAO;
    private EvaluacionDAO evaluacionDAO;
    private CuestionarioDAO cuestionarioDAO;
    private GestorEvaluaciones gestor;
    private Puesto puesto;

    @BeforeEach
    void setUp() {
        puestoDAO = mock(PuestoDAO.class);
        candidatoDAO = mock(CandidatoDAO.class);
        consultorDAO = mock(ConsultorDAO.class);
        evaluacionDAO = mock(EvaluacionDAO.class);
        cuestionarioDAO = mock(CuestionarioDAO.class);
        gestor = new GestorEvaluaciones(puestoDAO, candidatoDAO, consultorDAO, evaluacionDAO, cuestionarioDAO);
        puesto = Fixtures.puestoEvaluable();
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(puesto);
        when(consultorDAO.buscarPorId("jperez")).thenReturn(Optional.of(Fixtures.consultor("jperez")));
        when(candidatoDAO.buscarPorNro("1")).thenReturn(Fixtures.candidato(1, "Gomez", "Ana"));
        when(candidatoDAO.buscarPorNro("2")).thenReturn(Fixtures.candidato(2, "Perez", "Luis"));
    }

    @Test
    void generaUnCuestionarioPorCandidatoConClavesDistintas() {
        List<CandidatoCuestionarioDTO> r = gestor.generarEvaluaciones(Fixtures.lista("1", "2", "1"), "DEV", "jperez");
        assertEquals(2, r.size());
        assertEquals(8, r.get(0).getClaveAcceso().length());
        assertNotEquals(r.get(0).getClaveAcceso(), r.get(1).getClaveAcceso());
        assertEquals("ACTIVO", r.get(0).getEstado());
        // 2 competencias x 1 factor x 2 preguntas = 4 preguntas -> 2 bloques (3 + 1)
        assertEquals(2, r.get(0).getBloquesTotales());
        verify(evaluacionDAO).guardar(any(Evaluacion.class));
    }

    @Test
    void validacionesDeEntrada() {
        assertThrows(ReglaNegocioException.class, () -> gestor.generarEvaluaciones(null, "DEV", "jperez"));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarEvaluaciones(List.of(), "DEV", "jperez"));
        assertThrows(RecursoNoEncontradoException.class,
                () -> gestor.generarEvaluaciones(Fixtures.lista("1"), "NO", "jperez"));
        assertThrows(RecursoNoEncontradoException.class,
                () -> gestor.generarEvaluaciones(Fixtures.lista("1"), "DEV", "otro"));
    }

    @Test
    void puestoInactivoONoEvaluableEsRechazado() {
        puesto.setActivo(false);
        assertThrows(ReglaNegocioException.class, () -> gestor.generarEvaluaciones(Fixtures.lista("1"), "DEV", "jperez"));
        puesto.setActivo(true);
        puesto.getCompetenciasRequeridas().get(0).getCompetencia().getFactores().get(0).getPreguntas().clear();
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> gestor.generarEvaluaciones(Fixtures.lista("1"), "DEV", "jperez"));
        assertEquals(1, ex.getDetalles().size());
    }

    @Test
    void candidatosInexistentesOConCuestionarioVigenteSonRechazados() {
        Candidato ocupado = Fixtures.candidato(3, "Ruiz", "Eva");
        Cuestionario vigente = new Cuestionario();
        vigente.setEstado(EstadoCuestionario.EN_PROCESO);
        ocupado.getCuestionarios().add(vigente);
        when(candidatoDAO.buscarPorNro("3")).thenReturn(ocupado);
        Candidato borrado = Fixtures.candidato(4, "Sosa", "Tomas");
        borrado.setEliminado(true);
        when(candidatoDAO.buscarPorNro("4")).thenReturn(borrado);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> gestor.generarEvaluaciones(Fixtures.lista("1", "3", "4", "9"), "DEV", "jperez"));
        assertEquals(3, ex.getDetalles().size());
    }

    @Test
    void candidatoConCuestionarioCompletoSiPuedeSerEvaluadoDeNuevo() {
        Candidato c = Fixtures.candidato(5, "Vera", "Ana");
        Cuestionario viejo = new Cuestionario();
        viejo.setEstado(EstadoCuestionario.COMPLETO);
        c.getCuestionarios().add(viejo);
        when(candidatoDAO.buscarPorNro("5")).thenReturn(c);
        assertEquals(1, gestor.generarEvaluaciones(Fixtures.lista("5"), "DEV", "jperez").size());
    }

    @Test
    void claveRepetidaSeRegeneraHastaSerUnica() {
        // La primera clave consultada "existe" y debe reintentarse.
        when(cuestionarioDAO.buscarPorClave(any())).thenReturn(new Cuestionario()).thenReturn(null);
        List<CandidatoCuestionarioDTO> r = gestor.generarEvaluaciones(Fixtures.lista("1"), "DEV", "jperez");
        assertEquals(1, r.size());
    }

    @Test
    void buscarEvaluacionesPorPuestoMapeaCantidades() {
        Evaluacion ev = new Evaluacion();
        ev.setIdEvaluacion(7L);
        ev.setFechaCreacion(LocalDateTime.now());
        ev.setCuestionarios(new java.util.ArrayList<>(List.of(new Cuestionario(), new Cuestionario())));
        Evaluacion sin = new Evaluacion();
        sin.setIdEvaluacion(8L);
        sin.setFechaCreacion(LocalDateTime.now());
        sin.setCuestionarios(null);
        when(evaluacionDAO.buscarPorPuesto("DEV")).thenReturn(List.of(ev, sin));
        List<EvaluacionDTO> r = gestor.buscarEvaluacionesPorPuesto("DEV");
        assertEquals(2, r.get(0).getCantidadCuestionarios());
        assertEquals(0, r.get(1).getCantidadCuestionarios());
        assertTrue(r.get(0).getCodigoPuesto().equals("DEV"));
    }
}
