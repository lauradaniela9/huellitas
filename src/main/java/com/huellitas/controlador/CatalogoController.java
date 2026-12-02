package com.huellitas.controlador;

import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.AdopcionService;
import com.huellitas.servicio.MascotaService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-12: catálogo de adopción. Cualquiera puede mirarlo, pero SOLO muestra mascotas declaradas Aptas.
// Solo el Adoptante puede enviar solicitudes (lo decide config/Permisos y lo vuelve a revisar el servicio).
@Controller
public class CatalogoController {

    private final MascotaService mascotaService;
    private final AdopcionService adopcionService;

    public CatalogoController(MascotaService mascotaService, AdopcionService adopcionService) {
        this.mascotaService = mascotaService;
        this.adopcionService = adopcionService;
    }

    @GetMapping("/adoptar")
    public String catalogo(@RequestParam(required = false) String especie,
                           @RequestParam(required = false) String edad,
                           @RequestParam(required = false) String tamano,
                           @RequestParam(required = false) String sexo,
                           Model model) {
        model.addAttribute("mascotas", mascotaService.disponibles(especie, edad, tamano, sexo));
        model.addAttribute("especies", MascotaService.ESPECIES);
        model.addAttribute("edades", MascotaService.EDADES);
        model.addAttribute("tamanos", MascotaService.TAMANOS);
        model.addAttribute("sexos", MascotaService.SEXOS);
        model.addAttribute("especieElegida", especie);
        model.addAttribute("edadElegida", edad);
        model.addAttribute("tamanoElegido", tamano);
        model.addAttribute("sexoElegido", sexo);
        model.addAttribute("activo", "adoptar");
        return "adoptar";
    }

    @GetMapping("/adoptar/{id}")
    public String detalle(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirect) {
        Mascota mascota = mascotaService.disponiblePorId(id);
        if (mascota == null) {
            redirect.addFlashAttribute("error", "Esa mascota ya no está disponible para adopción");
            return "redirect:/adoptar";
        }
        Usuario usuario = Sesion.actual(session);
        model.addAttribute("m", mascota);
        model.addAttribute("galeria", mascotaService.idsGaleria(id));
        model.addAttribute("vacunas", mascotaService.vacunas(id));
        model.addAttribute("viviendas", AdopcionService.VIVIENDAS);
        model.addAttribute("yaSolicito", usuario != null && usuario.esAdoptante()
                && adopcionService.tienePendiente(usuario.getId(), id));
        model.addAttribute("activo", "adoptar");
        return "adoptar-detalle";
    }

    @PostMapping("/adoptar/{id}/solicitar")
    public String solicitar(@PathVariable Long id,
                            @RequestParam(defaultValue = "") String motivo,
                            @RequestParam(required = false) String vivienda,
                            @RequestParam(defaultValue = "false") boolean otrasMascotas,
                            HttpSession session, RedirectAttributes redirect) {
        try {
            adopcionService.solicitar(id, motivo, vivienda, otrasMascotas, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "¡Tu solicitud fue enviada! El refugio la revisará pronto.");
            return "redirect:/mis-solicitudes";
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("motivo", motivo);
            return "redirect:/adoptar/" + id;
        }
    }
}
