package com.capitalhumano.backend.gestores;

import org.springframework.stereotype.Component;

import com.capitalhumano.backend.dao.AuditoriaDAO;
import com.capitalhumano.backend.dao.ConsultorDAO;
import com.capitalhumano.backend.entidades.Auditoria;
import com.capitalhumano.backend.entidades.Consultor;
import com.capitalhumano.backend.excepciones.RecursoNoEncontradoException;

/** Colaborador de los gestores que registra acciones (altas, modificaciones, bajas) en la auditoria. */
@Component
public class RegistradorAuditoria {

    private final AuditoriaDAO auditoriaDAO;
    private final ConsultorDAO consultorDAO;

    public RegistradorAuditoria(AuditoriaDAO auditoriaDAO, ConsultorDAO consultorDAO) {
        this.auditoriaDAO = auditoriaDAO;
        this.consultorDAO = consultorDAO;
    }

    /**
     * Registra una accion del consultor indicado.
     *
     * @throws RecursoNoEncontradoException si el consultor no existe
     */
    public void registrar(String idUsuario, String accion, String entidad, String entidadId, String detalle) {
        Consultor consultor = consultorDAO.buscarPorId(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el consultor '" + idUsuario + "' para registrar la auditoría."));
        Auditoria auditoria = new Auditoria();
        auditoria.registrar(consultor, accion, entidad, entidadId);
        auditoria.setDetalle(detalle);
        auditoriaDAO.guardar(auditoria);
    }
}
