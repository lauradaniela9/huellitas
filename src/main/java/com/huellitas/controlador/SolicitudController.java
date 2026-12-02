package com.huellitas.controlador;

import com.huellitas.modelo.EstadoSolicitud;
import com.huellitas.modelo.SolicitudAdopcion;
import com.huellitas.servicio.AdopcionService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-13 a HU-15. /solicitudes/** es del Coordinador; /mis-solicitudes/** es del Adoptante (y solo ve las suyas).
@Controller
public class SolicitudController {

    private final AdopcionService adopcionService;

    public SolicitudController(AdopcionService adopcionService) {
        this.adopcionService = adopcionService;
    }

    @GetMapping("/solicitudes")
    public String listar(@RequestParam(defaultValue = "pendientes") String vista,
                         @RequestParam(required = false) EstadoSolicitud estado, Model model) {
        boolean historial = "historial".equals(vista);
        List<SolicitudAdopcion> lista = adopcionService.listar(historial ? estado : EstadoSolicitud.PENDIENTE);
        model.addAttribute("solicitudes", lista);
        model.addAttribute("conRevision", adopcionService.mascotasConRevisionFinal(lista));
        model.addAttribute("historial", historial);
        model.addAttribute("estados", EstadoSolicitud.values());
        model.addAttribute("estadoElegido", estado);
        model.addAttribute("activo", "solicitudes");
        return "solicitudes";
    }

    @PostMapping("/solicitudes/{id}/aprobar")
    public String aprobar(@PathVariable Long id, @RequestParam(defaultValue = "") String motivo,
                          HttpSession session, RedirectAttributes redirect) {
        try {
            adopcionService.aprobar(id, motivo, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "Solicitud aprobada. La mascota quedó «En proceso de adopción».");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/solicitudes";
    }

    @PostMapping("/solicitudes/{id}/rechazar")
    public String rechazar(@PathVariable Long id, @RequestParam(defaultValue = "") String motivo,
                           HttpSession session, RedirectAttributes redirect) {
        try {
            adopcionService.rechazar(id, motivo, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La solicitud fue rechazada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/solicitudes";
    }

    @PostMapping("/solicitudes/{id}/entregar")
    public String entregar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            adopcionService.confirmarEntrega(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "¡Entrega registrada! La mascota quedó adoptada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/solicitudes?vista=historial";
    }

    @GetMapping("/mis-solicitudes")
    public String misSolicitudes(HttpSession session, Model model) {
        model.addAttribute("solicitudes", adopcionService.deAdoptante(Sesion.actual(session).getId()));
        model.addAttribute("activo", "mis-solicitudes");
        return "mis-solicitudes";
    }

    @PostMapping("/mis-solicitudes/{id}/cancelar")
    public String cancelar(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            adopcionService.cancelar(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "Tu solicitud fue cancelada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mis-solicitudes";
    }
}
