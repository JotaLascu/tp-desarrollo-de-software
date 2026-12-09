package com.capitalhumano.backend.patrones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.dto.ResultadoImportacionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.patrones.strategy.ImportadorCandidatosCSV;

class ImportadorCandidatosCSVTest {

    private static final String ENC = "nro;apellido;nombre;tipoDoc;nroDoc;nacimiento;genero;nacionalidad;email;escolaridad\n";

    private CandidatoDAO dao;
    private ImportadorCandidatosCSV importador;

    @BeforeEach
    void setUp() {
        dao = mock(CandidatoDAO.class);
        importador = new ImportadorCandidatosCSV(dao);
    }

    private InputStream csv(String texto) {
        return new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void creaNuevosActualizaExistentesYDaDeBajaLosAusentes() {
        Candidato existente = Fixtures.candidato(2, "Viejo", "Nombre");
        existente.setEliminado(true);
        when(dao.buscarPorNro("2")).thenReturn(existente);
        Candidato ausente = Fixtures.candidato(9, "Ausente", "Uno");
        Candidato conCuestionario = Fixtures.candidato(8, "Ocupado", "Dos");
        Cuestionario vigente = new Cuestionario();
        vigente.setEstado(EstadoCuestionario.ACTIVO);
        conCuestionario.getCuestionarios().add(vigente);
        when(dao.buscar("", "", "")).thenReturn(List.of(ausente, conCuestionario));

        ResultadoImportacionDTO r = importador.importar(csv("\uFEFF" + ENC
                + "1;Gomez;Ana;DNI;111;1990-05-20;M;Argentina;ana@x.com;Universitaria\n"
                + "2;Perez;Luis;pp;222;20/03/1985;h;Uruguay;luis@x.com;\n"
                + "\n"));

        assertEquals(1, r.getCantidadCreados());
        assertEquals(1, r.getCantidadActualizados());
        assertEquals(1, r.getCantidadEliminados());
        assertTrue(r.getFilasRechazadas().isEmpty());
        assertFalse(existente.getEliminado());
        assertEquals("Perez", existente.getApellido());
        verify(dao).eliminar(ausente);
        verify(dao, never()).eliminar(conCuestionario);
    }

    @Test
    void aceptaSeparadorComaYCamposEntreComillas() {
        ResultadoImportacionDTO r = importador.importar(csv(
                "nro,apellido,nombre,tipo,doc,nac,gen,nacion,email,esc\n"
                + "5,\"De la Cruz, Jr\",\"Ana \"\"Anita\"\"\",DNI,555,1991-01-01,M,Argentina,a@b.com,\n"));
        assertEquals(1, r.getCantidadCreados());
        verify(dao).guardar(any(Candidato.class));
    }

    @Test
    void rechazaFilasInvalidasYContinuaConLasValidas() {
        ResultadoImportacionDTO r = importador.importar(csv(ENC
                + "1;Gomez;Ana;DNI;111;1990-05-20;M;Argentina;ana@x.com;\n"
                + "x;Mal;Nro;DNI;112;1990-05-20;M;Argentina;m@x.com;\n"
                + "3;;SinApellido;DNI;113;1990-05-20;M;Argentina;m@x.com;\n"
                + "4;Tipo;Malo;XX;114;1990-05-20;M;Argentina;m@x.com;\n"
                + "5;Fecha;Mala;DNI;115;ayer;M;Argentina;m@x.com;\n"
                + "6;Gen;Malo;DNI;116;1990-05-20;Z;Argentina;m@x.com;\n"
                + "7;Mail;Malo;DNI;117;1990-05-20;M;Argentina;sin-arroba;\n"
                + "8;Pocas;Columnas;DNI\n"
                + "9;Doc;Largo;DNI;" + "9".repeat(40) + ";1990-05-20;M;Argentina;m@x.com;\n"
                + "1;Repetido;Nro;DNI;118;1990-05-20;M;Argentina;m@x.com;\n"
                + "10;Repetido;Doc;DNI;111;1990-05-20;M;Argentina;m@x.com;\n"));
        assertEquals(1, r.getCantidadCreados());
        assertEquals(10, r.getFilasRechazadas().size());
        assertTrue(r.getFilasRechazadas().get(0).startsWith("Fila 3"));
    }

    @Test
    void archivoVacioSinFilasValidasONuloEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> importador.importar(null));
        assertThrows(ReglaNegocioException.class, () -> importador.importar(csv(ENC)));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> importador.importar(csv(ENC + "x;a;b;DNI;1;1990-01-01;M;A;a@b.com;\n")));
        assertEquals(1, ex.getDetalles().size());
        verify(dao, never()).eliminar(any());
    }
}
