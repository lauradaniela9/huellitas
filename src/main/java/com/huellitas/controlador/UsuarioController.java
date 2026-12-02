package com.huellitas.controlador;

import com.huellitas.modelo.Rol;
import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.UsuarioService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-03 / RF-04 : gestión de usuarios (solo Coordinador: lo decide config/Permisos y lo revisa el servicio)
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // RF-04: lista de usuarios con rol y estado, con filtro por rol y búsqueda por nombre o correo
    @GetMapping
    public String listar(@RequestParam(required = false) Rol rol,
                         @RequestParam(defaultValue = "") String texto, Model model) {
        model.addAttribute("usuarios", usuarioService.buscar(rol, texto));
        model.addAttribute("roles", Rol.values());
        model.addAttribute("rolElegido", rol);
        model.addAttribute("texto", texto);
        model.addAttribute("activo", "usuarios");
        return "usuarios";
    }

    // RF-04: formulario "Agregar Usuario"
    @GetMapping("/nuevo")
    public String formulario(Model model) {
        prepararFormulario(model, null);
        return "usuario-form";
    }

    // RF-04: guardar el usuario nuevo
    @PostMapping("/nuevo")
    public String guardar(@RequestParam(defaultValue = "") String nombre,
                          @RequestParam(defaultValue = "") String correo,
                          @RequestParam(defaultValue = "") String telefono,
                          @RequestParam(defaultValue = "") String contrasena,
                          @RequestParam(required = false) Rol rol,
                          Model model, RedirectAttributes redirect) {
        try {
            usuarioService.crearUsuarioDelRefugio(nombre, correo, telefono, contrasena, rol);
            redirect.addFlashAttribute("exito", "El usuario fue creado correctamente.");
            return "redirect:/usuarios";
        } catch (IllegalArgumentException e) {
            prepararFormulario(model, null);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("correo", correo);
            model.addAttribute("telefono", telefono);
            model.addAttribute("rolActual", rol);
            return "usuario-form";
        }
    }

    // editar datos y asignar rol
    @GetMapping("/{id}/editar")
    public String formularioEditar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Usuario usuario = usuarioService.buscarPorId(id);
        if (usuario == null) {
            redirect.addFlashAttribute("error", "No se encontró el usuario");
            return "redirect:/usuarios";
        }
        prepararFormulario(model, usuario);
        model.addAttribute("nombre", usuario.getNombre());
        model.addAttribute("correo", usuario.getCorreo());
        model.addAttribute("telefono", usuario.getTelefono());
        model.addAttribute("rolActual", usuario.getRol());
        return "usuario-form";
    }

    @PostMapping("/{id}/editar")
    public String editar(@PathVariable Long id,
                         @RequestParam(defaultValue = "") String nombre,
                         @RequestParam(defaultValue = "") String correo,
                         @RequestParam(defaultValue = "") String telefono,
                         @RequestParam(defaultValue = "") String contrasena,
                         @RequestParam(required = false) Rol rol,
                         HttpSession session, Model model, RedirectAttributes redirect) {
        try {
            usuarioService.editar(id, nombre, correo, telefono, rol, contrasena, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "Los datos del usuario fueron actualizados.");
            return "redirect:/usuarios";
        } catch (IllegalArgumentException e) {
            Usuario usuario = usuarioService.buscarPorId(id);
            if (usuario == null) {
                redirect.addFlashAttribute("error", e.getMessage());
                return "redirect:/usuarios";
            }
            prepararFormulario(model, usuario);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("nombre", nombre);
            model.addAttribute("correo", correo);
            model.addAttribute("telefono", telefono);
            model.addAttribute("rolActual", rol);
            return "usuario-form";
        }
    }

    // RF-04: desactivar una cuenta (la cuenta ya no podrá iniciar sesión)
    @PostMapping("/desactivar/{id}")
    public String desactivar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            usuarioService.desactivar(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La cuenta fue desactivada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/activar/{id}")
    public String activar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            usuarioService.activar(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La cuenta fue activada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            usuarioService.eliminar(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "El usuario fue eliminado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/usuarios";
    }

    // usuarioEditado == null: formulario de usuario nuevo
    private void prepararFormulario(Model model, Usuario usuarioEditado) {
        // Coordinadores y adoptantes conservan su rol; al personal se le asigna uno de los tres roles permitidos
        boolean rolFijo = usuarioEditado != null && !UsuarioService.ROLES_ASIGNABLES.contains(usuarioEditado.getRol());
        model.addAttribute("roles", rolFijo ? List.of(usuarioEditado.getRol()) : UsuarioService.ROLES_ASIGNABLES);
        model.addAttribute("usuarioEditado", usuarioEditado);
        model.addAttribute("activo", "usuarios");
    }
}
