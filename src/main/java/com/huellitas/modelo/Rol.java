package com.huellitas.modelo;

// RN-01: todo usuario tiene un solo rol (los 5 roles del sistema)
public enum Rol {
    COORDINADOR("Coordinador"),
    RESCATISTA("Rescatista"),
    VETERINARIO("Veterinario"),
    VOLUNTARIO("Voluntario"),
    ADOPTANTE("Adoptante");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
