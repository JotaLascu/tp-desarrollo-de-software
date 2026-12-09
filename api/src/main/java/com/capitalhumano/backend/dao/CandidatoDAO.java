package com.capitalhumano.backend.dao;

import java.util.List;
import com.capitalhumano.backend.entidades.Candidato;

public interface CandidatoDAO {
    void guardar(Candidato c);
    void actualizar(Candidato c);
    void eliminar(Candidato c);
    Candidato buscarPorNro(String nro);
    List<Candidato> buscar(String apellido, String nombre, String nroCandidato);
}
