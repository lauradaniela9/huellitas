package com.huellitas.controlador;

import com.huellitas.servicio.PanelService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// HU-16: resumen de mascotas y solicitudes por estado (solo Coordinador)
@Controller
public class ReporteController {

    private final PanelService panelService;

    public ReporteController(PanelService panelService) {
        this.panelService = panelService;
    }

    @GetMapping("/reportes")
    public String reportes(Model model) {
        model.addAttribute("r", panelService.reportes());
        model.addAttribute("activo", "reportes");
        return "reportes";
    }
}
