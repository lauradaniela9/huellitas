package com.huellitas.modelo;

// estados de una tarea asignada a un voluntario
public enum EstadoTarea {
    PENDIENTE("Pendiente"),
    EN_CURSO("En curso"),
    COMPLETADA("Completada");

    private final String etiqueta;

    EstadoTarea(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
