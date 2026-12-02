package com.huellitas.servicio;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.EstadoSolicitud;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.SolicitudAdopcion;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.MascotaRepository;
import com.huellitas.repositorio.SolicitudAdopcionRepository;
import com.huellitas.repositorio.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Sprint 3 (HU-12 a HU-15): solicitudes de adopción.
// Flujo: el Adoptante solicita una mascota Apta -> el Coordinador la aprueba o la rechaza indicando el motivo
//        -> si aprueba, la mascota queda "En proceso de adopción" -> el Veterinario registra la revisión médica final
//        -> el Coordinador registra la entrega (la mascota queda "Adoptada" y su ficha se bloquea).
@Service
public class AdopcionService {

    public static final List<String> VIVIENDAS = List.of("Casa", "Apartamento", "Finca o casa campestre");

    private final SolicitudAdopcionRepository solicitudRepository;
    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MascotaService mascotaService;

    public AdopcionService(SolicitudAdopcionRepository solicitudRepository, MascotaRepository mascotaRepository,
                           UsuarioRepository usuarioRepository, MascotaService mascotaService) {
        this.solicitudRepository = solicitudRepository;
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.mascotaService = mascotaService;
    }

    // ================= Adoptante =================

    // HU-12: enviar una solicitud (la mascota debe ser Apta, el adoptante debe tener sus datos de contacto
    // completos y no puede tener otra solicitud pendiente para la misma mascota)
    @Transactional
    public SolicitudAdopcion solicitar(Long idMascota, String motivo, String vivienda, boolean otrasMascotas, Usuario adoptante) {
        if (adoptante == null || !adoptante.esAdoptante()) {
            throw new AccesoDenegadoException("Solo un adoptante puede enviar solicitudes de adopción.");
        }
        Usuario datos = usuarioRepository.findById(adoptante.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario"));
        if (!datos.tieneDatosDeContacto()) {
            throw new IllegalArgumentException("Completa tu nombre, correo y teléfono en «Mi perfil» antes de enviar una solicitud");
        }
        Mascota mascota = mascotaRepository.findById(idMascota)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la mascota"));
        if (!mascota.estaDisponible()) {
            throw new IllegalArgumentException("Esta mascota ya no está disponible para adopción");
        }
        if (motivo == null || motivo.trim().length() < 20) {
            throw new IllegalArgumentException("Cuéntanos con al menos 20 caracteres por qué quieres adoptarla");
        }
        if (motivo.trim().length() > 1000) {
            throw new IllegalArgumentException("El motivo puede tener hasta 1000 caracteres");
        }
        if (vivienda == null || !VIVIENDAS.contains(vivienda)) {
            throw new IllegalArgumentException("Elige el tipo de vivienda");
        }
        if (solicitudRepository.existsByAdoptanteIdAndMascotaIdAndEstado(datos.getId(), idMascota, EstadoSolicitud.PENDIENTE)) {
            throw new IllegalArgumentException("Ya tienes una solicitud pendiente para esta mascota");
        }

        SolicitudAdopcion solicitud = new SolicitudAdopcion();
        solicitud.setMascota(mascota);
        solicitud.setAdoptante(datos);
        solicitud.setFecha(LocalDateTime.now());
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        solicitud.setMotivo(motivo.trim());
        solicitud.setVivienda(vivienda);
        solicitud.setOtrasMascotas(otrasMascotas);
        return solicitudRepository.save(solicitud);
    }

    // El Adoptante cancela una solicitud suya que sigue pendiente
    @Transactional
    public void cancelar(Long idSolicitud, Usuario adoptante) {
        SolicitudAdopcion solicitud = buscarObligatoria(idSolicitud);
        if (adoptante == null || !solicitud.getAdoptante().getId().equals(adoptante.getId())) {
            throw new AccesoDenegadoException("Solo puedes gestionar tus propias solicitudes.");
        }
        if (!solicitud.estaPendiente()) {
            throw new IllegalArgumentException("Solo se pueden cancelar las solicitudes pendientes");
        }
        solicitud.setEstado(EstadoSolicitud.CANCELADA);
        solicitud.setFechaRespuesta(LocalDateTime.now());   // fecha en que la canceló (para su historial)
        solicitudRepository.save(solicitud);
    }

    // HU-13: solo las solicitudes de ese adoptante (nunca las de otros)
    @Transactional(readOnly = true)
    public List<SolicitudAdopcion> deAdoptante(Long idAdoptante) {
        return solicitudRepository.findByAdoptanteIdOrderByIdDesc(idAdoptante);
    }

    @Transactional(readOnly = true)
    public boolean tienePendiente(Long idAdoptante, Long idMascota) {
        return solicitudRepository.existsByAdoptanteIdAndMascotaIdAndEstado(idAdoptante, idMascota, EstadoSolicitud.PENDIENTE);
    }

    // ================= Coordinador =================

    // Pendientes (la más antigua primero), o todas / las de un estado para el historial
    @Transactional(readOnly = true)
    public List<SolicitudAdopcion> listar(EstadoSolicitud estado) {
        if (estado == null) {
            return solicitudRepository.findAllByOrderByIdDesc();
        }
        return estado == EstadoSolicitud.PENDIENTE
                ? solicitudRepository.findByEstadoOrderByIdAsc(estado)
                : solicitudRepository.findByEstadoOrderByIdDesc(estado);
    }

    // Ids de mascotas (de estas solicitudes) que ya tienen la revisión médica final del Veterinario
    @Transactional(readOnly = true)
    public Set<Long> mascotasConRevisionFinal(List<SolicitudAdopcion> solicitudes) {
        Set<Long> ids = new HashSet<>();
        for (SolicitudAdopcion s : solicitudes) {
            if (mascotaService.tieneRevisionFinal(s.getMascota().getId())) {
                ids.add(s.getMascota().getId());
            }
        }
        return ids;
    }

    // HU-14: aprobar indicando el motivo. La mascota pasa a "En proceso de adopción" y las demás
    // solicitudes pendientes de esa mascota se rechazan.
    @Transactional
    public void aprobar(Long idSolicitud, String motivo, Usuario coordinador) {
        exigirCoordinador(coordinador);
        SolicitudAdopcion solicitud = buscarObligatoria(idSolicitud);
        if (!solicitud.estaPendiente()) {
            throw new IllegalArgumentException("Esta solicitud ya fue resuelta");
        }
        validarMotivo(motivo, "la aprobación");
        Mascota mascota = solicitud.getMascota();
        if (!mascota.estaDisponible()) {
            throw new IllegalArgumentException("La mascota ya no está disponible para adopción");
        }
        Usuario quien = usuarioRepository.findById(coordinador.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario"));

        resolver(solicitud, EstadoSolicitud.APROBADA, motivo, quien);
        mascotaService.cambiarEstadoPorAdopcion(mascota, EstadoMascota.EN_PROCESO_ADOPCION, quien,
                "Solicitud aprobada para " + solicitud.getAdoptante().getNombre());

        for (SolicitudAdopcion otra : solicitudRepository.findByMascotaIdAndEstado(mascota.getId(), EstadoSolicitud.PENDIENTE)) {
            if (!otra.getId().equals(solicitud.getId())) {
                resolver(otra, EstadoSolicitud.RECHAZADA, "La mascota fue asignada a otra solicitud.", quien);
            }
        }
    }

    // HU-14: rechazar indicando el motivo
    @Transactional
    public void rechazar(Long idSolicitud, String motivo, Usuario coordinador) {
        exigirCoordinador(coordinador);
        SolicitudAdopcion solicitud = buscarObligatoria(idSolicitud);
        if (!solicitud.estaPendiente()) {
            throw new IllegalArgumentException("Esta solicitud ya fue resuelta");
        }
        validarMotivo(motivo, "el rechazo");
        Usuario quien = usuarioRepository.findById(coordinador.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario"));
        resolver(solicitud, EstadoSolicitud.RECHAZADA, motivo, quien);
    }

    // HU-15: registrar la entrega. Solo si el Veterinario registró la revisión médica final (CR-001).
    @Transactional
    public void confirmarEntrega(Long idSolicitud, Usuario coordinador) {
        exigirCoordinador(coordinador);
        SolicitudAdopcion solicitud = buscarObligatoria(idSolicitud);
        Mascota mascota = solicitud.getMascota();
        if (solicitud.getEstado() != EstadoSolicitud.APROBADA || mascota.getEstado() != EstadoMascota.EN_PROCESO_ADOPCION) {
            throw new IllegalArgumentException("Solo se puede entregar una mascota con adopción aprobada y en proceso");
        }
        if (!mascotaService.tieneRevisionFinal(mascota.getId())) {
            throw new IllegalArgumentException("No se puede entregar: el veterinario todavía no registró la revisión médica final de " + mascota.getNombre());
        }
        Usuario quien = usuarioRepository.findById(coordinador.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario"));
        mascotaService.cambiarEstadoPorAdopcion(mascota, EstadoMascota.ADOPTADA, quien,
                "Entregada a " + solicitud.getAdoptante().getNombre());
    }

    // ----------------- ayudas privadas -----------------
    private void exigirCoordinador(Usuario usuario) {
        if (usuario == null || !usuario.esCoordinador()) {
            throw new AccesoDenegadoException("Solo el coordinador resuelve solicitudes de adopción.");
        }
    }

    private void validarMotivo(String motivo, String de) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Escribe el motivo de " + de);
        }
        if (motivo.trim().length() > 500) {
            throw new IllegalArgumentException("El motivo puede tener hasta 500 caracteres");
        }
    }

    private SolicitudAdopcion buscarObligatoria(Long id) {
        return solicitudRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la solicitud"));
    }

    private void resolver(SolicitudAdopcion solicitud, EstadoSolicitud estado, String respuesta, Usuario quien) {
        solicitud.setEstado(estado);
        solicitud.setRespuesta(respuesta.trim());
        solicitud.setFechaRespuesta(LocalDateTime.now());
        solicitud.setResueltaPor(quien);
        solicitudRepository.save(solicitud);
    }
}
