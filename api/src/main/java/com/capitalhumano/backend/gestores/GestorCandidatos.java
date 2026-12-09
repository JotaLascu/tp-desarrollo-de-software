package com.capitalhumano.backend.gestores;

import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.dto.CandidatoGestionDTO;
import com.capitalhumano.backend.dto.ResultadoImportacionDTO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.excepciones.ReglaNegocioException;
import com.capitalhumano.backend.patrones.strategy.EstrategiaImportacion;

/** CU06 - Importar candidatos (algoritmo de importacion intercambiable: patron Strategy) y buscarlos. */
@Service
@Transactional
public class GestorCandidatos {

    private final CandidatoDAO candidatoDAO;
    private final EstrategiaImportacion estrategiaImportacion;

    public GestorCandidatos(CandidatoDAO candidatoDAO, EstrategiaImportacion estrategiaImportacion) {
        this.candidatoDAO = candidatoDAO;
        this.estrategiaImportacion = estrategiaImportacion;
    }

    public ResultadoImportacionDTO importarCandidatos(InputStream origen) {
        if (origen == null) {
            throw new ReglaNegocioException("Debe seleccionar un archivo para importar.");
        }
        return estrategiaImportacion.importar(origen);
    }

    @Transactional(readOnly = true)
    public List<CandidatoGestionDTO> buscarCandidatos(String apellido, String nombre, String nroCandidato) {
        return candidatoDAO.buscar(texto(apellido), texto(nombre), texto(nroCandidato)).stream()
                .map(this::aDTO)
                .collect(Collectors.toList());
    }

    private String texto(String s) {
        return s == null ? "" : s.trim();
    }

    private CandidatoGestionDTO aDTO(Candidato c) {
        CandidatoGestionDTO dto = new CandidatoGestionDTO();
        dto.setNroCandidato(c.getNroCandidato() != null ? String.valueOf(c.getNroCandidato()) : null);
        dto.setApellido(c.getApellido());
        dto.setNombre(c.getNombre());
        dto.setTipoDocumento(c.getTipoDocumento() != null ? c.getTipoDocumento().name() : null);
        dto.setNroDocumento(c.getNroDocumento());
        return dto;
    }
}
