package com.capitalhumano.backend.gestores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.capitalhumano.backend.Fixtures;
import com.capitalhumano.backend.dao.ConsultorDAO;
import com.capitalhumano.backend.dao.CuestionarioDAO;
import com.capitalhumano.backend.dto.CredencialesCandidatoDTO;
import com.capitalhumano.backend.dto.CredencialesDTO;
import com.capitalhumano.backend.dto.SesionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.entidades.Consultor;
import com.capitalhumano.backend.entidades.Cuestionario;
import com.capitalhumano.backend.entidades.EstadoCuestionario;
import com.capitalhumano.backend.excepciones.AutenticacionException;
import com.capitalhumano.backend.patrones.adapter.ProveedorAutenticacion;

class GestorAutenticacionTest {

    private ProveedorAutenticacion proveedor;
    private ConsultorDAO consultorDAO;
    private CuestionarioDAO cuestionarioDAO;
    private GestorAutenticacion gestor;

    @BeforeEach
    void setUp() {
        proveedor = mock(ProveedorAutenticacion.class);
        consultorDAO = mock(ConsultorDAO.class);
        cuestionarioDAO = mock(CuestionarioDAO.class);
        gestor = new GestorAutenticacion(proveedor, consultorDAO, cuestionarioDAO);
    }

    private CredencialesDTO cred(String u, String c) {
        CredencialesDTO d = new CredencialesDTO();
        d.setUsuario(u);
        d.setClave(c);
        return d;
    }

    private CredencialesCandidatoDTO credCand(String tipo, String nro, String clave) {
        CredencialesCandidatoDTO d = new CredencialesCandidatoDTO();
        d.setTipoDocumento(tipo);
        d.setNroDocumento(nro);
        d.setClave(clave);
        return d;
    }

    private Cuestionario cuestionario(EstadoCuestionario estado) {
        Candidato cand = Fixtures.candidato(1, "Gomez", "Ana");
        Cuestionario c = new Cuestionario();
        c.setCandidato(cand);
        c.setEstado(estado);
        c.setCantidadAccesos(0);
        return c;
    }

    @Test
    void consultorValidoObtieneSesion() {
        Consultor consultor = Fixtures.consultor("jperez");
        when(proveedor.autenticar("JPEREZ", "1234")).thenReturn(true);
        when(consultorDAO.buscarPorId("JPEREZ")).thenReturn(Optional.of(consultor));

        SesionDTO sesion = gestor.autenticarConsultor(cred("JPEREZ", "1234"));

        assertEquals("CONSULTOR", sesion.getRol());
        assertEquals("jperez", sesion.getUsuario());
        assertNotNull(sesion.getToken());
        assertTrue(sesion.getExpiraEn().isAfter(java.time.LocalDateTime.now()));
    }

    @Test
    void consultorConCredencialesVaciasOInvalidasEsRechazado() {
        assertThrows(AutenticacionException.class, () -> gestor.autenticarConsultor(null));
        assertThrows(AutenticacionException.class, () -> gestor.autenticarConsultor(cred(" ", "x")));
        assertThrows(AutenticacionException.class, () -> gestor.autenticarConsultor(cred("u", "")));
        assertThrows(AutenticacionException.class,
                () -> gestor.autenticarConsultor(cred("usuario-demasiado-largo", "x")));
        assertThrows(AutenticacionException.class,
                () -> gestor.autenticarConsultor(cred("u", "clave-demasiado-larga-para-validar")));
        when(proveedor.autenticar("u", "mala")).thenReturn(false);
        assertThrows(AutenticacionException.class, () -> gestor.autenticarConsultor(cred("u", "mala")));
    }

    @Test
    void consultorNoHabilitadoEsRechazado() {
        when(proveedor.autenticar("u", "1")).thenReturn(true);
        when(consultorDAO.buscarPorId("u")).thenReturn(Optional.empty());
        assertThrows(AutenticacionException.class, () -> gestor.autenticarConsultor(cred("u", "1")));

        Consultor inactivo = Fixtures.consultor("u");
        inactivo.setActivo(false);
        when(consultorDAO.buscarPorId("u")).thenReturn(Optional.of(inactivo));
        assertThrows(AutenticacionException.class, () -> gestor.autenticarConsultor(cred("u", "1")));
    }

    @Test
    void candidatoValidoObtieneSesion() {
        Cuestionario c = cuestionario(EstadoCuestionario.ACTIVO);
        when(cuestionarioDAO.buscarPorClave("ABCD1234")).thenReturn(c);

        SesionDTO sesion = gestor.autenticarCandidato(credCand("dni", c.getCandidato().getNroDocumento(), "ABCD1234"));

        assertEquals("CANDIDATO", sesion.getRol());
        assertEquals("ABCD1234", sesion.getUsuario());
    }

    @Test
    void candidatoConDatosInvalidosEsRechazado() {
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(null));
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("", "1", "k")));
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", "", "k")));
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", "1", "")));
        // clave inexistente
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", "1", "NOEXISTE")));
    }

    @Test
    void candidatoConCuestionarioNoDisponibleEsRechazado() {
        Cuestionario completo = cuestionario(EstadoCuestionario.COMPLETO);
        when(cuestionarioDAO.buscarPorClave("K1")).thenReturn(completo);
        String doc = completo.getCandidato().getNroDocumento();
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", doc, "K1")));

        Cuestionario otroDoc = cuestionario(EstadoCuestionario.ACTIVO);
        when(cuestionarioDAO.buscarPorClave("K2")).thenReturn(otroDoc);
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", "999", "K2")));
        assertThrows(AutenticacionException.class,
                () -> gestor.autenticarCandidato(credCand("LE", otroDoc.getCandidato().getNroDocumento(), "K2")));

        Cuestionario eliminado = cuestionario(EstadoCuestionario.ACTIVO);
        eliminado.getCandidato().setEliminado(true);
        when(cuestionarioDAO.buscarPorClave("K3")).thenReturn(eliminado);
        String docEl = eliminado.getCandidato().getNroDocumento();
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", docEl, "K3")));
    }

    @Test
    void candidatoConLimiteDeAccesosEsRechazado() {
        Cuestionario c = cuestionario(EstadoCuestionario.EN_PROCESO);
        c.setCantidadAccesos(3);
        when(cuestionarioDAO.buscarPorClave("K4")).thenReturn(c);
        String doc = c.getCandidato().getNroDocumento();
        assertThrows(AutenticacionException.class, () -> gestor.autenticarCandidato(credCand("DNI", doc, "K4")));
    }
}
