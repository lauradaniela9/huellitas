package com.huellitas.modelo;

// RN-04: estados de una mascota (toda mascota nace en RESCATADA)
public enum EstadoMascota {
    RESCATADA("Rescatada"),
    EN_TRATAMIENTO("En tratamiento"),
    APTA("Apta"),
    EN_PROCESO_ADOPCION("En proceso de adopción"),
    ADOPTADA("Adoptada");

    private final String etiqueta;

    EstadoMascota(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    // HU-09 / RF-12: el único cambio de estado que se hace a mano desde la ficha.
    // En proceso de adopción y Adoptada llegan con las solicitudes de adopción (Sprint 3).
    public EstadoMascota siguiente() {
        if (this == RESCATADA) {
            return EN_TRATAMIENTO;
        }
        if (this == EN_TRATAMIENTO) {
            return APTA;
        }
        return null;
    }
}
