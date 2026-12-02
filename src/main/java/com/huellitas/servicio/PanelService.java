package com.huellitas.servicio;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.EstadoSalud;
import com.huellitas.modelo.EstadoSolicitud;
import com.huellitas.modelo.EstadoTarea;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.Rol;
import com.huellitas.modelo.SolicitudAdopcion;
import com.huellitas.modelo.Tarea;
import com.huellitas.modelo.TipoEvento;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.EventoMascotaRepository;
import com.huellitas.repositorio.MascotaRepository;
import com.huellitas.repositorio.SolicitudAdopcionRepository;
import com.huellitas.repositorio.TareaRepository;
import com.huellitas.repositorio.UsuarioRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// datos REALES (consultas a la base) para el panel de cada rol.
// Cada método devuelve un mapa que la plantilla del panel recorre.
@Service
@Transactional(readOnly = true)
public class PanelService {

    private final UsuarioRepository usuarioRepository;
    private final MascotaRepository mascotaRepository;
    private final EventoMascotaRepository eventoRepository;
    private final SolicitudAdopcionRepository solicitudRepository;
    private final MascotaService mascotaService;
    private final TareaRepository tareaRepository;

    public PanelService(UsuarioRepository usuarioRepository, MascotaRepository mascotaRepository,
                        EventoMascotaRepository eventoRepository,
                        SolicitudAdopcionRepository solicitudRepository, MascotaService mascotaService,
                        TareaRepository tareaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.mascotaRepository = mascotaRepository;
        this.eventoRepository = eventoRepository;
        this.solicitudRepository = solicitudRepository;
        this.mascotaService = mascotaService;
        this.tareaRepository = tareaRepository;
    }

    // Nombre de la plantilla del panel según el rol
    public static String vistaDelRol(Rol rol) {
        return "panel-" + rol.name().toLowerCase();
    }

    // ================= Coordinador =================
    public Map<String, Object> coordinador() {
        Map<String, Object> p = new LinkedHashMap<>();
        long totalMascotas = mascotaRepository.count();
        p.put("totalMascotas", totalMascotas);
        p.put("mascotasPorEstado", mascotasPorEstado(totalMascotas));
        p.put("aptas", mascotaRepository.countByEstado(EstadoMascota.APTA));
        p.put("enProceso", mascotaRepository.countByEstado(EstadoMascota.EN_PROCESO_ADOPCION));
        p.put("adoptadas", mascotaRepository.countByEstado(EstadoMascota.ADOPTADA));
        p.put("solicitudesPendientes", solicitudRepository.countByEstado(EstadoSolicitud.PENDIENTE));
        p.put("pendientes", solicitudRepository.findByEstadoOrderByIdAsc(EstadoSolicitud.PENDIENTE).stream().limit(5).toList());
        p.put("usuariosActivos", usuarioRepository.countByActivo(true));
        p.put("usuariosInactivos", usuarioRepository.countByActivo(false));
        p.put("voluntarios", usuarioRepository.countByRolAndActivoTrue(Rol.VOLUNTARIO));
        p.put("tareasPendientes", tareaRepository.countByEstado(EstadoTarea.PENDIENTE));
        p.put("tareasEnCurso", tareaRepository.countByEstado(EstadoTarea.EN_CURSO));
        p.put("tareasCompletadas", tareaRepository.countByEstado(EstadoTarea.COMPLETADA));
        long vencidas = tareaRepository.findAllByOrderByIdDesc().stream().filter(Tarea::estaVencida).count();
        p.put("tareasVencidas", vencidas);
        return p;
    }

