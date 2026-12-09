package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dao.ResultadoDAO;
import com.capitalhumano.backend.dto.CandidatoCuestionarioDTO;
import com.capitalhumano.backend.dto.PreguntaBloqueDTO;
import com.capitalhumano.backend.dto.RespuestaDTO;
import com.capitalhumano.backend.dto.ResultadoDTO;
import com.capitalhumano.backend.entidades.BloqueCuestionario;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.entidades.PreguntaSeleccionada;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.entidades.Resultado;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.patrones.builder.CuestionarioBuilder;

class GestorCuestionarioTest {

    private CuestionarioDAO cuestionarioDAO;
    private ResultadoDAO resultadoDAO;
    private GestorCuestionario gestor;
    private Puesto puesto;
    private Cuestionario cuestionario;

    @BeforeEach
    void setUp() {
        cuestionarioDAO = mock(CuestionarioDAO.class);
        resultadoDAO = mock(ResultadoDAO.class);
        gestor = new GestorCuestionario(cuestionarioDAO, resultadoDAO);
        puesto = Fixtures.puestoEvaluable();
        Evaluacion ev = new Evaluacion(puesto, Fixtures.consultor("jperez"));
        List<Pregunta> preguntas = new java.util.ArrayList<>();
        puesto.getCompetenciasRequeridas().forEach(cr -> cr.getCompetencia().getFactores()
                .forEach(f -> preguntas.addAll(f.getPreguntas().subList(0, 2))));
        cuestionario = new CuestionarioBuilder(new Random(1))
                .paraCandidato(Fixtures.candidato(1, "Gomez", "Ana"))
                .paraEvaluacion(ev)
                .conTiempoMaximo(60)
                .conPreguntasDisponibles(preguntas)
                .armarBloquesAleatorios(2)
                .generarClaveAcceso()
                .build();
        cuestionario.setIdCuestionario(1L);
        long id = 100;
        for (BloqueCuestionario b : cuestionario.getBloques()) {
            for (PreguntaSeleccionada ps : b.getPreguntasSeleccionadas()) {
                ps.setIdPreguntaSeleccionada(id++);
            }
        }
        when(cuestionarioDAO.buscarPorClave(cuestionario.getClaveAcceso())).thenReturn(cuestionario);
        when(cuestionarioDAO.buscarPorId(1L)).thenReturn(cuestionario);
    }

    private void enProceso() {
        cuestionario.iniciar();
    }

    private void responderBloqueActual() {
        for (PreguntaBloqueDTO p : gestor.obtenerBloqueActual(1L)) {
            RespuestaDTO r = new RespuestaDTO();
            r.setIdPreguntaSeleccionada(p.getIdPreguntaSeleccionada());
            r.setIdOpcion(p.getOpciones().get(4).getIdOpcion());
            when(cuestionarioDAO.buscarPorPreguntaSeleccionada(p.getIdPreguntaSeleccionada())).thenReturn(cuestionario);
            gestor.guardarRespuesta(r);
        }
    }

    @Test
    void iniciarPasaAEnProcesoYCuentaAccesos() {
        CandidatoCuestionarioDTO r = gestor.iniciarCuestionario(cuestionario.getClaveAcceso());
        assertEquals("EN_PROCESO", r.getEstado());
        assertEquals(2, r.getBloquesTotales());
        assertEquals(1, cuestionario.getCantidadAccesos());
        assertNotNull(cuestionario.getFechaInicio());
        // reingreso: sigue EN_PROCESO y suma acceso
        gestor.iniciarCuestionario(cuestionario.getClaveAcceso());
        assertEquals(2, cuestionario.getCantidadAccesos());
        verify(cuestionarioDAO, org.mockito.Mockito.times(2)).actualizar(cuestionario);
    }

