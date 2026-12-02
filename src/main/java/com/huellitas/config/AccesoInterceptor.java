package com.huellitas.config;

import com.huellitas.controlador.Sesion;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.UsuarioRepository;
import com.huellitas.servicio.AccesoDenegadoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UrlPathHelper;

// RF-06 : guardia del BACKEND. Corre antes de cada controlador y:
//  1. vuelve a leer el usuario en la base de datos (si lo desactivaron o le cambiaron el rol, se nota al instante);
//  2. si la ruta pide sesión y no hay, manda al login;
//  3. si el rol no está autorizado para la ruta, lanza AccesoDenegadoException (pantalla "Acceso no permitido", 403).
@Component
public class AccesoInterceptor implements HandlerInterceptor {

    private final UsuarioRepository usuarioRepository;
    private final UrlPathHelper rutas = new UrlPathHelper();

    public AccesoInterceptor(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String ruta = rutas.getPathWithinApplication(request);
        Permisos.Resultado regla = Permisos.buscar(request.getMethod(), ruta);

        Usuario usuario = usuarioFresco(request);

        if (regla.getTipo() == Permisos.Tipo.PUBLICA) {
            return true;
        }
        if (usuario == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (!regla.permite(usuario.getRol())) {
            throw new AccesoDenegadoException("Tu rol no tiene permiso para esta acción.");
        }
        return true;
    }

    // Devuelve el usuario de la sesión leído de nuevo de la base de datos (o null si no hay sesión válida)
    private Usuario usuarioFresco(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Usuario enSesion = Sesion.actual(session);
        if (enSesion == null) {
            return null;
        }
        Usuario actual = usuarioRepository.findById(enSesion.getId()).orElse(null);
        if (actual == null || !actual.isActivo()) {
            session.invalidate();     // RN-03: una cuenta desactivada pierde la sesión de inmediato
            return null;
        }
        session.setAttribute(Sesion.USUARIO, actual);
        return actual;
    }
}
