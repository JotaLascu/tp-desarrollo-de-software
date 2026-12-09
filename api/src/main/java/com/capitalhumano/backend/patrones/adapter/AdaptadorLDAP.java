package com.capitalhumano.backend.patrones.adapter;

import org.springframework.stereotype.Component;

import com.capitalhumano.backend.infraestructura.ServicioLDAP;

/**
 * Patron ADAPTER (estructural). Adapta la interfaz {@code bind(dn, password)} de
 * {@link ServicioLDAP} (Adaptee) a la interfaz {@link ProveedorAutenticacion}.
 * Cambiar de LDAP a otro proveedor solo requiere un nuevo adaptador.
 */
@Component
public class AdaptadorLDAP implements ProveedorAutenticacion {

    private static final String BASE_DN = "ou=consultores,dc=capitalhumano,dc=com";

    private final ServicioLDAP servicio;

    public AdaptadorLDAP(ServicioLDAP servicio) {
        this.servicio = servicio;
    }

    @Override
    public Boolean autenticar(String usuario, String clave) {
        if (usuario == null || usuario.isBlank() || clave == null || clave.isEmpty()) {
            return false;
        }
        return Boolean.TRUE.equals(servicio.bind(armarDN(usuario), clave));
    }

    private String armarDN(String usuario) {
        return "uid=" + usuario.trim().toUpperCase() + "," + BASE_DN;
    }
}