    @Test
    void iniciarRechazaClaveInexistenteYEstadosTerminales() {
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.iniciarCuestionario("NOEXISTE"));
        cuestionario.setEstado(EstadoCuestionario.COMPLETO);
        assertThrows(ReglaNegocioException.class, () -> gestor.iniciarCuestionario(cuestionario.getClaveAcceso()));
        cuestionario.setEstado(EstadoCuestionario.INCOMPLETO);
        assertThrows(ReglaNegocioException.class, () -> gestor.iniciarCuestionario(cuestionario.getClaveAcceso()));
        cuestionario.setEstado(EstadoCuestionario.SIN_CONTESTAR);
        assertThrows(ReglaNegocioException.class, () -> gestor.iniciarCuestionario(cuestionario.getClaveAcceso()));
    }

    @Test
    void iniciarVenceElCuestionarioSiPasoElTiempoOSuperoAccesos() {
        cuestionario.setFechaEstado(LocalDateTime.now().minusDays(30));
        assertThrows(ReglaNegocioException.class, () -> gestor.iniciarCuestionario(cuestionario.getClaveAcceso()));
        assertEquals(EstadoCuestionario.SIN_CONTESTAR, cuestionario.getEstado());
        verify(cuestionarioDAO).actualizar(cuestionario);

        cuestionario.setEstado(EstadoCuestionario.ACTIVO);
        cuestionario.setFechaEstado(LocalDateTime.now());
        cuestionario.setCantidadAccesos(3);
        assertThrows(ReglaNegocioException.class, () -> gestor.iniciarCuestionario(cuestionario.getClaveAcceso()));
        assertEquals(EstadoCuestionario.ACTIVO, cuestionario.getEstado());
    }

    @Test
    void bloqueActualMuestraPreguntasSinPonderacionesYCompletoDevuelveVacio() {
        enProceso();
        List<PreguntaBloqueDTO> bloque = gestor.obtenerBloqueActual(1L);
        assertEquals(2, bloque.size());
        assertEquals(5, bloque.get(0).getOpciones().size());
        assertTrue(bloque.get(0).getOrden() < bloque.get(1).getOrden());
        cuestionario.getBloques().forEach(b -> b.setCompletado(true));
        assertTrue(gestor.obtenerBloqueActual(1L).isEmpty());
    }

    @Test
    void operarSobreCuestionarioNoEnProcesoOInexistenteFalla() {
        assertThrows(ReglaNegocioException.class, () -> gestor.obtenerBloqueActual(1L));
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.obtenerBloqueActual(99L));
    }

    @Test
    void siSeAgotoElTiempoElCuestionarioPasaAIncompleto() {
        enProceso();
        cuestionario.setFechaInicio(LocalDateTime.now().minusMinutes(120));
        assertThrows(ReglaNegocioException.class, () -> gestor.obtenerBloqueActual(1L));
        assertEquals(EstadoCuestionario.INCOMPLETO, cuestionario.getEstado());
        verify(cuestionarioDAO).actualizar(cuestionario);
    }

    @Test
    void guardarRespuestaValidaPertenenciaYOpcion() {
        enProceso();
        assertThrows(ReglaNegocioException.class, () -> gestor.guardarRespuesta(null));
        RespuestaDTO sinOpcion = new RespuestaDTO();
        sinOpcion.setIdPreguntaSeleccionada(100L);
        assertThrows(ReglaNegocioException.class, () -> gestor.guardarRespuesta(sinOpcion));

        RespuestaDTO inexistente = new RespuestaDTO();
        inexistente.setIdPreguntaSeleccionada(555L);
        inexistente.setIdOpcion(11L);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.guardarRespuesta(inexistente));

        // pregunta del segundo bloque mientras se responde el primero
        Long delSegundo = cuestionario.getBloques().get(1).getPreguntasSeleccionadas().get(0).getIdPreguntaSeleccionada();
        when(cuestionarioDAO.buscarPorPreguntaSeleccionada(delSegundo)).thenReturn(cuestionario);
        RespuestaDTO fueraDeBloque = new RespuestaDTO();
        fueraDeBloque.setIdPreguntaSeleccionada(delSegundo);
        fueraDeBloque.setIdOpcion(11L);
        assertThrows(ReglaNegocioException.class, () -> gestor.guardarRespuesta(fueraDeBloque));

        // opcion que no corresponde
        Long delPrimero = cuestionario.getBloques().get(0).getPreguntasSeleccionadas().get(0).getIdPreguntaSeleccionada();
        when(cuestionarioDAO.buscarPorPreguntaSeleccionada(delPrimero)).thenReturn(cuestionario);
        RespuestaDTO opcionAjena = new RespuestaDTO();
        opcionAjena.setIdPreguntaSeleccionada(delPrimero);
        opcionAjena.setIdOpcion(9999L);
        assertThrows(ReglaNegocioException.class, () -> gestor.guardarRespuesta(opcionAjena));
    }

    @Test
    void responderPuedeReemplazarUnaRespuestaPrevia() {
        enProceso();
        PreguntaSeleccionada ps = cuestionario.getBloques().get(0).getPreguntasSeleccionadas().get(0);
        when(cuestionarioDAO.buscarPorPreguntaSeleccionada(ps.getIdPreguntaSeleccionada())).thenReturn(cuestionario);
        RespuestaDTO r = new RespuestaDTO();
        r.setIdPreguntaSeleccionada(ps.getIdPreguntaSeleccionada());
        r.setIdOpcion(11L);
        gestor.guardarRespuesta(r);
        r.setIdOpcion(12L);
        gestor.guardarRespuesta(r);
        assertEquals(12L, ps.getRespuesta().getItemOpcion().getIdItemOpcion());
    }

    @Test
    void avanzarExigeBloqueCompletoYIndicaSiQuedanBloques() {
        enProceso();
        assertThrows(ReglaNegocioException.class, () -> gestor.avanzarBloque(1L));
        responderBloqueActual();
        assertTrue(gestor.avanzarBloque(1L));
        responderBloqueActual();
        assertFalse(gestor.avanzarBloque(1L));
        assertFalse(gestor.avanzarBloque(1L)); // ya no hay bloque actual
    }

    @Test
    void finalizarExigeBloquesCompletosYCalculaResultado() {
        puesto.getCompetenciasRequeridas().forEach(cr -> cr.setPuntajeMinimo(1.0));
        enProceso();
        assertThrows(ReglaNegocioException.class, () -> gestor.finalizarCuestionario(1L));
        responderBloqueActual();
        gestor.avanzarBloque(1L);
        responderBloqueActual();
        gestor.avanzarBloque(1L);

        ResultadoDTO r = gestor.finalizarCuestionario(1L);

        assertEquals(EstadoCuestionario.COMPLETO, cuestionario.getEstado());
        // Fixtures: cada item pondera 2.0, asi que cada factor suma (2.0 + 2.0) / 2 = 2.0
        assertEquals(2.0, r.getPuntajeTotal());
        assertTrue(r.getAprobado());
        verify(resultadoDAO).guardar(any(Resultado.class));
        assertEquals(2, cuestionario.getResultado().getResultadosCompetencia().size());
    }

    @Test
    void finalizarConPuntajeBajoNoAprueba() {
        puesto.getCompetenciasRequeridas().forEach(cr -> cr.setPuntajeMinimo(10.0));
        enProceso();
        for (BloqueCuestionario b : cuestionario.getBloques()) {
            for (PreguntaBloqueDTO p : gestor.obtenerBloqueActual(1L)) {
                RespuestaDTO r = new RespuestaDTO();
                r.setIdPreguntaSeleccionada(p.getIdPreguntaSeleccionada());
                r.setIdOpcion(p.getOpciones().get(0).getIdOpcion());
                when(cuestionarioDAO.buscarPorPreguntaSeleccionada(p.getIdPreguntaSeleccionada())).thenReturn(cuestionario);
                gestor.guardarRespuesta(r);
            }
            gestor.avanzarBloque(1L);
        }
        // las ponderaciones son 2.0 por opcion: 2 preguntas x 2.0 / 2 = 2.0 por factor
        ResultadoDTO r = gestor.finalizarCuestionario(1L);
        assertEquals(2.0, r.getPuntajeTotal());
        assertFalse(r.getAprobado());
    }

    @Test
    void procesarVencimientosSoloVenceLosQuePasaronElPlazo() {
        Cuestionario vencido = new Cuestionario();
        vencido.setEstado(EstadoCuestionario.EN_PROCESO);
        vencido.setFechaInicio(LocalDateTime.now().minusHours(5));
        vencido.setTiempoMaximo(60);
        Cuestionario vigente = new Cuestionario();
        vigente.setEstado(EstadoCuestionario.ACTIVO);
        vigente.setFechaEstado(LocalDateTime.now());
        Cuestionario activoViejo = new Cuestionario();
        activoViejo.setEstado(EstadoCuestionario.ACTIVO);
        activoViejo.setFechaEstado(LocalDateTime.now().minusDays(30));
        when(cuestionarioDAO.buscarNoFinalizados()).thenReturn(List.of(vencido, vigente, activoViejo));

        gestor.procesarVencimientos();

        assertEquals(EstadoCuestionario.INCOMPLETO, vencido.getEstado());
        assertEquals(EstadoCuestionario.ACTIVO, vigente.getEstado());
        assertEquals(EstadoCuestionario.SIN_CONTESTAR, activoViejo.getEstado());
        verify(cuestionarioDAO, never()).actualizar(vigente);
    }
}
