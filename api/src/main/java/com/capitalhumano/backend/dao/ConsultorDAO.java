package com.capitalhumano.backend.dao;

import java.util.Optional;

import com.capitalhumano.backend.entidades.Consultor;

public interface ConsultorDAO {
    Optional<Consultor> buscarPorId(String idUsuario);
}
