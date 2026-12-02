package com.huellitas.servicio;

// Se lanza cuando alguien intenta hacer algo que su rol no permite
// (por ejemplo, un Rescatista editando la ficha de otro rescatista). Muestra la pantalla "Acceso no permitido".
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