    // ================= Rescatista =================
    public Map<String, Object> rescatista(Usuario usuario) {
        Map<String, Object> p = new LinkedHashMap<>();
        Long id = usuario.getId();
        long total = mascotaRepository.countByRegistradaPorId(id);
        p.put("total", total);
        List<Mascota> propias = mascotaRepository.findByRegistradaPorIdOrderByIdDesc(id);
        LocalDate hoy = LocalDate.now();
        long esteMes = propias.stream()
                .filter(m -> m.getFechaIngreso() != null
                        && m.getFechaIngreso().getYear() == hoy.getYear()
                        && m.getFechaIngreso().getMonth() == hoy.getMonth())
                .count();
        p.put("esteMes", esteMes);
        List<Map<String, Object>> porEstado = new ArrayList<>();
        for (EstadoMascota e : EstadoMascota.values()) {
            porEstado.add(fila(e.getEtiqueta(), mascotaRepository.countByRegistradaPorIdAndEstado(id, e),
                    "estado-" + e.name().toLowerCase(), total));
        }
        p.put("porEstado", porEstado);
        p.put("ultimas", propias.stream().limit(5).toList());
        return p;
    }

    // ================= Veterinario =================
    public Map<String, Object> veterinario(Usuario usuario) {
        Map<String, Object> p = new LinkedHashMap<>();
        Long id = usuario.getId();
        List<TipoEvento> medicos = List.of(TipoEvento.EVALUACION, TipoEvento.VACUNA, TipoEvento.ESTADO);
        List<Mascota> sinEvaluacion = mascotaRepository.findSinEventos(List.of(EstadoMascota.RESCATADA, EstadoMascota.EN_TRATAMIENTO,
                EstadoMascota.APTA, EstadoMascota.EN_PROCESO_ADOPCION), List.of(TipoEvento.EVALUACION, TipoEvento.VACUNA));
        p.put("sinEvaluacion", sinEvaluacion.size());
        p.put("sinEvaluacionLista", sinEvaluacion.stream().limit(6).toList());
        p.put("enTratamiento", mascotaRepository.countByEstado(EstadoMascota.EN_TRATAMIENTO));
        p.put("rescatadas", mascotaRepository.countByEstado(EstadoMascota.RESCATADA));
        p.put("aptas", mascotaRepository.countByEstado(EstadoMascota.APTA));
        p.put("atendidas", eventoRepository.contarMascotasAtendidas(id, List.of(TipoEvento.EVALUACION, TipoEvento.VACUNA)));
        p.put("evaluaciones", eventoRepository.countByAutorIdAndTipo(id, TipoEvento.EVALUACION));
        p.put("vacunas", eventoRepository.countByAutorIdAndTipo(id, TipoEvento.VACUNA));
        p.put("revisionFinal", mascotaService.pendientesDeRevisionFinal());
        p.put("recientes", eventoRepository.findTop8ByAutorIdAndTipoInOrderByIdDesc(id, medicos));
        return p;
    }

    // ================= Voluntario =================
    public Map<String, Object> voluntario(Usuario usuario) {
        Map<String, Object> p = new LinkedHashMap<>();
        Long id = usuario.getId();
        p.put("pendientes", tareaRepository.countByVoluntarioIdAndEstado(id, EstadoTarea.PENDIENTE));
        p.put("enCurso", tareaRepository.countByVoluntarioIdAndEstado(id, EstadoTarea.EN_CURSO));
        p.put("completadas", tareaRepository.countByVoluntarioIdAndEstado(id, EstadoTarea.COMPLETADA));
        List<Tarea> abiertas = tareaRepository.findByVoluntarioIdOrderByIdDesc(id).stream()
                .filter(t -> t.getEstado() != EstadoTarea.COMPLETADA).limit(6).toList();
        p.put("abiertas", abiertas);
        p.put("cuidados", eventoRepository.countByAutorIdAndTipo(id, TipoEvento.CUIDADO));
        p.put("ultimosCuidados", eventoRepository.findTop8ByAutorIdAndTipoInOrderByIdDesc(id, List.of(TipoEvento.CUIDADO)));
        return p;
    }

