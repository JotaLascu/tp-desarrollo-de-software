package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dao.PuestoDAO;
import com.capitalhumano.backend.dao.ResultadoDAO;
import com.capitalhumano.backend.dto.CandidatoGestionDTO;
import com.capitalhumano.backend.dto.DocumentoDTO;
import com.capitalhumano.backend.dto.OrdenMeritoDTO;
import com.capitalhumano.backend.dto.ParametrosReporteDTO;
import com.capitalhumano.backend.dto.ResultadoImportacionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.entidades.Evaluacion;
import com.capitalhumano.backend.entidades.Puesto;
import com.capitalhumano.backend.entidades.Resultado;
import com.capitalhumano.backend.entidades.ResultadoCompetencia;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.patrones.strategy.EstrategiaImportacion;
import com.capitalhumano.backend.patrones.strategy.ExportadorExcelClaves;
import com.capitalhumano.backend.patrones.strategy.ExportadorOrdenMerito;

class GestorReportesTest {

    private PuestoDAO puestoDAO;
    private ResultadoDAO resultadoDAO;
    private CuestionarioDAO cuestionarioDAO;
    private GestorReportes gestor;
    private Puesto puesto;

    @BeforeEach
    void setUp() {
        puestoDAO = mock(PuestoDAO.class);
        resultadoDAO = mock(ResultadoDAO.class);
        cuestionarioDAO = mock(CuestionarioDAO.class);
        ExportadorOrdenMerito om = new ExportadorOrdenMerito(puestoDAO, resultadoDAO);
        gestor = new GestorReportes(List.of(om, new ExportadorExcelClaves(cuestionarioDAO)), om);
        puesto = Fixtures.puestoEvaluable();
        when(puestoDAO.buscarPorCodigo("DEV")).thenReturn(puesto);
    }

    private Resultado resultado(int nro, String apellido, double puntaje, long idEvaluacion, double c1, double c2) {
        Evaluacion ev = new Evaluacion(puesto, Fixtures.consultor("jperez"));
        ev.setIdEvaluacion(idEvaluacion);
        Cuestionario cu = new Cuestionario();
        cu.setCandidato(Fixtures.candidato(nro, apellido, "Nombre" + nro));
        cu.setEvaluacion(ev);
        cu.setEstado(EstadoCuestionario.COMPLETO);
        cu.setClaveAcceso("CLAVE00" + nro);
        Resultado r = new Resultado(cu);
        r.setPuntajeTotal(puntaje);
        r.setResultadosCompetencia(new ArrayList<>());
        double[] valores = {c1, c2};
        for (int i = 0; i < 2; i++) {
            ResultadoCompetencia rc = new ResultadoCompetencia();
            rc.setCompetencia(puesto.getCompetenciasRequeridas().get(i).getCompetencia());
            rc.setPuntajeObtenido(valores[i]);
            r.getResultadosCompetencia().add(rc);
        }
        return r;
    }

    private void dosResultados() {
        when(resultadoDAO.listarPorPuesto("DEV")).thenReturn(List.of(
                resultado(1, "Zapata", 6.0, 1L, 6.0, 6.0),
                resultado(2, "Alvarez", 8.0, 2L, 9.0, 7.0),
                resultado(3, "Beltran", 3.0, 1L, 3.0, 9.0)));
    }

    private ParametrosReporteDTO params(String formato, Long... ids) {
        ParametrosReporteDTO p = new ParametrosReporteDTO();
        p.setCodigoPuesto("DEV");
        p.setFormato(formato);
        p.setIdsEvaluaciones(ids.length == 0 ? null : List.of(ids));
        return p;
    }

    @Test
    void ordenMeritoRankeaPorPuntajeEIndicaAprobados() {
        dosResultados();
        OrdenMeritoDTO o = gestor.obtenerOrdenMerito(params(null));
        assertEquals(3, o.getTotalEvaluados());
        assertEquals(2, o.getTotalAprobados());
        assertEquals("Alvarez", o.getRanking().get(0).getApellido());
        assertEquals(1, o.getRanking().get(0).getPosicion());
        assertTrue(o.getRanking().get(0).getAprobado());
        assertFalse(o.getRanking().get(2).getAprobado());
        assertEquals(5.0, o.getRanking().get(0).getDetalleCompetencias().get(0).getPuntajeMinimo());
        assertEquals("ACME", o.getNombreEmpresa());
    }

    @Test
    void ordenMeritoPuedeFiltrarPorEvaluaciones() {
        dosResultados();
        OrdenMeritoDTO o = gestor.obtenerOrdenMerito(params(null, 1L));
        assertEquals(2, o.getTotalEvaluados());
    }

