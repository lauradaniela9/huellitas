package com.huellitas.controlador;

import com.huellitas.modelo.EventoMascota;
import com.huellitas.modelo.EstadoSolicitud;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.SolicitudAdopcion;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.EventoMascotaRepository;
import com.huellitas.repositorio.MascotaRepository;
import com.huellitas.repositorio.SolicitudAdopcionRepository;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// Historial de los últimos 7 días (lo ven todos los roles). Solo MUESTRA lo reciente: nada se borra de la base,
// los movimientos más viejos siguen en el historial de cada mascota.
@Controller
public class HistorialController {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter SOLO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EventoMascotaRepository eventoRepository;
    private final MascotaRepository mascotaRepository;
    private final SolicitudAdopcionRepository solicitudRepository;

    public HistorialController(EventoMascotaRepository eventoRepository, MascotaRepository mascotaRepository,
                               SolicitudAdopcionRepository solicitudRepository) {
        this.solicitudRepository = solicitudRepository;
        this.eventoRepository = eventoRepository;
        this.mascotaRepository = mascotaRepository;
    }

    @GetMapping("/historial")
    public String historial(@RequestParam(required = false) Long mascotaId, HttpSession session, Model model) {
        Usuario usuario = Sesion.actual(session);
        if (usuario.esAdoptante()) {
            return historialDelAdoptante(usuario, model);   // el adoptante NO ve lo que se hace con las mascotas
        }
        List<Mascota> todas = new ArrayList<>(mascotaRepository.findAll());
        todas.sort(Comparator.comparing((Mascota m) -> m.getNombre().toLowerCase()));
        model.addAttribute("mascotas", todas);
        model.addAttribute("activo", "historial");

        Mascota elegida = mascotaId == null ? null : mascotaRepository.findById(mascotaId).orElse(null);
        model.addAttribute("mascotaElegida", elegida);

        List<Object[]> filas = new ArrayList<>();   // {fecha para ordenar, datos}
        if (elegida != null) {
            // Historial completo de UNA mascota
            for (EventoMascota e : eventoRepository.findByMascotaIdOrderByIdAsc(elegida.getId())) {
                filas.add(new Object[]{e.getFecha(), filaDeEvento(e)});
            }
            filas.add(new Object[]{elegida.getFechaIngreso().atStartOfDay(), filaDeIngreso(elegida)});
        } else {
            // Todo lo de los últimos 7 días
            for (EventoMascota e : eventoRepository.findByFechaAfterOrderByIdDesc(LocalDateTime.now().minusDays(7))) {
                filas.add(new Object[]{e.getFecha(), filaDeEvento(e)});
            }
            for (Mascota m : mascotaRepository.findByFechaIngresoGreaterThanEqualOrderByIdDesc(LocalDate.now().minusDays(7))) {
                filas.add(new Object[]{m.getFechaIngreso().atStartOfDay(), filaDeIngreso(m)});
            }
        }
        filas.sort(Comparator.comparing((Object[] f) -> (LocalDateTime) f[0]).reversed());

        List<Map<String, Object>> lista = new ArrayList<>();
        for (Object[] f : filas) {
            @SuppressWarnings("unchecked")
            Map<String, Object> fila = (Map<String, Object>) f[1];
            lista.add(fila);
        }
        model.addAttribute("movimientos", lista);
        return "historial";
    }

    private Map<String, Object> filaDeEvento(EventoMascota e) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("mascotaId", e.getMascota().getId());
        fila.put("nombre", e.getMascota().getNombre());
        fila.put("titulo", e.getTipo().getEtiqueta());
        fila.put("icono", e.getTipo().getIcono());
        fila.put("fecha", e.getFecha().format(FORMATO));
        fila.put("detalle", e.getDetalle());
        fila.put("autor", e.getAutor().getNombre() + " (" + e.getAutor().getRol().getEtiqueta() + ")");
        return fila;
    }

    private Map<String, Object> filaDeIngreso(Mascota m) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("mascotaId", m.getId());
        fila.put("nombre", m.getNombre());
        fila.put("titulo", "Ingreso al refugio");
        fila.put("icono", "fa-solid fa-paw");
        fila.put("fecha", m.getFechaIngreso().format(SOLO_FECHA));
        fila.put("detalle", "Rescatada en " + m.getLugarRescate() + ".");
        fila.put("autor", m.getRegistradaPor().getNombre() + " (" + m.getRegistradaPor().getRol().getEtiqueta() + ")");
        return fila;
    }

    // Historial del Adoptante: solo lo que él hizo y las respuestas del refugio a SUS solicitudes
    private String historialDelAdoptante(Usuario usuario, Model model) {
        List<Object[]> filas = new ArrayList<>();
        for (SolicitudAdopcion sol : solicitudRepository.findByAdoptanteIdOrderByIdDesc(usuario.getId())) {
            String nombre = sol.getMascota().getNombre();
            filas.add(new Object[]{sol.getFecha(), filaPropia(nombre, "Solicitud enviada", "fa-solid fa-paper-plane",
                    sol.getFecha().format(FORMATO), "Enviaste tu solicitud de adopción para " + nombre + ".")});
            if (sol.getEstado() != EstadoSolicitud.PENDIENTE && sol.getFechaRespuesta() != null) {
                String titulo;
                String icono;
                String detalle;
                if (sol.getEstado() == EstadoSolicitud.APROBADA) {
                    titulo = "Solicitud aprobada";
                    icono = "fa-solid fa-circle-check";
                    detalle = "El refugio aprobó tu solicitud para " + nombre + ".";
                } else if (sol.getEstado() == EstadoSolicitud.RECHAZADA) {
                    titulo = "Solicitud rechazada";
                    icono = "fa-solid fa-circle-xmark";
                    detalle = "El refugio no pudo aceptar tu solicitud para " + nombre + ".";
                } else {
                    titulo = "Solicitud cancelada";
                    icono = "fa-solid fa-ban";
                    detalle = "Cancelaste tu solicitud para " + nombre + ".";
                }
                if (sol.getRespuesta() != null && sol.getEstado() != EstadoSolicitud.CANCELADA) {
                    detalle = detalle + " Motivo: " + sol.getRespuesta();
                }
                filas.add(new Object[]{sol.getFechaRespuesta(), filaPropia(nombre, titulo, icono,
                        sol.getFechaRespuesta().format(FORMATO), detalle)});
            }
        }
        filas.sort(Comparator.comparing((Object[] f) -> (LocalDateTime) f[0]).reversed());
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Object[] f : filas) {
            @SuppressWarnings("unchecked")
            Map<String, Object> fila = (Map<String, Object>) f[1];
            lista.add(fila);
        }
        model.addAttribute("movimientos", lista);
        model.addAttribute("mascotas", new ArrayList<Mascota>());
        model.addAttribute("mascotaElegida", null);
        model.addAttribute("activo", "historial");
        return "historial";
    }

    private Map<String, Object> filaPropia(String nombre, String titulo, String icono, String fecha, String detalle) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("nombre", nombre);
        fila.put("titulo", titulo);
        fila.put("icono", icono);
        fila.put("fecha", fecha);
        fila.put("detalle", detalle);
        return fila;
    }
}
