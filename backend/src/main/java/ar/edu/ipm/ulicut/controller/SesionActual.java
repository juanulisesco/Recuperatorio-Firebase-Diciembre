package ar.edu.ipm.ulicut.controller;

import org.springframework.security.core.Authentication;

/** Identifica al usuario autenticado a partir del `sub` del token. */
final class SesionActual {

    private SesionActual() {
    }

    static Long idUsuario(Authentication autenticacion) {
        return Long.valueOf(autenticacion.getName());
    }
}
