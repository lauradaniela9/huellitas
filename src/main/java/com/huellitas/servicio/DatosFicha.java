package com.huellitas.servicio;

import com.huellitas.modelo.Mascota;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

// Datos del formulario de la ficha de ingreso (registrar y editar mascota)
public class DatosFicha {

    private String nombre;
    private String especie;
    private String lugarRescate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaIngreso;
    private Integer edadAnios;
    private Integer edadMeses;
    private String sexo;
    private String tamano;
    private String condicionInicial;
    private String observacionesRescate;
    private String descripcion;

    // Rellena el formulario de edición con los datos actuales de la mascota
    public static DatosFicha desde(Mascota m) {
        DatosFicha d = new DatosFicha();
        d.nombre = m.getNombre();
        d.especie = m.getEspecie();
        d.lugarRescate = m.getLugarRescate();
        d.fechaIngreso = m.getFechaIngreso();
        if (m.getEdadMeses() != null) {
            d.edadAnios = m.getEdadMeses() / 12;
            d.edadMeses = m.getEdadMeses() % 12;
        }
        d.sexo = m.getSexo();
        d.tamano = m.getTamano();
        d.condicionInicial = m.getCondicionInicial();
        d.observacionesRescate = m.getObservacionesRescate();
        d.descripcion = m.getDescripcion();
        return d;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEspecie() { return especie; }
    public void setEspecie(String especie) { this.especie = especie; }
    public String getLugarRescate() { return lugarRescate; }
    public void setLugarRescate(String lugarRescate) { this.lugarRescate = lugarRescate; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(LocalDate fechaIngreso) { this.fechaIngreso = fechaIngreso; }
    public Integer getEdadAnios() { return edadAnios; }
    public void setEdadAnios(Integer edadAnios) { this.edadAnios = edadAnios; }
    public Integer getEdadMeses() { return edadMeses; }
    public void setEdadMeses(Integer edadMeses) { this.edadMeses = edadMeses; }
    public String getSexo() { return sexo; }
    public void setSexo(String sexo) { this.sexo = sexo; }
    public String getTamano() { return tamano; }
    public void setTamano(String tamano) { this.tamano = tamano; }
    public String getCondicionInicial() { return condicionInicial; }
    public void setCondicionInicial(String condicionInicial) { this.condicionInicial = condicionInicial; }
    public String getObservacionesRescate() { return observacionesRescate; }
    public void setObservacionesRescate(String observacionesRescate) { this.observacionesRescate = observacionesRescate; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