    // ================= Adoptante =================
    public Map<String, Object> adoptante(Usuario usuario) {
        Map<String, Object> p = new LinkedHashMap<>();
        Long id = usuario.getId();
        p.put("disponibles", mascotaRepository.countByEstado(EstadoMascota.APTA));
        p.put("pendientes", solicitudRepository.countByAdoptanteIdAndEstado(id, EstadoSolicitud.PENDIENTE));
        p.put("aprobadas", solicitudRepository.countByAdoptanteIdAndEstado(id, EstadoSolicitud.APROBADA));
        p.put("rechazadas", solicitudRepository.countByAdoptanteIdAndEstado(id, EstadoSolicitud.RECHAZADA));
        List<SolicitudAdopcion> mias = solicitudRepository.findByAdoptanteIdOrderByIdDesc(id);
        p.put("ultimas", mias.stream().limit(4).toList());
        p.put("destacadas", mascotaRepository.findByEstadoOrderByIdDesc(EstadoMascota.APTA).stream().limit(3).toList());
        return p;
    }

    // ================= HU-16: reportes del Coordinador =================
    public Map<String, Object> reportes() {
        Map<String, Object> r = new LinkedHashMap<>();
        long totalMascotas = mascotaRepository.count();
        r.put("totalMascotas", totalMascotas);
        r.put("mascotasPorEstado", mascotasPorEstado(totalMascotas));

        List<Map<String, Object>> porEspecie = new ArrayList<>();
        for (String especie : MascotaService.ESPECIES) {
            porEspecie.add(fila(especie, mascotaRepository.countByEspecie(especie), "estado-adoptada", totalMascotas));
        }
        r.put("porEspecie", porEspecie);

        List<Mascota> todas = mascotaRepository.findAll();
        List<Map<String, Object>> porSalud = new ArrayList<>();
        for (EstadoSalud s : EstadoSalud.values()) {
            long n = todas.stream().filter(m -> m.getEstadoSalud() == s).count();
            porSalud.add(fila(s.getEtiqueta(), n, "salud-" + s.name().toLowerCase(), totalMascotas));
        }
        r.put("porSalud", porSalud);

        long totalSolicitudes = solicitudRepository.count();
        r.put("totalSolicitudes", totalSolicitudes);
        List<Map<String, Object>> porSolicitud = new ArrayList<>();
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            porSolicitud.add(fila(e.getEtiqueta(), solicitudRepository.countByEstado(e), "estado-" + e.name().toLowerCase(), totalSolicitudes));
        }
        r.put("solicitudesPorEstado", porSolicitud);

        long totalTareas = tareaRepository.count();
        r.put("totalTareas", totalTareas);
        List<Map<String, Object>> porTarea = new ArrayList<>();
        for (EstadoTarea e : EstadoTarea.values()) {
            porTarea.add(fila(e.getEtiqueta(), tareaRepository.countByEstado(e), "estado-" + e.name().toLowerCase(), totalTareas));
        }
        r.put("tareasPorEstado", porTarea);

        long totalUsuarios = usuarioRepository.count();
        r.put("totalUsuarios", totalUsuarios);
        r.put("usuariosActivos", usuarioRepository.countByActivo(true));
        List<Map<String, Object>> porRol = new ArrayList<>();
        for (Rol rol : Rol.values()) {
            porRol.add(fila(rol.getEtiqueta(), usuarioRepository.countByRol(rol), "rol-" + rol.name().toLowerCase(), totalUsuarios));
        }
        r.put("usuariosPorRol", porRol);
        r.put("adoptadas", mascotaRepository.countByEstado(EstadoMascota.ADOPTADA));
        return r;
    }

    // ----------------- ayudas privadas -----------------
    private List<Map<String, Object>> mascotasPorEstado(long total) {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (EstadoMascota e : EstadoMascota.values()) {
            lista.add(fila(e.getEtiqueta(), mascotaRepository.countByEstado(e), "estado-" + e.name().toLowerCase(), total));
        }
        return lista;
    }

    // Una fila de estadística: etiqueta, total, clase de color y porcentaje (para dibujar la barra)
    private Map<String, Object> fila(String etiqueta, long total, String clase, long base) {
        Map<String, Object> fila = new LinkedHashMap<>();
        fila.put("etiqueta", etiqueta);
        fila.put("total", total);
        fila.put("clase", clase);
        fila.put("porcentaje", base == 0 ? 0 : Math.round(total * 100.0 / base));
        return fila;
    }
}
