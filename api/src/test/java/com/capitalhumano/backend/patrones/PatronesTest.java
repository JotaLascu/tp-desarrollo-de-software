package com.capitalhumano.backend.patrones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dto.ResultadoValidacionDTO;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.infraestructura.ServicioIA;
import com.capitalhumano.backend.infraestructura.ServicioLDAP;
import com.capitalhumano.backend.patrones.adapter.AdaptadorLDAP;
import com.capitalhumano.backend.patrones.builder.CuestionarioBuilder;
import com.capitalhumano.backend.patrones.state.EstadoActivo;
import com.capitalhumano.backend.patrones.state.EstadoCompleto;
import com.capitalhumano.backend.patrones.state.EstadoCuestionarioState;
import com.capitalhumano.backend.patrones.state.EstadoEnProceso;
import com.capitalhumano.backend.patrones.state.EstadoIncompleto;
import com.capitalhumano.backend.patrones.state.EstadoSinContestar;

class PatronesTest {

    // ------------------------------------------------------------------ STATE

    @Test
    void estadoActivoIniciaYVence() {
        Cuestionario c = new Cuestionario();
        assertTrue(c.getEstadoState().puedeIniciar());
        c.iniciar();
        assertEquals(EstadoCuestionario.EN_PROCESO, c.getEstado());
        assertNotNull(c.getFechaInicio());

        Cuestionario v = new Cuestionario();
        v.vencer();
        assertEquals(EstadoCuestionario.SIN_CONTESTAR, v.getEstado());
    }

    @Test
    void estadoEnProcesoRegistraFinalizaYVence() {
        Cuestionario c = new Cuestionario();
        c.iniciar();
        c.registrarRespuesta();
        assertEquals(EstadoCuestionario.EN_PROCESO, c.getEstado());
        assertFalse(c.getEstadoState().puedeIniciar());
        c.finalizar();
        assertEquals(EstadoCuestionario.COMPLETO, c.getEstado());
        assertNotNull(c.getFechaFin());

        Cuestionario v = new Cuestionario();
        v.iniciar();
        v.vencer();
        assertEquals(EstadoCuestionario.INCOMPLETO, v.getEstado());
    }

    @Test
    void estadosTerminalesRechazanTodaOperacion() {
        for (EstadoCuestionario e : List.of(EstadoCuestionario.COMPLETO, EstadoCuestionario.INCOMPLETO,
                EstadoCuestionario.SIN_CONTESTAR)) {
            Cuestionario c = new Cuestionario();
            c.setEstado(e);
            assertThrows(ReglaNegocioException.class, c::iniciar);
            assertThrows(ReglaNegocioException.class, c::registrarRespuesta);
            assertThrows(ReglaNegocioException.class, c::vencer);
            assertThrows(ReglaNegocioException.class, c::finalizar);
        }
        Cuestionario activo = new Cuestionario();
        assertThrows(ReglaNegocioException.class, activo::finalizar);
        assertThrows(ReglaNegocioException.class, activo::registrarRespuesta);
    }

    @Test
    void factoryResuelveElEstadoConcretoYSusCodigos() {
        assertTrue(EstadoCuestionarioState.desde(EstadoCuestionario.ACTIVO) instanceof EstadoActivo);
        assertTrue(EstadoCuestionarioState.desde(EstadoCuestionario.EN_PROCESO) instanceof EstadoEnProceso);
        assertTrue(EstadoCuestionarioState.desde(EstadoCuestionario.COMPLETO) instanceof EstadoCompleto);
        assertTrue(EstadoCuestionarioState.desde(EstadoCuestionario.INCOMPLETO) instanceof EstadoIncompleto);
        assertTrue(EstadoCuestionarioState.desde(EstadoCuestionario.SIN_CONTESTAR) instanceof EstadoSinContestar);
        assertTrue(EstadoCuestionarioState.desde(null) instanceof EstadoActivo);
        assertEquals("SIN_CONTESTAR", new EstadoSinContestar().getCodigo());
    }

    // ------------------------------------------------------------------ BUILDER

    private List<Pregunta> preguntas(int n) {
        List<Pregunta> l = new ArrayList<>();
        var op = Fixtures.opcionLikert();
        var f = Fixtures.factor(Fixtures.competencia("C", "C"), "F", 1, 0, op);
        for (int i = 0; i < n; i++) {
            l.add(Fixtures.pregunta(f, op, "P" + i));
        }
        return l;
    }

