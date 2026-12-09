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
import com.capitalhumano.backend.dao.FactorDAO;
import com.capitalhumano.backend.dao.OpcionRespuestaDAO;
import com.capitalhumano.backend.dao.PreguntaDAO;
import com.capitalhumano.backend.dto.PonderacionPreguntaDTO;
import com.capitalhumano.backend.dto.PreguntaDTO;
import com.capitalhumano.backend.entidades.Competencia;
import com.capitalhumano.backend.entidades.Factor;
import com.capitalhumano.backend.entidades.OpcionRespuesta;
import com.capitalhumano.backend.entidades.Pregunta;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;

class GestorPreguntasTest {

    private FactorDAO factorDAO;
    private OpcionRespuestaDAO opcionDAO;
    private PreguntaDAO preguntaDAO;
    private RegistradorAuditoria auditoria;
    private InterfazGenConIA ia;
    private GestorPreguntas gestor;
    private OpcionRespuesta opcion;
    private Factor factor;

    @BeforeEach
    void setUp() {
        factorDAO = mock(FactorDAO.class);
        opcionDAO = mock(OpcionRespuestaDAO.class);
        preguntaDAO = mock(PreguntaDAO.class);
        auditoria = mock(RegistradorAuditoria.class);
        ia = mock(InterfazGenConIA.class);
        gestor = new GestorPreguntas(factorDAO, opcionDAO, preguntaDAO, auditoria, ia);
        opcion = Fixtures.opcionLikert();
        Competencia c = Fixtures.competencia("C1", "Comp");
        factor = Fixtures.factor(c, "F1", 1, 0, opcion);
        when(factorDAO.buscarPorCodigo("F1")).thenReturn(factor);
        when(opcionDAO.buscarPorId(1L)).thenReturn(opcion);
    }

    private List<PonderacionPreguntaDTO> pond(double... valores) {
        List<PonderacionPreguntaDTO> l = new ArrayList<>();
        for (int i = 0; i < valores.length; i++) {
            PonderacionPreguntaDTO p = new PonderacionPreguntaDTO();
            p.setIdOpcion(11L + i);
            p.setPonderacion(valores[i]);
            l.add(p);
        }
        return l;
    }

    private PreguntaDTO dto() {
        PreguntaDTO d = new PreguntaDTO();
        d.setNombre("p uno");
        d.setEnunciado("¿hace algo?");
        d.setDescripcion("desc");
        d.setCodigoFactor("F1");
        d.setIdOpcionRespuesta(1L);
        d.setPonderaciones(pond(0, 1, 2, 3, 4));
        return d;
    }

    @Test
    void agregarNormalizaAMayusculasYGuarda() {
        PreguntaDTO r = gestor.agregarPregunta(dto());
        assertEquals("P UNO", r.getNombre());
        assertEquals("¿HACE ALGO?", r.getEnunciado());
        assertEquals(5, r.getPonderaciones().size());
        verify(preguntaDAO).guardar(any(Pregunta.class));
    }

