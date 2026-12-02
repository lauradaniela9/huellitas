package com.huellitas.controlador;

import com.huellitas.modelo.Usuario;
import jakarta.servlet.http.HttpSession;

// ADR-04: la sesión se maneja con HttpSession (sin Spring Security)
public final class Sesion {

    public static final String USUARIO = "usuario";

    private Sesion() {
    }

    // Devuelve el usuario con sesión iniciada, o null si no hay sesión
    public static Usuario actual(HttpSession session) {
        return session == null ? null : (Usuario) session.getAttribute(USUARIO);
    }
}