    @Test
    void builderArmaBloquesClaveYTiempo() {
        Cuestionario c = new CuestionarioBuilder(new Random(7))
                .paraCandidato(Fixtures.candidato(1, "G", "A"))
                .paraEvaluacion(new Evaluacion())
                .conTiempoMaximo(45)
                .conPreguntasDisponibles(preguntas(7))
                .armarBloquesAleatorios(3)
                .generarClaveAcceso()
                .build();
        assertEquals(3, c.getBloques().size());
        assertEquals(3, c.getBloques().get(0).getPreguntasSeleccionadas().size());
        assertEquals(1, c.getBloques().get(2).getPreguntasSeleccionadas().size());
        assertEquals(45, c.getTiempoMaximo());
        assertEquals(8, c.getClaveAcceso().length());
        assertTrue(c.getClaveAcceso().matches("[A-Z0-9]{8}"));
        assertEquals(EstadoCuestionario.ACTIVO, c.getEstado());
        assertEquals(0, c.getCantidadAccesos());
        assertEquals(1, c.getBloques().get(0).getPreguntasSeleccionadas().get(0).getOrden());
    }

    @Test
    void builderReintentaClavesRepetidasYSeReiniciaTrasBuild() {
        CuestionarioBuilder b = new CuestionarioBuilder();
        int[] llamadas = {0};
        Cuestionario c = b.paraCandidato(Fixtures.candidato(1, "G", "A")).paraEvaluacion(new Evaluacion())
                .generarClaveAcceso(k -> llamadas[0]++ < 3).build();
        assertEquals(4, llamadas[0]);
        assertNotNull(c.getClaveAcceso());
        // tras build() el builder esta limpio: falta candidato
        assertThrows(ReglaNegocioException.class, b::build);
    }

    @Test
    void builderValidaParametrosYCamposObligatorios() {
        CuestionarioBuilder b = new CuestionarioBuilder();
        assertThrows(ReglaNegocioException.class, () -> b.conTiempoMaximo(0));
        assertThrows(ReglaNegocioException.class, () -> b.conTiempoMaximo(null));
        assertThrows(ReglaNegocioException.class, () -> b.armarBloquesAleatorios(0));
        assertThrows(ReglaNegocioException.class, () -> b.armarBloquesAleatorios(null));
        assertThrows(ReglaNegocioException.class, () -> b.armarBloquesAleatorios(3)); // sin preguntas
        b.conPreguntasDisponibles(null);
        assertThrows(ReglaNegocioException.class, b::build); // sin candidato
        b.paraCandidato(Fixtures.candidato(1, "G", "A")).paraEvaluacion(new Evaluacion());
        assertThrows(ReglaNegocioException.class, b::build); // sin clave
    }

    // ------------------------------------------------------------------ ADAPTER

    @Test
    void adaptadorLdapTraduceUsuarioYClaveAlBind() {
        AdaptadorLDAP adaptador = new AdaptadorLDAP(new ServicioLDAP());
        assertTrue(adaptador.autenticar("jperez", "1234"));
        assertTrue(adaptador.autenticar(" ADMIN ", "admin"));
        assertFalse(adaptador.autenticar("jperez", "mala"));
        assertFalse(adaptador.autenticar("fantasma", "1234"));
        assertFalse(adaptador.autenticar(null, "1234"));
        assertFalse(adaptador.autenticar(" ", "1234"));
        assertFalse(adaptador.autenticar("jperez", null));
        assertFalse(adaptador.autenticar("jperez", ""));
    }

    @Test
    void servicioLdapRechazaDnMalformado() {
        ServicioLDAP ldap = new ServicioLDAP();
        assertFalse(ldap.bind(null, "x"));
        assertFalse(ldap.bind("cn=sin-uid,dc=x", "x"));
        assertTrue(ldap.bind("uid=JPEREZ,ou=consultores,dc=capitalhumano,dc=com", "1234"));
    }

    // ------------------------------------------------------------------ DTO / IA

    @Test
    void resultadoValidacionOkYError() {
        ResultadoValidacionDTO ok = ResultadoValidacionDTO.ok();
        assertTrue(ok.getExitoso());
        assertEquals(200, ok.getStatus());
        ResultadoValidacionDTO error = ResultadoValidacionDTO.error("X", "mensaje", List.of("d1"), 400);
        assertFalse(error.getExitoso());
        assertEquals(List.of("d1"), error.getDetalles());
        assertNotNull(error.getTimestamp());
        assertEquals(0, ResultadoValidacionDTO.error("X", "m", null, 500).getDetalles().size());
    }

    @Test
    void servicioIaGeneraPreguntaSugerida() {
        ServicioIA ia = new ServicioIA();
        var p = ia.generarPregunta("Java", "Algoritmos", "desc", List.of("a"));
        assertEquals("Algoritmos", p.getCodigoFactor());
        assertNotEquals("", p.getEnunciado());
        assertEquals("DESC", ia.generarPregunta("J", "F", "desc", null).getDescripcion());
        assertTrue(ia.generarPregunta("J", "F", " ", null).getDescripcion().startsWith("GENERADA"));
        ia.setId(5L);
        ia.setNombreIA("X");
        assertEquals(5L, ia.getId());
        assertEquals("X", ia.getNombreIA());
    }
}