    @Test
    void ordenMeritoValidaPuestoYParametros() {
        assertThrows(ReglaNegocioException.class, () -> gestor.obtenerOrdenMerito(null));
        ParametrosReporteDTO sin = new ParametrosReporteDTO();
        assertThrows(ReglaNegocioException.class, () -> gestor.obtenerOrdenMerito(sin));
        ParametrosReporteDTO noExiste = params(null);
        noExiste.setCodigoPuesto("NO");
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.obtenerOrdenMerito(noExiste));
    }

    @Test
    void exportaCsvYHtml() {
        dosResultados();
        DocumentoDTO csv = gestor.generarDocumento(TipoReporte.ORDEN_MERITO, params(null));
        String texto = new String(csv.getContenido(), StandardCharsets.UTF_8);
        assertEquals("csv", csv.getExtension());
        assertEquals("orden_merito_DEV.csv", csv.getNombreArchivo());
        assertTrue(texto.contains("Alvarez"));
        assertTrue(texto.contains("APROBADO"));
        assertTrue(texto.indexOf("Alvarez") < texto.indexOf("Zapata"));

        DocumentoDTO html = gestor.generarDocumento(TipoReporte.ORDEN_MERITO, params("html"));
        assertEquals("html", html.getExtension());
        assertTrue(new String(html.getContenido(), StandardCharsets.UTF_8).contains("<table>"));

        assertThrows(ReglaNegocioException.class, () -> gestor.generarDocumento(TipoReporte.ORDEN_MERITO, params("PDF")));
    }

    @Test
    void exportaPlanillaDeClaves() {
        Cuestionario a = new Cuestionario();
        a.setCandidato(Fixtures.candidato(1, "Zeta", "Ana"));
        a.setClaveAcceso("AAAA1111");
        a.setEstado(EstadoCuestionario.ACTIVO);
        Cuestionario b = new Cuestionario();
        b.setCandidato(Fixtures.candidato(2, "Alfa", "Bea"));
        b.setClaveAcceso("BBBB2222");
        b.setEstado(EstadoCuestionario.ACTIVO);
        when(cuestionarioDAO.buscarPorEvaluaciones(List.of(5L))).thenReturn(List.of(a, b));
        DocumentoDTO d = gestor.generarDocumento(TipoReporte.EXCEL_CLAVES, params(null, 5L));
        String texto = new String(d.getContenido(), StandardCharsets.UTF_8);
        assertTrue(d.getNombreArchivo().matches("\\d{4}-\\d{2}-\\d{2}-\\d{2}-\\d{2}-CLAVES\\.csv"));
        assertTrue(texto.indexOf("BBBB2222") < texto.indexOf("AAAA1111"));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarDocumento(TipoReporte.EXCEL_CLAVES, params(null)));
        assertThrows(ReglaNegocioException.class,
                () -> gestor.generarDocumento(TipoReporte.EXCEL_CLAVES, null));
    }

    @Test
    void tipoNuloOSinEstrategiaEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> gestor.generarDocumento(null, params(null)));
        GestorReportes vacio = new GestorReportes(List.of(), new ExportadorOrdenMerito(puestoDAO, resultadoDAO));
        assertThrows(ReglaNegocioException.class, () -> vacio.generarDocumento(TipoReporte.ORDEN_MERITO, params(null)));
    }

    // ------------------------------------------------------------------ GestorCandidatos

    @Test
    void gestorCandidatosDelegaImportacionYBusca() {
        CandidatoDAO dao = mock(CandidatoDAO.class);
        EstrategiaImportacion estrategia = mock(EstrategiaImportacion.class);
        GestorCandidatos gc = new GestorCandidatos(dao, estrategia);
        ResultadoImportacionDTO esperado = new ResultadoImportacionDTO();
        esperado.setCantidadCreados(3);
        ByteArrayInputStream in = new ByteArrayInputStream(new byte[0]);
        when(estrategia.importar(in)).thenReturn(esperado);
        assertEquals(3, gc.importarCandidatos(in).getCantidadCreados());
        assertThrows(ReglaNegocioException.class, () -> gc.importarCandidatos(null));

        Candidato c = Fixtures.candidato(7, "Ruiz", "Eva");
        when(dao.buscar("", "", "")).thenReturn(List.of(c));
        List<CandidatoGestionDTO> r = gc.buscarCandidatos(null, null, null);
        assertEquals("7", r.get(0).getNroCandidato());
        assertEquals("DNI", r.get(0).getTipoDocumento());
        verify(dao).buscar("", "", "");
        Candidato sinTipo = Fixtures.candidato(8, "X", "Y");
        sinTipo.setTipoDocumento(null);
        sinTipo.setNroCandidato(null);
        when(dao.buscar("x", "y", "8")).thenReturn(List.of(sinTipo));
        assertEquals(null, gc.buscarCandidatos(" x ", " y ", " 8 ").get(0).getNroCandidato());
    }
}
