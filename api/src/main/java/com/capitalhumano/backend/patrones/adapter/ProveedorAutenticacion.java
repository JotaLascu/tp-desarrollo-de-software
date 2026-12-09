package com.capitalhumano.backend.patrones.adapter;

/** Patron ADAPTER - interfaz objetivo (Target) que usa el sistema para autenticar consultores. */
public interface ProveedorAutenticacion {

    /**
     * @param usuario identificador del usuario
     * @param clave   clave en texto plano
     * @return true si las credenciales son validas
     */
    Boolean autenticar(String usuario, String clave);
}
