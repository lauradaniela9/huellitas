package com.huellitas.controlador;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.EstadoSalud;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.MascotaService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.Arrays;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Ficha de la mascota con su historial.
// HU-07 / RF-10, HU-08 / RF-11, HU-09 / RF-12, HU-10 / RF-13, HU-11 / RF-14.
// Qué rol entra a cada ruta lo decide config/Permisos; el servicio vuelve a revisar el rol (doble seguro).
@Controller
public class FichaController {

    private final MascotaService mascotaService;

    public FichaController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    // HU-11 / RF-14: ficha con los datos de la mascota y su historial (todo el personal)
    @GetMapping("/mascotas/{id}")
    public String ficha(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirect) {
        Usuario usuario = Sesion.actual(session);
        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null) {
            redirect.addFlashAttribute("error", "No se encontró la mascota");
            return "redirect:/mascotas";
        }
        model.addAttribute("m", mascota);
        model.addAttribute("galeria", mascotaService.idsGaleria(id));
        model.addAttribute("cuidados", MascotaService.CUIDADOS);
        model.addAttribute("saludes", Arrays.stream(EstadoSalud.values()).filter(s -> s != EstadoSalud.SIN_VALORAR).toList());
        model.addAttribute("revisionFinal", mascotaService.tieneRevisionFinal(id));
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("activo", "mascotas");
        return "mascota-ficha";
    }

    // HU-07 / RF-10: evaluación médica (solo el Veterinario)
    @PostMapping("/mascotas/{id}/evaluaciones")
    public String evaluacion(@PathVariable Long id,
                             @RequestParam(defaultValue = "") String diagnostico,
                             @RequestParam(defaultValue = "") String tratamiento,
                             @RequestParam(defaultValue = "") String observaciones,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaAtencion,
                             HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.registrarEvaluacion(id, diagnostico, tratamiento, observaciones, fechaAtencion, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La evaluación médica quedó registrada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // HU-08 / RF-11: vacuna aplicada (solo el Veterinario)
    @PostMapping("/mascotas/{id}/vacunas")
    public String vacuna(@PathVariable Long id,
                         @RequestParam(defaultValue = "") String nombre,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.registrarVacuna(id, nombre, fecha, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La vacuna quedó registrada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // actualizar el estado de salud (solo el Veterinario)
    @PostMapping("/mascotas/{id}/salud")
    public String salud(@PathVariable Long id,
                        @RequestParam(required = false) EstadoSalud nuevo,
                        @RequestParam(defaultValue = "") String nota,
                        HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.actualizarSalud(id, nuevo, nota, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "El estado de salud fue actualizado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // CR-001: revisión médica final antes de la entrega (solo el Veterinario)
    @PostMapping("/mascotas/{id}/revision-final")
    public String revisionFinal(@PathVariable Long id,
                                @RequestParam(defaultValue = "") String observaciones,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaAtencion,
                                HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.registrarRevisionFinal(id, observaciones, fechaAtencion, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La revisión médica final quedó registrada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // HU-10 / RF-13: cuidado, paseo, alimentación o actividad (solo el Voluntario)
    @PostMapping("/mascotas/{id}/cuidados")
    public String cuidado(@PathVariable Long id,
                          @RequestParam(required = false) String tipo,
                          @RequestParam(defaultValue = "") String nota,
                          HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.registrarCuidado(id, tipo, nota, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "El cuidado quedó registrado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // HU-09 / RF-12: cambiar el estado (Veterinario o Coordinador)
    @PostMapping("/mascotas/{id}/estado")
    public String estado(@PathVariable Long id,
                         @RequestParam(required = false) EstadoMascota nuevo,
                         HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.cambiarEstado(id, nuevo, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "El estado de la mascota fue actualizado.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }
}
