package com.huellitas.controlador;

import com.huellitas.modelo.TipoEvento;
import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.MascotaService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// pantallas del Veterinario (solo él entra: lo decide config/Permisos)
@Controller
public class VeterinariaController {

    private final MascotaService mascotaService;

    public VeterinariaController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    // Mascotas Rescatadas o En tratamiento que todavía necesitan valoración o seguimiento
    @GetMapping("/pendientes")
    public String pendientes(Model model) {
        model.addAttribute("mascotas", mascotaService.pendientesDeValoracion());
        model.addAttribute("sinEvaluacion", mascotaService.idsSinEvaluacion());
        model.addAttribute("titulo", "Pendientes de valoración");
        model.addAttribute("conFiltros", false);
        model.addAttribute("vacio", "No hay mascotas pendientes: todas ya tienen atención médica.");
        model.addAttribute("activo", "pendientes");
        return "mascotas";
    }

    // Todo lo que este veterinario ha registrado (evaluaciones, vacunas y cambios de estado)
    @GetMapping("/atenciones")
    public String atenciones(HttpSession session, Model model) {
        Usuario usuario = Sesion.actual(session);
        model.addAttribute("registros", mascotaService.registrosDe(usuario.getId(),
                List.of(TipoEvento.EVALUACION, TipoEvento.VACUNA, TipoEvento.ESTADO)));
        model.addAttribute("activo", "atenciones");
        return "atenciones";
    }
}
