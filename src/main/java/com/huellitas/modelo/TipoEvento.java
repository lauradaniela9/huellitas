package com.huellitas.modelo;

// HU-07 a HU-11: clases de registros que forman el historial de una mascota
public enum TipoEvento {
    EVALUACION("Evaluación médica", "fa-solid fa-stethoscope"),
    VACUNA("Vacuna", "fa-solid fa-syringe"),
    CUIDADO("Cuidado", "fa-solid fa-bowl-food"),
    ESTADO("Cambio de estado", "fa-solid fa-arrows-rotate");

    private final String etiqueta;
    private final String icono;

    TipoEvento(String etiqueta, String icono) {
        this.etiqueta = etiqueta;
        this.icono = icono;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getIcono() {
        return icono;
    }
}
