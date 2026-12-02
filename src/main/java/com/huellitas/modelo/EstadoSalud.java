package com.huellitas.modelo;

// estado de salud que actualiza el Veterinario (no cambia el flujo de EstadoMascota)
public enum EstadoSalud {
    SIN_VALORAR("Sin valorar"),
    SALUDABLE("Saludable"),
    EN_RECUPERACION("En recuperación"),
    CON_ENFERMEDAD("Con enfermedad"),
    CRITICO("Crítico");

    private final String etiqueta;

    EstadoSalud(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
