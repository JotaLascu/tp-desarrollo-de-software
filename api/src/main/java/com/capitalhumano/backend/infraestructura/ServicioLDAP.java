package com.capitalhumano.backend.infraestructura;

import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * Servicio LDAP simulado (Adaptee del patron Adapter). Expone una interfaz
 * propia ({@link #bind(String, String)}) incompatible con la que espera el
 * sistema ({@code ProveedorAutenticacion}); el adaptador las compatibiliza.
 */
@Service
public class ServicioLDAP {

    /** Directorio simulado: uid en mayusculas -> clave. */
    private static final Map<String, String> DIRECTORIO_MOCK = Map.of(
            "JPEREZ", "1234",
            "ADMIN", "admin");

    /**
     * Intenta autenticar contra el directorio.
     *
     * @param dn       distinguished name, p. ej. {@code uid=JPEREZ,ou=consultores,dc=capitalhumano,dc=com}
     * @param password clave en texto plano
     * @return true si el DN existe y la clave coincide
     */
    public Boolean bind(String dn, String password) {
        if (dn == null || password == null) {
            return false;
        }
        String uid = extraerUid(dn);
        return uid != null && password.equals(DIRECTORIO_MOCK.get(uid));
    }

    private String extraerUid(String dn) {
        for (String parte : dn.split(",")) {
            String p = parte.trim();
            if (p.toLowerCase().startsWith("uid=")) {
                return p.substring(4).trim().toUpperCase();
            }
        }
        return null;
    }
}
