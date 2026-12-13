package com.capitalhumano.backend.gestores;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

/**
 * CU01 - Autenticar usuario. Los consultores se validan contra el directorio (via
 * {@link ProveedorAutenticacion}, patron Adapter); los candidatos con documento + clave de acceso.
 */
@Service
@Transactional(readOnly = true)
public class GestorAutenticacion {

    static final int MAX_USUARIO = 15;
    static final int MAX_CLAVE = 20;
    static final long HORAS_SESION_CONSULTOR = 8;
    static final long HORAS_SESION_CANDIDATO = 2;
    static final String MSJ_CONSULTOR_INVALIDO = "El usuario o la contraseña no son válidos.";
    static final String MSJ_CANDIDATO_INVALIDO =
            "Los datos ingresados no son válidos o no existe un cuestionario para el candidato.";

    private final ProveedorAutenticacion proveedor;
    private final ConsultorDAO consultorDAO;
    private final CuestionarioDAO cuestionarioDAO;

    public GestorAutenticacion(ProveedorAutenticacion proveedor, ConsultorDAO consultorDAO,
            CuestionarioDAO cuestionarioDAO) {
        this.proveedor = proveedor;
        this.consultorDAO = consultorDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }

    /**
     * @throws AutenticacionException si las credenciales no son validas o el consultor no esta habilitado
     */
    public SesionDTO autenticarConsultor(CredencialesDTO credenciales) {
        if (credenciales == null || ValidadorCampos.vacio(credenciales.getUsuario())
                || ValidadorCampos.vacio(credenciales.getClave())) {
            throw new AutenticacionException(MSJ_CONSULTOR_INVALIDO);
        }
        String usuario = credenciales.getUsuario().trim();
        String clave = credenciales.getClave();
        if (usuario.length() > MAX_USUARIO || clave.length() > MAX_CLAVE
                || !Boolean.TRUE.equals(proveedor.autenticar(usuario, clave))) {
            throw new AutenticacionException(MSJ_CONSULTOR_INVALIDO);
        }
        Consultor consultor = consultorDAO.buscarPorId(usuario)
                .filter(c -> Boolean.TRUE.equals(c.getActivo()))
                .orElseThrow(() -> new AutenticacionException(
                        "El usuario no está habilitado como consultor en el sistema."));
        return crearSesion(consultor.getIdUsuario(), "CONSULTOR", HORAS_SESION_CONSULTOR);
    }

    /**
     * @throws AutenticacionException si los datos no corresponden a un cuestionario disponible
     */
    @Transactional(noRollbackFor = AutenticacionException.class)
    public SesionDTO autenticarCandidato(CredencialesCandidatoDTO credenciales) {
        if (credenciales == null || ValidadorCampos.vacio(credenciales.getTipoDocumento())
                || ValidadorCampos.vacio(credenciales.getNroDocumento())
                || ValidadorCampos.vacio(credenciales.getClave())) {
            throw new AutenticacionException(MSJ_CANDIDATO_INVALIDO);
        }
        Cuestionario cuestionario = cuestionarioDAO.buscarPorClave(credenciales.getClave().trim());
        if (cuestionario == null) {
            throw new AutenticacionException(MSJ_CANDIDATO_INVALIDO);
        }
        EstadoCuestionario estado = cuestionario.getEstado();
        if (estado != EstadoCuestionario.ACTIVO && estado != EstadoCuestionario.EN_PROCESO) {
            throw new AutenticacionException(MSJ_CANDIDATO_INVALIDO);
        }
        Candidato candidato = cuestionario.getCandidato();
        if (candidato == null || Boolean.TRUE.equals(candidato.getEliminado()) || !coincideDocumento(candidato, credenciales)) {
            throw new AutenticacionException(MSJ_CANDIDATO_INVALIDO);
        }
        if (cuestionario.estaVencido()) {
            cuestionario.vencer(); // EN_PROCESO -> INCOMPLETO, ACTIVO -> SIN_CONTESTAR
            cuestionarioDAO.actualizar(cuestionario);
            throw new AutenticacionException(
                    "El cuestionario se encuentra vencido o superó el límite de accesos permitidos.");
        }
        return crearSesion(credenciales.getClave().trim(), "CANDIDATO", HORAS_SESION_CANDIDATO);
    }

    private boolean coincideDocumento(Candidato candidato, CredencialesCandidatoDTO credenciales) {
        boolean mismoTipo = candidato.getTipoDocumento() != null
                && candidato.getTipoDocumento().name().equalsIgnoreCase(credenciales.getTipoDocumento().trim());
        boolean mismoNro = candidato.getNroDocumento() != null
                && candidato.getNroDocumento().trim().equalsIgnoreCase(credenciales.getNroDocumento().trim());
        return mismoTipo && mismoNro;
    }

    private SesionDTO crearSesion(String usuario, String rol, long horas) {
        SesionDTO sesion = new SesionDTO();
        sesion.setToken(UUID.randomUUID().toString());
        sesion.setRol(rol);
        sesion.setUsuario(usuario);
        sesion.setExpiraEn(LocalDateTime.now().plusHours(horas));
        return sesion;
    }
}
