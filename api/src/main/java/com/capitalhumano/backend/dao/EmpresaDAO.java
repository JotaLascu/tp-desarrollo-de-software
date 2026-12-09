package com.capitalhumano.backend.dao;

import java.util.List;

import com.capitalhumano.backend.entidades.Empresa;

public interface EmpresaDAO {
    List<Empresa> buscarTodas();

    Empresa buscarPorNombre(String nombre);
}
