
package com.capitalhumano.backend.dao.impl;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Repository;

import com.capitalhumano.backend.dao.CandidatoDAO;
import com.capitalhumano.backend.entidades.Candidato;
import com.capitalhumano.backend.repository.CandidatoRepository;

@Repository
public class CandidatoDAOImpl implements CandidatoDAO {

    private final CandidatoRepository candidatoRepository;

    public CandidatoDAOImpl(CandidatoRepository candidatoRepository) {
        this.candidatoRepository = candidatoRepository;
    }

    @Override
    public void guardar(Candidato candidato) {
        candidatoRepository.save(candidato);
    }

    @Override
    public void actualizar(Candidato candidato) {
        candidatoRepository.save(candidato);
    }

    @Override
    public void eliminar(Candidato candidato) {
        candidato.setEliminado(true);
        candidatoRepository.save(candidato);
    }

    @Override
    public Candidato buscarPorNro(String nro) {
        if (nro == null || nro.isBlank()) {
            return null;
        }

        try {
            Integer numero = Integer.parseInt(nro.trim());
            return candidatoRepository.findById(numero).orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public List<Candidato> buscar(
            String apellido,
            String nombre,
            String nroCandidato) {

        Integer numero = -1; // -1: sin filtro por numero (evita parametros nulos en la query nativa)

        if (nroCandidato != null && !nroCandidato.isBlank()) {
            try {
                numero = Integer.parseInt(nroCandidato.trim());
            } catch (NumberFormatException e) {
                return Collections.emptyList();
            }
        }

        return candidatoRepository.buscarConFiltros(
                apellido == null ? "" : apellido,
                nombre == null ? "" : nombre,
                numero
        );
    }
}
