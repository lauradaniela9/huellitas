package com.huellitas.controlador;

import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.MascotaService;
import com.huellitas.servicio.PanelService;
import com.huellitas.servicio.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-01, HU-02, HU-04 / RF-01, RF-02, RF-03, RF-05, RF-09
// Los permisos de cada ruta están en config/Permisos (los revisa AccesoInterceptor antes de llegar aquí).
@Controller
public class AuthController {

    private final UsuarioService usuarioService;
    private final MascotaService mascotaService;
    private final PanelService panelService;

    public AuthController(UsuarioService usuarioService, MascotaService mascotaService, PanelService panelService) {
        this.usuarioService = usuarioService;
        this.mascotaService = mascotaService;
        this.panelService = panelService;
    }

    // HU-01 / RF-09: página de inicio pública; si ya hay sesión, va al panel
    @GetMapping("/")
    public String inicio(HttpSession session, Model model) {
        if (Sesion.actual(session) != null) {
            return "redirect:/menu";
        }
        model.addAttribute("destacadas", mascotaService.destacadas(6));
        model.addAttribute("activo", "inicio");
        return "inicio";
    }

    // HU-01 / RF-01: formulario de inicio de sesión
    @GetMapping("/login")
    public String formularioLogin(HttpSession session) {
        if (Sesion.actual(session) != null) {
            return "redirect:/menu";
        }
        return "login";
    }

    // HU-01 / RF-01: iniciar sesión con correo y contraseña
    @PostMapping("/login")
    public String iniciarSesion(@RequestParam(defaultValue = "") String correo,
                                @RequestParam(defaultValue = "") String contrasena,
                                HttpServletRequest request, Model model) {
        try {
            Usuario usuario = usuarioService.iniciarSesion(correo, contrasena);
            HttpSession session = request.getSession();
            session.setAttribute(Sesion.USUARIO, usuario);
            request.changeSessionId();      // sesión nueva al entrar (evita fijación de sesión)
            return "redirect:/menu";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("correo", correo);
            return "login";
        }
    }

    // HU-01 / RF-02: cerrar sesión
    @GetMapping("/logout")
    public String cerrarSesion(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    // HU-02 / RF-03: formulario de registro del Adoptante
    @GetMapping("/registro")
    public String formularioRegistro(HttpSession session) {
        if (Sesion.actual(session) != null) {
            return "redirect:/menu";
        }
        return "registro";
    }

    // HU-02 / RF-03: crear la cuenta del Adoptante
    @PostMapping("/registro")
    public String registrar(@RequestParam(defaultValue = "") String nombre,
                            @RequestParam(defaultValue = "") String correo,
                            @RequestParam(defaultValue = "") String telefono,
                            @RequestParam(defaultValue = "") String contrasena,
                            @RequestParam(defaultValue = "") String confirmar,
                            Model model, RedirectAttributes redirect) {
        try {
            usuarioService.registrarAdoptante(nombre, correo, telefono, contrasena, confirmar);
            redirect.addFlashAttribute("exito", "¡Tu cuenta fue creada! Ya puedes iniciar sesión.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("correo", correo);
            model.addAttribute("telefono", telefono);
            return "registro";
        }
    }

    // HU-04 / RF-05 : cada rol tiene su propio panel con datos reales de la base
    @GetMapping("/menu")
    public String menu(HttpSession session, Model model) {
        Usuario usuario = Sesion.actual(session);
        switch (usuario.getRol()) {
            case COORDINADOR -> model.addAttribute("panel", panelService.coordinador());
            case RESCATISTA -> model.addAttribute("panel", panelService.rescatista(usuario));
            case VETERINARIO -> model.addAttribute("panel", panelService.veterinario(usuario));
            case VOLUNTARIO -> model.addAttribute("panel", panelService.voluntario(usuario));
            case ADOPTANTE -> model.addAttribute("panel", panelService.adoptante(usuario));
        }
        model.addAttribute("activo", "inicio");
        return PanelService.vistaDelRol(usuario.getRol());
    }
}
