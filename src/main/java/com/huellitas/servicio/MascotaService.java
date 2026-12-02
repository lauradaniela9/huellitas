package com.huellitas.servicio;

import com.huellitas.config.Permisos;
import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.EstadoSalud;
import com.huellitas.modelo.EventoMascota;
import com.huellitas.modelo.FotoMascota;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.TipoEvento;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.EventoMascotaRepository;
import com.huellitas.repositorio.FotoMascotaRepository;
import com.huellitas.repositorio.MascotaRepository;
import com.huellitas.repositorio.UsuarioRepository;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MascotaService {

    // D-01: especies permitidas
    public static final List<String> ESPECIES = List.of("Perro", "Gato", "Otro");
    public static final List<String> SEXOS = List.of("Macho", "Hembra");
    public static final List<String> TAMANOS = List.of("Pequeño", "Mediano", "Grande");
    // D-04: formatos y tamaño máximo de la foto
    private static final Set<String> TIPOS_FOTO = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAXIMO_FOTO = 2L * 1024 * 1024;   // 2 MB
    private static final int MAXIMO_FOTOS_EXTRA = 4;

    public static final List<String> EDADES = List.of("Cachorro", "Joven", "Adulto", "Senior");
    // CR-001: la revisión médica final empieza con este texto en el historial
    public static final String REVISION_FINAL = "Revisión médica final";

    // HU-10: cuidados que registra el Voluntario
    public static final List<String> CUIDADOS = List.of("Paseo", "Alimentación", "Actividad de cuidado");

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MascotaRepository mascotaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EventoMascotaRepository eventoRepository;
    private final FotoMascotaRepository fotoRepository;

    public MascotaService(MascotaRepository mascotaRepository, UsuarioRepository usuarioRepository,
                          EventoMascotaRepository eventoRepository, FotoMascotaRepository fotoRepository) {
        this.mascotaRepository = mascotaRepository;
        this.usuarioRepository = usuarioRepository;
        this.eventoRepository = eventoRepository;
        this.fotoRepository = fotoRepository;
    }

    // ================= Registro y edición de la ficha de ingreso =================

    // HU-05 / RF-07: registrar una mascota (nace en RESCATADA, con fecha de ingreso y autor)
    @Transactional
    public Mascota registrar(DatosFicha datos, MultipartFile foto, Usuario autor) {
        if (autor == null || !autor.puedeRegistrarMascotas()) {
            throw new AccesoDenegadoException("Tu rol no puede registrar mascotas.");
        }
        validarFicha(datos);

        Mascota mascota = new Mascota();
        aplicarFicha(mascota, datos);
        mascota.setEstado(EstadoMascota.RESCATADA);
        if (mascota.getFechaIngreso() == null) {
            mascota.setFechaIngreso(LocalDate.now());
        }
        mascota.setRegistradaPor(usuarioRepository.findById(autor.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario")));

        // La foto es opcional (D-04)
        FotoMascota fotoMascota = crearFoto(foto);
        if (fotoMascota != null) {
            mascota.setFoto(fotoMascota);
        }
        return mascotaRepository.save(mascota);
    }

    // el Coordinador edita cualquier ficha; el Rescatista solo las que él creó
    @Transactional
    public Mascota editarFicha(Long idMascota, DatosFicha datos, MultipartFile fotoNueva, Usuario actor) {
        Mascota mascota = mascotaEditable(idMascota);
        exigirPermisoDeFicha(mascota, actor);
        validarFicha(datos);
        aplicarFicha(mascota, datos);
        if (mascota.getFechaIngreso() == null) {
            mascota.setFechaIngreso(LocalDate.now());
        }
        FotoMascota nueva = crearFoto(fotoNueva);
        if (nueva != null) {
            FotoMascota anterior = mascota.getFoto();
            fotoRepository.save(nueva);
            mascota.setFoto(nueva);      // la foto nueva pasa a ser la principal
            mascotaRepository.save(mascota);
            mascotaRepository.flush();
            if (anterior != null) {
                fotoRepository.delete(anterior);   // se borra la foto anterior
            }
            return mascota;
        }
        return mascotaRepository.save(mascota);
    }

    // agrega una foto extra a la galería (máximo 4 además de la principal)
    @Transactional
    public void agregarFoto(Long idMascota, MultipartFile foto, Usuario actor) {
        Mascota mascota = mascotaEditable(idMascota);
        exigirPermisoDeFicha(mascota, actor);
        FotoMascota nueva = crearFoto(foto);
        if (nueva == null) {
            throw new IllegalArgumentException("Elige una foto para agregar");
        }
        if (fotoRepository.idsDeGaleria(idMascota).size() >= MAXIMO_FOTOS_EXTRA) {
            throw new IllegalArgumentException("Solo se pueden agregar " + MAXIMO_FOTOS_EXTRA + " fotos extra por mascota");
        }
        nueva.setMascota(mascota);
        fotoRepository.save(nueva);
    }

    // El Coordinador borra la foto principal
    @Transactional
    public void eliminarFotoPrincipal(Long idMascota, Usuario actor) {
        exigirCoordinador(actor);
        Mascota mascota = mascotaEditable(idMascota);
        FotoMascota foto = mascota.getFoto();
        if (foto == null) {
            throw new IllegalArgumentException("La mascota no tiene foto principal");
        }
        mascota.setFoto(null);
        mascotaRepository.save(mascota);
        mascotaRepository.flush();
        fotoRepository.delete(foto);
    }

    // El Coordinador borra una foto de la galería
    @Transactional
    public void eliminarFotoDeGaleria(Long idMascota, Long idFoto, Usuario actor) {
        exigirCoordinador(actor);
        mascotaEditable(idMascota);
        FotoMascota foto = fotoRepository.findById(idFoto).orElse(null);
        if (foto == null || foto.getMascota() == null || !foto.getMascota().getId().equals(idMascota)) {
            throw new IllegalArgumentException("No se encontró la foto");
        }
        fotoRepository.delete(foto);
    }

    private void exigirCoordinador(Usuario actor) {
        if (actor == null || !actor.esCoordinador()) {
            throw new AccesoDenegadoException("Solo el coordinador puede borrar fotos.");
        }
    }

    // ================= Consultas =================

    // HU-06 / RF-08: buscar por nombre, estado y/o especie (todo el personal ve TODAS las mascotas)
    @Transactional(readOnly = true)
    public List<Mascota> buscar(String nombre, EstadoMascota estado, String especie) {
        String texto = nombre == null ? "" : nombre.trim();
        List<Mascota> lista = estado == null
                ? mascotaRepository.findByNombreContainingIgnoreCaseOrderByIdDesc(texto)
                : mascotaRepository.findByNombreContainingIgnoreCaseAndEstadoOrderByIdDesc(texto, estado);
        if (especie == null || especie.isBlank()) {
            return lista;
        }
        return lista.stream().filter(m -> especie.equals(m.getEspecie())).toList();
    }

    // HU-12: catálogo del Adoptante y de la página pública. Solo mascotas APTAS, con filtros opcionales.
    @Transactional(readOnly = true)
    public List<Mascota> disponibles(String especie, String edad, String tamano, String sexo) {
        return mascotaRepository.findByEstadoOrderByIdDesc(EstadoMascota.APTA).stream()
                .filter(m -> vacio(especie) || especie.equals(m.getEspecie()))
                .filter(m -> vacio(edad) || edad.equals(m.getEdadCategoria()))
                .filter(m -> vacio(tamano) || tamano.equals(m.getTamano()))
                .filter(m -> vacio(sexo) || sexo.equals(m.getSexo()))
                .toList();
    }

    // Las primeras mascotas disponibles (página de inicio y panel del Adoptante)
    @Transactional(readOnly = true)
    public List<Mascota> destacadas(int limite) {
        return mascotaRepository.findByEstadoOrderByIdDesc(EstadoMascota.APTA).stream().limit(limite).toList();
    }

    // Una mascota del catálogo: null si no existe o si NO está Apta (el Adoptante no la puede ver)
    @Transactional(readOnly = true)
    public Mascota disponiblePorId(Long id) {
        Mascota mascota = mascotaRepository.findById(id).orElse(null);
        return mascota != null && mascota.estaDisponible() ? mascota : null;
    }

    // Vacunas aplicadas (lo único médico que ve el Adoptante)
    @Transactional(readOnly = true)
    public List<EventoMascota> vacunas(Long idMascota) {
        return eventoRepository.findByMascotaIdOrderByIdAsc(idMascota).stream()
                .filter(e -> e.getTipo() == TipoEvento.VACUNA).toList();
    }

    // CR-001: ¿ya tiene la revisión médica final?
    @Transactional(readOnly = true)
    public boolean tieneRevisionFinal(Long idMascota) {
        return eventoRepository.existsByMascotaIdAndTipoAndDetalleStartingWith(idMascota, TipoEvento.EVALUACION, REVISION_FINAL);
    }

    // Mascotas aprobadas (En proceso de adopción) a las que todavía les falta la revisión médica final
    @Transactional(readOnly = true)
    public List<Mascota> pendientesDeRevisionFinal() {
        return mascotaRepository.findByEstadoOrderByIdDesc(EstadoMascota.EN_PROCESO_ADOPCION).stream()
                .filter(m -> !tieneRevisionFinal(m.getId())).toList();
    }

    // "Mis rescates" del Rescatista
    @Transactional(readOnly = true)
    public List<Mascota> deRescatista(Long idRescatista) {
        return mascotaRepository.findByRegistradaPorIdOrderByIdDesc(idRescatista);
    }

    // Estados de mascotas que todavía no están adoptadas
    private static final List<EstadoMascota> ESTADOS_ABIERTOS = List.of(EstadoMascota.RESCATADA,
            EstadoMascota.EN_TRATAMIENTO, EstadoMascota.APTA, EstadoMascota.EN_PROCESO_ADOPCION);
    // Atención médica = evaluación (con su tratamiento) o vacuna
    private static final List<TipoEvento> TIPOS_ATENCION = List.of(TipoEvento.EVALUACION, TipoEvento.VACUNA);

    // Pendientes del Veterinario: SOLO las mascotas a las que todavía no se les ha hecho ninguna atención (ni evaluación ni vacuna)
    @Transactional(readOnly = true)
    public List<Mascota> pendientesDeValoracion() {
        return mascotaRepository.findSinEventos(ESTADOS_ABIERTOS, TIPOS_ATENCION);
    }

    // Ids de las mascotas sin atención médica (para la etiqueta en la lista)
    @Transactional(readOnly = true)
    public Set<Long> idsSinEvaluacion() {
        Set<Long> ids = new HashSet<>();
        for (Mascota m : mascotaRepository.findSinEventos(ESTADOS_ABIERTOS, TIPOS_ATENCION)) {
            ids.add(m.getId());
        }
        return ids;
    }

    // HU-11 / RF-14: busca una mascota por su id (null si no existe)
    @Transactional(readOnly = true)
    public Mascota buscarPorId(Long id) {
        return mascotaRepository.findById(id).orElse(null);
    }

    // HU-11 / RF-14: historial en orden cronológico (los eventos se guardan en el orden en que ocurren)
    @Transactional(readOnly = true)
    public List<EventoMascota> historial(Long idMascota) {
        return eventoRepository.findByMascotaIdOrderByIdAsc(idMascota);
    }

    // Registros que hizo un usuario (paneles y listas del Veterinario y del Voluntario)
    @Transactional(readOnly = true)
    public List<EventoMascota> registrosDe(Long idAutor, List<TipoEvento> tipos) {
        return eventoRepository.findByAutorIdAndTipoInOrderByIdDesc(idAutor, tipos);
    }

    // ================= Fotos =================

    // HU-05, HU-06 / RF-07, RF-08: devuelve la foto principal de una mascota (o null si no tiene)
    @Transactional(readOnly = true)
    public FotoMascota obtenerFoto(Long idMascota) {
        Mascota mascota = mascotaRepository.findById(idMascota).orElse(null);
        if (mascota == null || mascota.getFoto() == null) {
            return null;
        }
        FotoMascota foto = mascota.getFoto();
        foto.getDatos();   // carga los bytes mientras la transacción sigue abierta
        return foto;
    }

    // ids de las fotos extra de la galería
    @Transactional(readOnly = true)
    public List<Long> idsGaleria(Long idMascota) {
        return fotoRepository.idsDeGaleria(idMascota);
    }

    // una foto de la galería (solo si de verdad pertenece a esa mascota)
    @Transactional(readOnly = true)
    public FotoMascota obtenerFotoDeGaleria(Long idMascota, Long idFoto) {
        FotoMascota foto = fotoRepository.findById(idFoto).orElse(null);
        if (foto == null || foto.getMascota() == null || !foto.getMascota().getId().equals(idMascota)) {
            return null;
        }
        foto.getDatos();
        return foto;
    }

    // ¿Puede este usuario (o un visitante sin sesión) ver las fotos de esta mascota?
    // El personal ve todas; los demás solo las de mascotas ya publicadas (Apta o más adelante).
    public boolean puedeVerFotos(Mascota mascota, Usuario usuario) {
        if (mascota == null) {
            return false;
        }
        if (usuario != null && usuario.esPersonal()) {
            return true;
        }
        return mascota.getEstado() == EstadoMascota.APTA
                || mascota.getEstado() == EstadoMascota.EN_PROCESO_ADOPCION
                || mascota.getEstado() == EstadoMascota.ADOPTADA;
    }

    // ================= Registros del Veterinario =================

    // HU-07 / RF-10: evaluación médica (diagnóstico, tratamiento, observaciones y fecha de atención). Solo el Veterinario.
    @Transactional
    public void registrarEvaluacion(Long idMascota, String diagnostico, String tratamiento, String observaciones,
                                    LocalDate fechaAtencion, Usuario autor) {
        exigirVeterinario(autor);
        Mascota mascota = mascotaEditable(idMascota);
        if (diagnostico == null || diagnostico.isBlank() || tratamiento == null || tratamiento.isBlank()) {
            throw new IllegalArgumentException("El diagnóstico y el tratamiento son obligatorios");
        }
        if (diagnostico.trim().length() > 500 || tratamiento.trim().length() > 500) {
            throw new IllegalArgumentException("El diagnóstico y el tratamiento pueden tener hasta 500 caracteres");
        }
        if (observaciones != null && observaciones.trim().length() > 500) {
            throw new IllegalArgumentException("Las observaciones pueden tener hasta 500 caracteres");
        }
        LocalDate fecha = validarFechaDeAtencion(fechaAtencion, "de la atención");
        String detalle = "Diagnóstico: " + diagnostico.trim() + "\nTratamiento: " + tratamiento.trim();
        if (observaciones != null && !observaciones.isBlank()) {
            detalle = detalle + "\nObservaciones: " + observaciones.trim();
        }
        guardarEvento(mascota, TipoEvento.EVALUACION, detalle, autor, fecha);
    }

    // HU-08 / RF-11: vacuna aplicada con su fecha (no puede ser futura). Solo el Veterinario.
    @Transactional
    public void registrarVacuna(Long idMascota, String nombreVacuna, LocalDate fecha, Usuario autor) {
        exigirVeterinario(autor);
        Mascota mascota = mascotaEditable(idMascota);
        if (nombreVacuna == null || nombreVacuna.isBlank()) {
            throw new IllegalArgumentException("El nombre de la vacuna es obligatorio");
        }
        if (nombreVacuna.trim().length() > 100) {
            throw new IllegalArgumentException("El nombre de la vacuna puede tener hasta 100 caracteres");
        }
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha de la vacuna es obligatoria");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de la vacuna no puede ser futura");
        }
        guardarEvento(mascota, TipoEvento.VACUNA,
                nombreVacuna.trim() + " (aplicada el " + fecha.format(FORMATO_FECHA) + ")", autor, fecha);
    }

    // CR-001: revisión médica final antes de la entrega (solo el Veterinario)
    @Transactional
    public void registrarRevisionFinal(Long idMascota, String observaciones, LocalDate fechaAtencion, Usuario autor) {
        exigirVeterinario(autor);
        Mascota mascota = mascotaEditable(idMascota);
        if (mascota.getEstado() != EstadoMascota.APTA && mascota.getEstado() != EstadoMascota.EN_PROCESO_ADOPCION) {
            throw new IllegalArgumentException("La revisión final se registra cuando la mascota es Apta o está en proceso de adopción");
        }
        if (observaciones == null || observaciones.isBlank()) {
            throw new IllegalArgumentException("Escribe el resultado de la revisión médica final");
        }
        if (observaciones.trim().length() > 500) {
            throw new IllegalArgumentException("El resultado puede tener hasta 500 caracteres");
        }
        LocalDate fecha = validarFechaDeAtencion(fechaAtencion, "de la revisión");
        guardarEvento(mascota, TipoEvento.EVALUACION, REVISION_FINAL + ": " + observaciones.trim(), autor, fecha);
    }

    // el Veterinario actualiza el estado de salud (queda en el historial)
    @Transactional
    public void actualizarSalud(Long idMascota, EstadoSalud nuevo, String nota, Usuario autor) {
        exigirVeterinario(autor);
        Mascota mascota = mascotaEditable(idMascota);
        if (nuevo == null || nuevo == EstadoSalud.SIN_VALORAR) {
            throw new IllegalArgumentException("Elige un estado de salud");
        }
        if (nuevo == mascota.getEstadoSalud()) {
            throw new IllegalArgumentException("La mascota ya tiene ese estado de salud");
        }
        if (nota != null && nota.trim().length() > 300) {
            throw new IllegalArgumentException("La nota puede tener hasta 300 caracteres");
        }
        String detalle = "Estado de salud: " + mascota.getEstadoSalud().getEtiqueta() + " → " + nuevo.getEtiqueta();
        if (nota != null && !nota.isBlank()) {
            detalle = detalle + "\n" + nota.trim();
        }
        mascota.setEstadoSalud(nuevo);
        mascotaRepository.save(mascota);
        guardarEvento(mascota, TipoEvento.ESTADO, detalle, autor, LocalDate.now());
    }

    // ================= Registros del Voluntario =================

    // HU-10 / RF-13: cuidado (paseo, alimentación o actividad) con una nota opcional. Solo el Voluntario.
    @Transactional
    public void registrarCuidado(Long idMascota, String tipoCuidado, String nota, Usuario autor) {
        if (autor == null || !autor.esVoluntario()) {
            throw new AccesoDenegadoException("Solo el voluntario registra cuidados.");
        }
        Mascota mascota = mascotaEditable(idMascota);
        if (tipoCuidado == null || !CUIDADOS.contains(tipoCuidado)) {
            throw new IllegalArgumentException("Elige un cuidado: Paseo, Alimentación o Actividad de cuidado");
        }
        if (nota != null && nota.trim().length() > 300) {
            throw new IllegalArgumentException("La nota puede tener hasta 300 caracteres");
        }
        String detalle = tipoCuidado;
        if (nota != null && !nota.isBlank()) {
            detalle = detalle + ": " + nota.trim();
        }
        guardarEvento(mascota, TipoEvento.CUIDADO, detalle, autor, null);
    }

    // ================= Estados =================

    // HU-09 / RF-12: cambiar el estado solo al siguiente paso del flujo (RN-04). Veterinario o Coordinador.
    @Transactional
    public void cambiarEstado(Long idMascota, EstadoMascota nuevo, Usuario autor) {
        if (autor == null || !autor.puedeCambiarEstado()) {
            throw new AccesoDenegadoException("Tu rol no puede cambiar el estado de una mascota.");
        }
        Mascota mascota = mascotaEditable(idMascota);
        if (nuevo == null || nuevo != mascota.getEstado().siguiente()) {
            throw new IllegalArgumentException("Ese cambio de estado no está permitido");
        }
        String detalle = mascota.getEstado().getEtiqueta() + " → " + nuevo.getEtiqueta();
        mascota.setEstado(nuevo);
        mascotaRepository.save(mascota);
        guardarEvento(mascota, TipoEvento.ESTADO, detalle, autor, null);
    }

    // Lo usan la aprobación de una adopción (Apta → En proceso) y la entrega (En proceso → Adoptada)
    @Transactional
    public void cambiarEstadoPorAdopcion(Mascota mascota, EstadoMascota nuevo, Usuario autor, String nota) {
        boolean aprobacion = mascota.getEstado() == EstadoMascota.APTA && nuevo == EstadoMascota.EN_PROCESO_ADOPCION;
        boolean entrega = mascota.getEstado() == EstadoMascota.EN_PROCESO_ADOPCION && nuevo == EstadoMascota.ADOPTADA;
        if (!aprobacion && !entrega) {
            throw new IllegalArgumentException("Ese cambio de estado no está permitido");
        }
        String detalle = mascota.getEstado().getEtiqueta() + " → " + nuevo.getEtiqueta();
        if (nota != null && !nota.isBlank()) {
            detalle = detalle + "\n" + nota;
        }
        mascota.setEstado(nuevo);
        mascotaRepository.save(mascota);
        guardarEvento(mascota, TipoEvento.ESTADO, detalle, autor, null);
    }

    // ----------------- ayudas privadas -----------------

    private void exigirVeterinario(Usuario usuario) {
        if (usuario == null || !usuario.esVeterinario()) {
            throw new AccesoDenegadoException("Solo el veterinario registra información médica.");
        }
    }

    private void exigirPermisoDeFicha(Mascota mascota, Usuario actor) {
        if (!Permisos.puedeEditarFicha(actor, mascota)) {
            throw new AccesoDenegadoException("Solo puedes editar las fichas que tú registraste.");
        }
    }

    // HU-09 / RF-12: la ficha de una mascota adoptada no se puede modificar
    private Mascota mascotaEditable(Long idMascota) {
        Mascota mascota = mascotaRepository.findById(idMascota)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la mascota"));
        if (mascota.estaBloqueada()) {
            throw new IllegalArgumentException("La ficha de una mascota adoptada no se puede modificar");
        }
        return mascota;
    }

    private LocalDate validarFechaDeAtencion(LocalDate fecha, String texto) {
        if (fecha == null) {
            return LocalDate.now();
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha " + texto + " no puede ser futura");
        }
        return fecha;
    }

    private void guardarEvento(Mascota mascota, TipoEvento tipo, String detalle, Usuario autor, LocalDate fechaAtencion) {
        EventoMascota evento = new EventoMascota();
        evento.setMascota(mascota);
        evento.setTipo(tipo);
        evento.setDetalle(detalle);
        evento.setFecha(LocalDateTime.now());
        evento.setFechaAtencion(fechaAtencion);
        evento.setAutor(usuarioRepository.findById(autor.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario")));
        eventoRepository.save(evento);
    }

    private void validarFicha(DatosFicha d) {
        if (d.getNombre() == null || d.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre de la mascota es obligatorio");
        }
        if (d.getEspecie() == null || !ESPECIES.contains(d.getEspecie())) {
            throw new IllegalArgumentException("Elige una especie: Perro, Gato u Otro");
        }
        if (d.getLugarRescate() == null || d.getLugarRescate().isBlank()) {
            throw new IllegalArgumentException("El lugar de rescate es obligatorio");
        }
        if (d.getNombre().trim().length() > 100 || d.getLugarRescate().trim().length() > 200) {
            throw new IllegalArgumentException("El nombre o el lugar de rescate es demasiado largo");
        }
        if (d.getFechaIngreso() != null && d.getFechaIngreso().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de ingreso no puede ser futura");
        }
        if (!vacio(d.getSexo()) && !SEXOS.contains(d.getSexo())) {
            throw new IllegalArgumentException("Elige un sexo válido: Macho o Hembra");
        }
        if (!vacio(d.getTamano()) && !TAMANOS.contains(d.getTamano())) {
            throw new IllegalArgumentException("Elige un tamaño válido: Pequeño, Mediano o Grande");
        }
        calcularEdadMeses(d.getEdadAnios(), d.getEdadMeses());
        limitar(d.getCondicionInicial(), 300, "La condición inicial");
        limitar(d.getObservacionesRescate(), 1000, "Las observaciones del rescate");
        limitar(d.getDescripcion(), 1000, "La descripción");
    }

    private void aplicarFicha(Mascota mascota, DatosFicha d) {
        mascota.setNombre(d.getNombre().trim());
        mascota.setEspecie(d.getEspecie());
        mascota.setLugarRescate(d.getLugarRescate().trim());
        if (d.getFechaIngreso() != null) {
            mascota.setFechaIngreso(d.getFechaIngreso());
        }
        mascota.setEdadMeses(calcularEdadMeses(d.getEdadAnios(), d.getEdadMeses()));
        mascota.setSexo(vacio(d.getSexo()) ? null : d.getSexo());
        mascota.setTamano(vacio(d.getTamano()) ? null : d.getTamano());
        mascota.setCondicionInicial(textoOpcional(d.getCondicionInicial()));
        mascota.setObservacionesRescate(textoOpcional(d.getObservacionesRescate()));
        mascota.setDescripcion(textoOpcional(d.getDescripcion()));
    }

    private Integer calcularEdadMeses(Integer anios, Integer meses) {
        if (anios == null && meses == null) {
            return null;
        }
        int a = anios == null ? 0 : anios;
        int m = meses == null ? 0 : meses;
        if (a < 0 || a > 40 || m < 0 || m > 11) {
            throw new IllegalArgumentException("La edad no es válida: años de 0 a 40 y meses de 0 a 11");
        }
        return a * 12 + m;
    }

    private void limitar(String texto, int maximo, String campo) {
        if (texto != null && texto.trim().length() > maximo) {
            throw new IllegalArgumentException(campo + " puede tener hasta " + maximo + " caracteres");
        }
    }

    private String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    // Valida y convierte una foto subida (null si no se eligió ninguna)
    private FotoMascota crearFoto(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            return null;
        }
        if (!TIPOS_FOTO.contains(foto.getContentType())) {
            throw new IllegalArgumentException("La foto debe ser JPG, PNG o WebP");
        }
        if (foto.getSize() > MAXIMO_FOTO) {
            throw new IllegalArgumentException("La foto no puede pesar más de 2 MB");
        }
        FotoMascota fotoMascota = new FotoMascota();
        try {
            fotoMascota.setDatos(foto.getBytes());
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer la foto, intenta de nuevo");
        }
        fotoMascota.setTipo(foto.getContentType());
        return fotoMascota;
    }
}
