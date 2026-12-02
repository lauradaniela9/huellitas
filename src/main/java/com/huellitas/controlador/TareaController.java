package com.huellitas.controlador;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.EstadoTarea;
import com.huellitas.modelo.TipoEvento;
import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.MascotaService;
import com.huellitas.servicio.TareaService;
import com.huellitas.servicio.UsuarioService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// tareas. /tareas/** es del Coordinador (asigna); /mis-tareas y /cuidados son del Voluntario.
@Controller
public class TareaController {

    private final TareaService tareaService;
    private final UsuarioService usuarioService;
    private final MascotaService mascotaService;

    public TareaController(TareaService tareaService, UsuarioService usuarioService, MascotaService mascotaService) {
        this.tareaService = tareaService;
        this.usuarioService = usuarioService;
        this.mascotaService = mascotaService;
    }

    // ---------- Coordinador ----------
    @GetMapping("/tareas")
    public String listar(@RequestParam(required = false) EstadoTarea estado, Model model) {
        model.addAttribute("tareas", tareaService.listar(estado));
        model.addAttribute("estados", EstadoTarea.values());
        model.addAttribute("estadoElegido", estado);
        model.addAttribute("activo", "tareas");
        return "tareas";
    }

    @GetMapping("/tareas/nueva")
    public String formulario(Model model) {
        prepararFormulario(model);
        return "tarea-nueva";
    }

    @PostMapping("/tareas/nueva")
    public String guardar(@RequestParam(defaultValue = "") String titulo,
                          @RequestParam(defaultValue = "") String descripcion,
                          @RequestParam(required = false) String tipo,
                          @RequestParam(required = false) Long mascotaId,
                          @RequestParam(required = false) Long voluntarioId,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaLimite,
                          HttpSession session, Model model, RedirectAttributes redirect) {
        try {
            tareaService.crear(titulo, descripcion, tipo, mascotaId, voluntarioId, fechaLimite, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La tarea fue asignada.");
            return "redirect:/tareas";
        } catch (IllegalArgumentException e) {
            prepararFormulario(model);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("titulo", titulo);
            model.addAttribute("descripcion", descripcion);
            model.addAttribute("tipoElegido", tipo);
            model.addAttribute("mascotaElegida", mascotaId);
            model.addAttribute("voluntarioElegido", voluntarioId);
            model.addAttribute("fechaLimite", fechaLimite);
            return "tarea-nueva";
        }
    }

    @PostMapping("/tareas/{id}/eliminar")
    public String eliminar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            tareaService.eliminar(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La tarea fue eliminada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tareas";
    }

    // ---------- Voluntario ----------
    @GetMapping("/mis-tareas")
    public String misTareas(HttpSession session, Model model) {
        model.addAttribute("tareas", tareaService.deVoluntario(Sesion.actual(session).getId()));
        model.addAttribute("activo", "mis-tareas");
        return "mis-tareas";
    }

    @PostMapping("/mis-tareas/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, @RequestParam(required = false) EstadoTarea nuevo,
                                HttpSession session, RedirectAttributes redirect) {
        try {
            tareaService.cambiarEstado(id, nuevo, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "El estado de la tarea fue actualizado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mis-tareas";
    }

    // Registrar paseos, alimentación y actividades de cuidado diario, y ver lo que ya registró
    @GetMapping("/cuidados")
    public String cuidados(HttpSession session, Model model) {
        Usuario usuario = Sesion.actual(session);
        model.addAttribute("mascotas", mascotaService.buscar("", null, null).stream()
                .filter(m -> m.getEstado() != EstadoMascota.ADOPTADA).toList());
        model.addAttribute("cuidados", MascotaService.CUIDADOS);
        model.addAttribute("registros", mascotaService.registrosDe(usuario.getId(), List.of(TipoEvento.CUIDADO)));
        model.addAttribute("activo", "cuidados");
        return "cuidados";
    }

    @PostMapping("/cuidados")
    public String registrarCuidado(@RequestParam(required = false) Long mascotaId,
                                   @RequestParam(required = false) String tipo,
                                   @RequestParam(defaultValue = "") String nota,
                                   HttpSession session, RedirectAttributes redirect) {
        try {
            if (mascotaId == null) {
                throw new IllegalArgumentException("Elige la mascota");
            }
            mascotaService.registrarCuidado(mascotaId, tipo, nota, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "El cuidado quedó registrado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cuidados";
    }

    private void prepararFormulario(Model model) {
        model.addAttribute("voluntarios", usuarioService.voluntariosActivos());
        model.addAttribute("mascotas", mascotaService.buscar("", null, null).stream()
                .filter(m -> m.getEstado() != EstadoMascota.ADOPTADA).toList());
        model.addAttribute("tipos", TareaService.TIPOS);
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("activo", "tareas");
    }
}
