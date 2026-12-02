package com.huellitas.servicio;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.EstadoTarea;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.Rol;
import com.huellitas.modelo.Tarea;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.MascotaRepository;
import com.huellitas.repositorio.TareaRepository;
import com.huellitas.repositorio.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// tareas que el Coordinador asigna a los voluntarios
@Service
public class TareaService {

    public static final List<String> TIPOS = List.of("Paseo", "Alimentación", "Actividad de cuidado", "Limpieza", "Otra");

    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final MascotaRepository mascotaRepository;

    public TareaService(TareaRepository tareaRepository, UsuarioRepository usuarioRepository,
                        MascotaRepository mascotaRepository) {
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.mascotaRepository = mascotaRepository;
    }

    // Coordinador: asignar una tarea a un voluntario
    @Transactional
    public Tarea crear(String titulo, String descripcion, String tipo, Long idMascota, Long idVoluntario,
                       LocalDate fechaLimite, Usuario coordinador) {
        if (coordinador == null || !coordinador.esCoordinador()) {
            throw new AccesoDenegadoException("Solo el coordinador asigna tareas.");
        }
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título de la tarea es obligatorio");
        }
        if (titulo.trim().length() > 100) {
            throw new IllegalArgumentException("El título puede tener hasta 100 caracteres");
        }
        if (descripcion != null && descripcion.trim().length() > 500) {
            throw new IllegalArgumentException("La descripción puede tener hasta 500 caracteres");
        }
        if (tipo == null || !TIPOS.contains(tipo)) {
            throw new IllegalArgumentException("Elige el tipo de tarea");
        }
        if (idVoluntario == null) {
            throw new IllegalArgumentException("Elige a qué voluntario se le asigna");
        }
        Usuario voluntario = usuarioRepository.findById(idVoluntario)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró al voluntario"));
        if (voluntario.getRol() != Rol.VOLUNTARIO || !voluntario.isActivo()) {
            throw new IllegalArgumentException("Solo se pueden asignar tareas a voluntarios activos");
        }
        Mascota mascota = null;
        if (idMascota != null) {
            mascota = mascotaRepository.findById(idMascota)
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró la mascota"));
            if (mascota.getEstado() == EstadoMascota.ADOPTADA) {
                throw new IllegalArgumentException("No se pueden asignar tareas para una mascota ya adoptada");
            }
        }
        if (fechaLimite != null && fechaLimite.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha límite no puede ser anterior a hoy");
        }

        Tarea tarea = new Tarea();
        tarea.setTitulo(titulo.trim());
        tarea.setDescripcion(descripcion == null || descripcion.isBlank() ? null : descripcion.trim());
        tarea.setTipo(tipo);
        tarea.setMascota(mascota);
        tarea.setVoluntario(voluntario);
        tarea.setCreadaPor(usuarioRepository.findById(coordinador.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario")));
        tarea.setFechaCreacion(LocalDateTime.now());
        tarea.setFechaLimite(fechaLimite);
        tarea.setEstado(EstadoTarea.PENDIENTE);
        return tareaRepository.save(tarea);
    }

    // Coordinador: borrar una tarea que todavía no se ha empezado
    @Transactional
    public void eliminar(Long idTarea, Usuario coordinador) {
        if (coordinador == null || !coordinador.esCoordinador()) {
            throw new AccesoDenegadoException("Solo el coordinador gestiona las tareas.");
        }
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la tarea"));
        if (tarea.getEstado() != EstadoTarea.PENDIENTE) {
            throw new IllegalArgumentException("Solo se pueden eliminar las tareas pendientes");
        }
        tareaRepository.delete(tarea);
    }

    // Voluntario: actualiza el estado de SUS tareas (Pendiente -> En curso -> Completada)
    @Transactional
    public void cambiarEstado(Long idTarea, EstadoTarea nuevo, Usuario voluntario) {
        Tarea tarea = tareaRepository.findById(idTarea)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la tarea"));
        if (voluntario == null || !voluntario.esVoluntario() || !tarea.getVoluntario().getId().equals(voluntario.getId())) {
            throw new AccesoDenegadoException("Solo puedes actualizar las tareas que te asignaron.");
        }
        boolean valido = (tarea.getEstado() == EstadoTarea.PENDIENTE && nuevo == EstadoTarea.EN_CURSO)
                || (tarea.getEstado() == EstadoTarea.PENDIENTE && nuevo == EstadoTarea.COMPLETADA)
                || (tarea.getEstado() == EstadoTarea.EN_CURSO && nuevo == EstadoTarea.COMPLETADA);
        if (!valido) {
            throw new IllegalArgumentException("Ese cambio de estado no está permitido");
        }
        tarea.setEstado(nuevo);
        if (nuevo == EstadoTarea.COMPLETADA) {
            tarea.setFechaCompletada(LocalDateTime.now());
        }
        tareaRepository.save(tarea);
    }

    @Transactional(readOnly = true)
    public List<Tarea> listar(EstadoTarea estado) {
        return estado == null ? tareaRepository.findAllByOrderByIdDesc() : tareaRepository.findByEstadoOrderByIdDesc(estado);
    }

    // Solo las tareas de ese voluntario
    @Transactional(readOnly = true)
    public List<Tarea> deVoluntario(Long idVoluntario) {
        return tareaRepository.findByVoluntarioIdOrderByIdDesc(idVoluntario);
    }
}
