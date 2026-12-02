package com.huellitas.servicio;

import com.huellitas.modelo.Rol;
import com.huellitas.modelo.Usuario;
import com.huellitas.repositorio.EventoMascotaRepository;
import com.huellitas.repositorio.MascotaRepository;
import com.huellitas.repositorio.SolicitudAdopcionRepository;
import com.huellitas.repositorio.TareaRepository;
import com.huellitas.repositorio.UsuarioRepository;
import java.util.List;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

// Lógica de usuarios. Cuando algo está mal lanza IllegalArgumentException
// con un mensaje que el controlador muestra en pantalla.
@Service
public class UsuarioService {

    // RN-02: el Coordinador solo crea y asigna estos tres roles
    public static final List<Rol> ROLES_ASIGNABLES = List.of(Rol.RESCATISTA, Rol.VETERINARIO, Rol.VOLUNTARIO);

    private static final String PATRON_CORREO = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final UsuarioRepository usuarioRepository;
    private final MascotaRepository mascotaRepository;
    private final EventoMascotaRepository eventoRepository;
    private final SolicitudAdopcionRepository solicitudRepository;
    private final TareaRepository tareaRepository;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();   // D-02

    public UsuarioService(UsuarioRepository usuarioRepository, MascotaRepository mascotaRepository,
                          EventoMascotaRepository eventoRepository, SolicitudAdopcionRepository solicitudRepository,
                          TareaRepository tareaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.mascotaRepository = mascotaRepository;
        this.eventoRepository = eventoRepository;
        this.solicitudRepository = solicitudRepository;
        this.tareaRepository = tareaRepository;
    }

    // HU-01 / RF-01: iniciar sesión (RN-03: cuenta desactivada no entra)
    public Usuario iniciarSesion(String correo, String contrasena) {
        Usuario usuario = usuarioRepository.findByCorreo(limpiarCorreo(correo)).orElse(null);
        if (usuario == null || contrasena == null || !encoder.matches(contrasena, usuario.getContrasena())) {
            throw new IllegalArgumentException("Correo o contraseña incorrectos");
        }
        if (!usuario.isActivo()) {
            throw new IllegalArgumentException("Tu cuenta está desactivada. Habla con el coordinador del refugio.");
        }
        return usuario;
    }

    // HU-02 / RF-03: el Adoptante se registra solo
    public Usuario registrarAdoptante(String nombre, String correo, String telefono,
                                      String contrasena, String confirmar) {
        validarNombreYCorreo(nombre, correo, null);
        if (telefono == null || telefono.isBlank()) {
            throw new IllegalArgumentException("El teléfono es obligatorio");
        }
        validarTelefono(telefono);
        validarContrasena(contrasena);
        if (!contrasena.equals(confirmar)) {
            throw new IllegalArgumentException("Las contraseñas no coinciden");
        }
        return guardar(nombre, correo, telefono.trim(), contrasena, Rol.ADOPTANTE);
    }

    // HU-03 / RF-04 : el Coordinador crea usuarios y les asigna cualquiera de los 5 roles
    public Usuario crearUsuarioDelRefugio(String nombre, String correo, String telefono, String contrasena, Rol rol) {
        validarNombreYCorreo(nombre, correo, null);
        validarContrasena(contrasena);
        if (rol == null || !ROLES_ASIGNABLES.contains(rol)) {
            throw new IllegalArgumentException("Elige un rol: Rescatista, Veterinario o Voluntario");
        }
        String tel = telefono == null || telefono.isBlank() ? null : telefono.trim();
        if (tel != null) {
            validarTelefono(tel);
        }
        return guardar(nombre, correo, tel, contrasena, rol);
    }

    // HU-03 / RF-04: lista de usuarios con rol y estado
    public List<Usuario> listar() {
        return usuarioRepository.findAllByOrderByIdAsc();
    }

