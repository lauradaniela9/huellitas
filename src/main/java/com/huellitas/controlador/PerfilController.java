package com.huellitas.controlador;

import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.UsuarioService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// cada persona actualiza SUS PROPIOS datos (el id sale de la sesión, nunca de la petición)
@Controller
public class PerfilController {

    private final UsuarioService usuarioService;

    public PerfilController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/perfil")
    public String perfil(HttpSession session, Model model) {
        Usuario usuario = Sesion.actual(session);
        model.addAttribute("nombre", usuario.getNombre());
        model.addAttribute("correo", usuario.getCorreo());
        model.addAttribute("telefono", usuario.getTelefono());
        model.addAttribute("activo", "perfil");
        return "perfil";
    }

    @PostMapping("/perfil")
    public String guardar(@RequestParam(defaultValue = "") String nombre,
                          @RequestParam(defaultValue = "") String correo,
                          @RequestParam(defaultValue = "") String telefono,
                          @RequestParam(defaultValue = "") String contrasenaActual,
                          @RequestParam(defaultValue = "") String nuevaContrasena,
                          @RequestParam(defaultValue = "") String confirmar,
                          HttpSession session, Model model, RedirectAttributes redirect) {
        Usuario usuario = Sesion.actual(session);
        try {
            Usuario actualizado = usuarioService.actualizarPerfil(usuario.getId(), nombre, correo, telefono,
                    contrasenaActual, nuevaContrasena, confirmar);
            session.setAttribute(Sesion.USUARIO, actualizado);
            redirect.addFlashAttribute("exito", "Tus datos fueron actualizados.");
            return "redirect:/perfil";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("correo", correo);
            model.addAttribute("telefono", telefono);
            model.addAttribute("activo", "perfil");
            return "perfil";
        }
    }
}
