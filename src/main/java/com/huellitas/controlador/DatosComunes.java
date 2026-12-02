package com.huellitas.controlador;

import com.huellitas.modelo.Usuario;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// Pone el usuario de la sesión en todas las plantillas (para el saludo y el menú lateral)
// y los datos de contacto del refugio (se configuran en application.properties)
@ControllerAdvice
public class DatosComunes {

    private final String correo;
    private final String telefono;
    private final String direccion;
    private final String horario;

    public DatosComunes(@Value("${huellitas.contacto.correo:}") String correo,
                        @Value("${huellitas.contacto.telefono:}") String telefono,
                        @Value("${huellitas.contacto.direccion:}") String direccion,
                        @Value("${huellitas.contacto.horario:}") String horario) {
        this.correo = correo;
        this.telefono = telefono;
        this.direccion = direccion;
        this.horario = horario;
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(HttpSession session) {
        return Sesion.actual(session);
    }

    @ModelAttribute("contacto")
    public Map<String, String> contacto() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("correo", correo);
        datos.put("telefono", telefono);
        datos.put("direccion", direccion);
        datos.put("horario", horario);
        return datos;
    }
}