    // lista filtrada por rol (si rol es null, trae todos) y por texto en nombre o correo
    public List<Usuario> buscar(Rol rol, String texto) {
        String t = texto == null ? "" : texto.trim().toLowerCase();
        return usuarioRepository.findAllByOrderByIdAsc().stream()
                .filter(u -> rol == null || u.getRol() == rol)
                .filter(u -> t.isEmpty() || u.getNombre().toLowerCase().contains(t) || u.getCorreo().toLowerCase().contains(t))
                .toList();
    }

    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    // Voluntarios activos (para asignarles tareas)
    public List<Usuario> voluntariosActivos() {
        return usuarioRepository.findByRolAndActivoTrueOrderByNombreAsc(Rol.VOLUNTARIO);
    }

    // el Coordinador edita los datos de un usuario y le asigna su rol
    public Usuario editar(Long id, String nombre, String correo, String telefono, Rol rol,
                          String nuevaContrasena, Usuario quienLoPide) {
        exigirCoordinador(quienLoPide);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario"));
        validarNombreYCorreo(nombre, correo, id);
        if (rol == null) {
            throw new IllegalArgumentException("Elige un rol para el usuario");
        }
        String tel = telefono == null || telefono.isBlank() ? null : telefono.trim();
        if (tel != null) {
            validarTelefono(tel);
        }
        if (rol != usuario.getRol()) {
            // Solo se puede cambiar entre Rescatista, Veterinario y Voluntario (RN-02)
            if (!ROLES_ASIGNABLES.contains(rol) || !ROLES_ASIGNABLES.contains(usuario.getRol())) {
                throw new IllegalArgumentException("Solo se puede asignar Rescatista, Veterinario o Voluntario a personal del refugio");
            }
        }
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) {
            validarContrasena(nuevaContrasena);
            usuario.setContrasena(encoder.encode(nuevaContrasena));
        }
        usuario.setNombre(nombre.trim());
        usuario.setCorreo(limpiarCorreo(correo));
        usuario.setTelefono(tel);
        usuario.setRol(rol);
        return usuarioRepository.save(usuario);
    }

    // HU-03 / RF-04: desactivar cuentas
    public void desactivar(Long id, Usuario quienLoPide) {
        exigirCoordinador(quienLoPide);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario"));
        if (usuario.getId().equals(quienLoPide.getId())) {
            throw new IllegalArgumentException("No puedes desactivar tu propia cuenta");
        }
        if (usuario.getRol() == Rol.COORDINADOR && usuario.isActivo()) {
            exigirOtroCoordinadorActivo();
        }
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    // volver a activar una cuenta desactivada
    public void activar(Long id, Usuario quienLoPide) {
        exigirCoordinador(quienLoPide);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario"));
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
    }

    // eliminar solo si la cuenta no tiene nada registrado (si lo tiene, se desactiva)
    public void eliminar(Long id, Usuario quienLoPide) {
        exigirCoordinador(quienLoPide);
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el usuario"));
        if (usuario.getId().equals(quienLoPide.getId())) {
            throw new IllegalArgumentException("No puedes eliminar tu propia cuenta");
        }
        if (usuario.getRol() == Rol.COORDINADOR && usuario.isActivo()) {
            exigirOtroCoordinadorActivo();
        }
        boolean tieneRegistros = mascotaRepository.existsByRegistradaPorId(id)
                || eventoRepository.existsByAutorId(id)
                || solicitudRepository.existsByAdoptanteId(id)
                || solicitudRepository.existsByResueltaPorId(id)
                || tareaRepository.existsByVoluntarioId(id)
                || tareaRepository.existsByCreadaPorId(id);
        if (tieneRegistros) {
            throw new IllegalArgumentException("Esta cuenta tiene registros en el refugio y no se puede eliminar. Desactívala en su lugar.");
        }
        usuarioRepository.delete(usuario);
    }

    // cada usuario actualiza sus propios datos (y, si quiere, su contraseña)
    public Usuario actualizarPerfil(Long id, String nombre, String correo, String telefono,
                                    String contrasenaActual, String nuevaContrasena, String confirmar) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró tu usuario"));
        validarNombreYCorreo(nombre, correo, id);
        if (usuario.esAdoptante() && (telefono == null || telefono.isBlank())) {
            throw new IllegalArgumentException("El teléfono es obligatorio");
        }
        String tel = telefono == null || telefono.isBlank() ? null : telefono.trim();
        if (tel != null) {
            validarTelefono(tel);
        }
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) {
            if (contrasenaActual == null || !encoder.matches(contrasenaActual, usuario.getContrasena())) {
                throw new IllegalArgumentException("Para cambiar la contraseña escribe bien tu contraseña actual");
            }
            validarContrasena(nuevaContrasena);
            if (!nuevaContrasena.equals(confirmar)) {
                throw new IllegalArgumentException("Las contraseñas nuevas no coinciden");
            }
            usuario.setContrasena(encoder.encode(nuevaContrasena));
        }
        usuario.setNombre(nombre.trim());
        usuario.setCorreo(limpiarCorreo(correo));
        usuario.setTelefono(tel);
        return usuarioRepository.save(usuario);
    }

    // D-05: Coordinador de prueba (datos ficticios) si la tabla está vacía
    public void crearCoordinadorDePruebaSiNoHayUsuarios() {
        if (usuarioRepository.count() == 0) {
            Usuario coordinador = new Usuario();
            coordinador.setNombre("Coordinador de prueba");
            coordinador.setCorreo("coordinador@huellitas.com");
            coordinador.setTelefono("3000000000");
            coordinador.setContrasena(encoder.encode("huellitas123"));
            coordinador.setRol(Rol.COORDINADOR);
            coordinador.setActivo(true);
            usuarioRepository.save(coordinador);
        }
    }

    // ----------------- ayudas privadas -----------------
    private void exigirCoordinador(Usuario usuario) {
        if (usuario == null || !usuario.esCoordinador()) {
            throw new AccesoDenegadoException("Solo el coordinador gestiona usuarios.");
        }
    }

    // El refugio siempre debe conservar al menos un coordinador activo
    private void exigirOtroCoordinadorActivo() {
        if (usuarioRepository.countByRolAndActivoTrue(Rol.COORDINADOR) <= 1) {
            throw new IllegalArgumentException("El refugio debe tener al menos un coordinador activo");
        }
    }

    private Usuario guardar(String nombre, String correo, String telefono, String contrasena, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre.trim());
        usuario.setCorreo(limpiarCorreo(correo));
        usuario.setTelefono(telefono);
        usuario.setContrasena(encoder.encode(contrasena));
        usuario.setRol(rol);
        usuario.setActivo(true);
        return usuarioRepository.save(usuario);
    }

    // idExcluido: al editar, el correo del propio usuario no cuenta como repetido
    private void validarNombreYCorreo(String nombre, String correo, Long idExcluido) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (nombre.trim().length() > 100) {
            throw new IllegalArgumentException("El nombre es demasiado largo");
        }
        String correoLimpio = limpiarCorreo(correo);
        if (!correoLimpio.matches(PATRON_CORREO)) {
            throw new IllegalArgumentException("Escribe un correo válido");
        }
        boolean repetido = idExcluido == null
                ? usuarioRepository.existsByCorreo(correoLimpio)                       // RN-01
                : usuarioRepository.existsByCorreoAndIdNot(correoLimpio, idExcluido);
        if (repetido) {
            throw new IllegalArgumentException("Ese correo ya está registrado");
        }
    }

    private void validarTelefono(String telefono) {
        if (telefono.trim().length() > 20) {
            throw new IllegalArgumentException("El teléfono puede tener hasta 20 caracteres");
        }
    }

    private void validarContrasena(String contrasena) {          // RN-01: mínimo 8 caracteres
        if (contrasena == null || contrasena.length() < 8) {
            throw new IllegalArgumentException("La contraseña debe tener mínimo 8 caracteres");
        }
    }

    private String limpiarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }
}
