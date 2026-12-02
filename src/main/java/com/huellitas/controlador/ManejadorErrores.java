package com.huellitas.controlador;

import com.huellitas.servicio.AccesoDenegadoException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

// RF-06: cualquier intento de hacer algo que el rol no permite termina en la pantalla "Acceso no permitido" (403)
@ControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(AccesoDenegadoException.class)
    public String accesoDenegado(AccesoDenegadoException e, HttpServletResponse response,
                                 HttpSession session, Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("usuarioActual", Sesion.actual(session));
        model.addAttribute("mensaje", e.getMessage());
        return "acceso-denegado";
    }
}