    @Test
    void agregarConDatosInvalidosEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(null));
        PreguntaDTO vacio = new PreguntaDTO();
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(vacio));
        assertTrue(ex.getDetalles().size() >= 4);

        PreguntaDTO sumaMal = dto();
        sumaMal.setPonderaciones(pond(1, 1, 1, 1, 1));
        ReglaNegocioException ex2 = assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(sumaMal));
        assertTrue(ex2.getDetalles().get(0).contains("suma"));

        PreguntaDTO negativa = dto();
        negativa.setPonderaciones(pond(-1, 3, 3, 3, 2));
        assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(negativa));
        verify(preguntaDAO, never()).guardar(any());
    }

    @Test
    void agregarConFactorOOpcionInexistenteDaNoEncontrado() {
        PreguntaDTO d = dto();
        d.setCodigoFactor("NO");
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.agregarPregunta(d));
        PreguntaDTO d2 = dto();
        d2.setIdOpcionRespuesta(99L);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.agregarPregunta(d2));
        opcion.setActivo(false);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.agregarPregunta(dto()));
    }

    @Test
    void agregarDuplicadaYPonderacionesAjenasEsRechazado() {
        Pregunta existente = Fixtures.pregunta(factor, opcion, "P UNO");
        existente.setEnunciado("¿HACE ALGO?");
        when(preguntaDAO.buscarPorFactor("F1")).thenReturn(List.of(existente));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(dto()));
        assertEquals(2, ex.getDetalles().size());

        when(preguntaDAO.buscarPorFactor("F1")).thenReturn(List.of());
        PreguntaDTO incompleta = dto();
        incompleta.setPonderaciones(pond(5, 5));
        assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(incompleta));

        PreguntaDTO repetida = dto();
        List<PonderacionPreguntaDTO> p = pond(2, 2, 2, 2, 2);
        p.get(4).setIdOpcion(11L);
        repetida.setPonderaciones(p);
        assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(repetida));

        PreguntaDTO ajena = dto();
        List<PonderacionPreguntaDTO> q = pond(2, 2, 2, 2, 2);
        q.get(4).setIdOpcion(999L);
        ajena.setPonderaciones(q);
        assertThrows(ReglaNegocioException.class, () -> gestor.agregarPregunta(ajena));
    }

    @Test
    void modificarActualizaCamposYPonderaciones() {
        Pregunta existente = Fixtures.pregunta(factor, opcion, "VIEJA");
        when(preguntaDAO.buscarPorId(existente.getIdPregunta())).thenReturn(existente);
        PreguntaDTO d = dto();
        d.setIdPregunta(existente.getIdPregunta());
        d.setPonderaciones(pond(10, 0, 0, 0, 0));
        PreguntaDTO r = gestor.modificarPregunta(d);
        assertEquals("P UNO", r.getNombre());
        assertEquals(10.0, r.getPonderaciones().get(0).getPonderacion());
        verify(preguntaDAO).actualizar(existente);
    }

    @Test
    void modificarConErroresOInexistenteFalla() {
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarPregunta(null));
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarPregunta(new PreguntaDTO()));
        PreguntaDTO noExiste = dto();
        noExiste.setIdPregunta(77L);
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.modificarPregunta(noExiste));

        Pregunta existente = Fixtures.pregunta(factor, opcion, "VIEJA");
        when(preguntaDAO.buscarPorId(existente.getIdPregunta())).thenReturn(existente);
        PreguntaDTO otroFactor = dto();
        otroFactor.setIdPregunta(existente.getIdPregunta());
        otroFactor.setCodigoFactor("OTRO");
        otroFactor.setIdOpcionRespuesta(2L);
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> gestor.modificarPregunta(otroFactor));
        assertEquals(2, ex.getDetalles().size());
    }

    @Test
    void modificarIgnoraAlMismaPreguntaEnDuplicados() {
        Pregunta existente = Fixtures.pregunta(factor, opcion, "P UNO");
        existente.setEnunciado("¿HACE ALGO?");
        when(preguntaDAO.buscarPorId(existente.getIdPregunta())).thenReturn(existente);
        when(preguntaDAO.buscarPorFactor("F1")).thenReturn(List.of(existente));
        PreguntaDTO d = dto();
        d.setIdPregunta(existente.getIdPregunta());
        assertEquals("P UNO", gestor.modificarPregunta(d).getNombre());
    }

    @Test
    void eliminarDesactivaYAudita() {
        Pregunta p = Fixtures.pregunta(factor, opcion, "P1");
        when(preguntaDAO.buscarPorId(p.getIdPregunta())).thenReturn(p);
        gestor.eliminarPregunta(p.getIdPregunta(), "jperez");
        verify(preguntaDAO).desactivar(p.getIdPregunta());
        verify(auditoria).registrar("jperez", "BAJA", "PREGUNTA", String.valueOf(p.getIdPregunta()),
                "Eliminación lógica de la pregunta P1");
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.eliminarPregunta(null, "u"));
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.eliminarPregunta(5L, "u"));
    }

    @Test
    void buscarYGenerarConIA() {
        Pregunta p = Fixtures.pregunta(factor, opcion, "P1");
        when(preguntaDAO.buscar("", "", "")).thenReturn(List.of(p));
        List<PreguntaDTO> r = gestor.buscarPreguntas(null, null, null);
        assertEquals("F1", r.get(0).getCodigoFactor());

        PreguntaDTO generada = new PreguntaDTO();
        generada.setNombre("IA");
        when(ia.generarPregunta("C", "F", "d", List.of("a"))).thenReturn(generada);
        assertEquals("IA", gestor.generarPreguntaConIA(" C ", " F ", "d", List.of("a")).getNombre());
        assertThrows(ReglaNegocioException.class, () -> gestor.generarPreguntaConIA("", "F", "d", List.of()));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarPreguntaConIA("C", null, "d", List.of()));
    }
}
