package com.huellitas.config;

import com.huellitas.modelo.Rol;
import com.huellitas.modelo.Usuario;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.util.AntPathMatcher;

// RF-06 : tabla ÚNICA de permisos por ruta. Cada ruta dice qué roles pueden entrar.
// Si una ruta no aparece aquí, nadie con sesión puede entrar (se niega por defecto).
// El AccesoInterceptor la consulta en CADA petición, así que cambiar la URL a mano no sirve de nada.
public final class Permisos {

    // Resultado de buscar una ruta en la tabla
    public enum Tipo { PUBLICA, CON_SESION, POR_ROL, SIN_REGLA }

    public static final class Resultado {
        private final Tipo tipo;
        private final Set<Rol> roles;

        private Resultado(Tipo tipo, Set<Rol> roles) {
            this.tipo = tipo;
            this.roles = roles;
        }

        public Tipo getTipo() { return tipo; }

        public boolean permite(Rol rol) {
            return tipo == Tipo.CON_SESION || (tipo == Tipo.POR_ROL && roles.contains(rol));
        }
    }

    private static final class Regla {
        final Set<String> metodos;     // vacío = cualquier método
        final String patron;
        final Resultado resultado;

        Regla(Set<String> metodos, String patron, Resultado resultado) {
            this.metodos = metodos;
            this.patron = patron;
            this.resultado = resultado;
        }
    }

    private static final AntPathMatcher COMPARADOR = new AntPathMatcher();
    private static final List<Regla> REGLAS = new ArrayList<>();

    private static final Set<Rol> COORDINADOR = EnumSet.of(Rol.COORDINADOR);
    private static final Set<Rol> RESCATISTA = EnumSet.of(Rol.RESCATISTA);
    private static final Set<Rol> ADOPTANTE = EnumSet.of(Rol.ADOPTANTE);
    private static final Set<Rol> VETERINARIO = EnumSet.of(Rol.VETERINARIO);
    private static final Set<Rol> VOLUNTARIO = EnumSet.of(Rol.VOLUNTARIO);
    private static final Set<Rol> COORDINADOR_Y_RESCATISTA = EnumSet.of(Rol.COORDINADOR, Rol.RESCATISTA);
    private static final Set<Rol> COORDINADOR_Y_VETERINARIO = EnumSet.of(Rol.COORDINADOR, Rol.VETERINARIO);
    private static final Set<Rol> PERSONAL = EnumSet.of(Rol.COORDINADOR, Rol.RESCATISTA, Rol.VETERINARIO, Rol.VOLUNTARIO);

    private Permisos() {
    }

    private static Set<String> metodos(String... lista) {
        return new java.util.HashSet<>(Arrays.asList(lista));
    }

    private static void publica(String patron, String... metodos) {
        REGLAS.add(new Regla(metodos(metodos), patron, new Resultado(Tipo.PUBLICA, Set.of())));
    }

    private static void conSesion(String patron, String... metodos) {
        REGLAS.add(new Regla(metodos(metodos), patron, new Resultado(Tipo.CON_SESION, Set.of())));
    }

    private static void roles(Set<Rol> roles, String patron, String... metodos) {
        REGLAS.add(new Regla(metodos(metodos), patron, new Resultado(Tipo.POR_ROL, roles)));
    }

    static {
        // ---------- Públicas (sin sesión) ----------
        publica("/", "GET");
        publica("/login", "GET", "POST");
        publica("/logout", "GET");
        publica("/registro", "GET", "POST");
        publica("/adoptar", "GET");                          // catálogo: solo muestra mascotas Aptas
        publica("/adoptar/{id}", "GET");
        publica("/mascotas/{id}/foto", "GET");               // el controlador solo la entrega si la mascota ya está publicada o si es personal
        publica("/mascotas/{id}/fotos/{fotoId}", "GET");
        publica("/error");

        // ---------- Cualquier usuario con sesión ----------
        conSesion("/menu", "GET");
        conSesion("/perfil", "GET", "POST");
        conSesion("/historial", "GET");

        // ---------- Adoptante ----------
        roles(ADOPTANTE, "/adoptar/{id}/solicitar", "POST");
        roles(ADOPTANTE, "/mis-solicitudes", "GET");
        roles(ADOPTANTE, "/mis-solicitudes/{id}/cancelar", "POST");

        // ---------- Coordinador ----------
        roles(COORDINADOR, "/solicitudes");
        roles(COORDINADOR, "/solicitudes/**");
        roles(COORDINADOR, "/reportes", "GET");
        roles(COORDINADOR, "/usuarios");
        roles(COORDINADOR, "/usuarios/**");
        roles(COORDINADOR, "/tareas");
        roles(COORDINADOR, "/tareas/**");

        // ---------- Fichas de mascotas ----------
        // (la regla "es el dueño de la ficha" del Rescatista la revisa el servicio)
        roles(COORDINADOR_Y_RESCATISTA, "/mascotas/nueva", "GET", "POST");
        roles(COORDINADOR_Y_RESCATISTA, "/mascotas/{id}/editar", "GET", "POST");
        roles(COORDINADOR_Y_RESCATISTA, "/mascotas/{id}/fotos", "POST");
        roles(COORDINADOR, "/mascotas/{id}/foto/eliminar", "POST");
        roles(COORDINADOR, "/mascotas/{id}/fotos/{fotoId}/eliminar", "POST");
        roles(PERSONAL, "/mascotas", "GET");
        roles(PERSONAL, "/mascotas/{id}", "GET");
        roles(COORDINADOR_Y_VETERINARIO, "/mascotas/{id}/estado", "POST");

        // ---------- Rescatista ----------
        roles(RESCATISTA, "/mis-rescates", "GET");

        // ---------- Veterinario ----------
        roles(VETERINARIO, "/mascotas/{id}/evaluaciones", "POST");
        roles(VETERINARIO, "/mascotas/{id}/vacunas", "POST");
        roles(VETERINARIO, "/mascotas/{id}/salud", "POST");
        roles(VETERINARIO, "/mascotas/{id}/revision-final", "POST");
        roles(VETERINARIO, "/pendientes", "GET");
        roles(VETERINARIO, "/atenciones", "GET");

        // ---------- Voluntario ----------
        roles(VOLUNTARIO, "/mascotas/{id}/cuidados", "POST");
        roles(VOLUNTARIO, "/mis-tareas", "GET");
        roles(VOLUNTARIO, "/mis-tareas/{id}/estado", "POST");
        roles(VOLUNTARIO, "/cuidados", "GET", "POST");
    }

    // Busca la primera regla que coincida con el método y la ruta
    public static Resultado buscar(String metodo, String ruta) {
        for (Regla regla : REGLAS) {
            boolean metodoValido = regla.metodos.isEmpty() || regla.metodos.contains(metodo);
            if (metodoValido && COMPARADOR.match(regla.patron, ruta)) {
                return regla.resultado;
            }
        }
        return new Resultado(Tipo.SIN_REGLA, Set.of());
    }

    // Regla de negocio del Rescatista: solo edita las fichas que él creó. El Coordinador edita todas.
    public static boolean puedeEditarFicha(Usuario usuario, com.huellitas.modelo.Mascota mascota) {
        return usuario != null && usuario.puedeEditarFicha(mascota);
    }
}
