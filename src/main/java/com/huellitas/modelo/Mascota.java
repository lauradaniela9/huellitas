package com.huellitas.modelo;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

// HU-05, HU-06 / RF-07, RF-08: tabla "mascotas"
@Entity
@Table(name = "mascotas")
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String especie;                 // Perro, Gato u Otro (D-01)

    @Column(name = "lugar_rescate", nullable = false)
    private String lugarRescate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoMascota estado = EstadoMascota.RESCATADA;

    @Column(name = "fecha_ingreso", nullable = false)
    private LocalDate fechaIngreso;

    // Muchas mascotas, un usuario que las registró
    @ManyToOne
    @JoinColumn(name = "registrada_por", nullable = false)
    private Usuario registradaPor;

    // Foto opcional, relación OneToOne perezosa (no se carga en las búsquedas)
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "foto_id")
    private FotoMascota foto;

    // ----- datos de la ficha de ingreso. Todos son opcionales para no romper las mascotas ya registradas -----
    @Column(name = "edad_meses")
    private Integer edadMeses;

    @Column(length = 20)
    private String sexo;                    // Macho o Hembra

    @Column(length = 20)
    private String tamano;                  // Pequeño, Mediano o Grande

    @Column(length = 1000)
    private String descripcion;             // texto que ve el adoptante

    @Column(name = "condicion_inicial", length = 300)
    private String condicionInicial;        // cómo llegó (estado inicial del rescate)

    @Column(name = "observaciones_rescate", length = 1000)
    private String observacionesRescate;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_salud", length = 30)
    private EstadoSalud estadoSalud;        // lo actualiza el Veterinario

    // Pregunta si tiene foto sin cargar los bytes de la imagen
    public boolean tieneFoto() {
        return foto != null;
    }

    // HU-09 / RF-12: la ficha de una mascota adoptada no se puede modificar
    public boolean estaBloqueada() {
        return estado == EstadoMascota.ADOPTADA;
    }

    // Una mascota está disponible para adopción solo cuando el Veterinario la declaró Apta
    public boolean estaDisponible() {
        return estado == EstadoMascota.APTA;
    }

    // la ficha pertenece a quien la registró (la usa la regla del Rescatista)
    public boolean esDe(Usuario usuario) {
        return usuario != null && registradaPor != null && registradaPor.getId().equals(usuario.getId());
    }

    // Categoría de edad para filtrar: Cachorro, Joven, Adulto o Senior (null si no se registró la edad)
    public String getEdadCategoria() {
        if (edadMeses == null) {
            return null;
        }
        if (edadMeses < 12) {
            return "Cachorro";
        }
        if (edadMeses < 36) {
            return "Joven";
        }
        if (edadMeses < 96) {
            return "Adulto";
        }
        return "Senior";
    }

    public String getEdadTexto() {
        if (edadMeses == null) {
            return "Edad no registrada";
        }
        int anios = edadMeses / 12;
        int meses = edadMeses % 12;
        StringBuilder texto = new StringBuilder();
        if (anios > 0) {
            texto.append(anios).append(anios == 1 ? " año" : " años");
        }
        if (meses > 0) {
            if (texto.length() > 0) {
                texto.append(" y ");
            }
            texto.append(meses).append(meses == 1 ? " mes" : " meses");
        }
        return texto.length() == 0 ? "Recién nacida" : texto.toString();
    }

    public String getFechaIngresoTexto() {
        return fechaIngreso == null ? "" : fechaIngreso.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEspecie() { return especie; }
    public void setEspecie(String especie) { this.especie = especie; }
    public String getLugarRescate() { return lugarRescate; }
    public void setLugarRescate(String lugarRescate) { this.lugarRescate = lugarRescate; }
    public EstadoMascota getEstado() { return estado; }
    public void setEstado(EstadoMascota estado) { this.estado = estado; }
    public LocalDate getFechaIngreso() { return fechaIngreso; }
    public void setFechaIngreso(LocalDate fechaIngreso) { this.fechaIngreso = fechaIngreso; }
    public Usuario getRegistradaPor() { return registradaPor; }
    public void setRegistradaPor(Usuario registradaPor) { this.registradaPor = registradaPor; }
    public FotoMascota getFoto() { return foto; }
    public void setFoto(FotoMascota foto) { this.foto = foto; }
    public Integer getEdadMeses() { return edadMeses; }
    public void setEdadMeses(Integer edadMeses) { this.edadMeses = edadMeses; }
    public String getSexo() { return sexo; }
    public void setSexo(String sexo) { this.sexo = sexo; }
    public String getTamano() { return tamano; }
    public void setTamano(String tamano) { this.tamano = tamano; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getCondicionInicial() { return condicionInicial; }
    public void setCondicionInicial(String condicionInicial) { this.condicionInicial = condicionInicial; }
    public String getObservacionesRescate() { return observacionesRescate; }
    public void setObservacionesRescate(String observacionesRescate) { this.observacionesRescate = observacionesRescate; }
    // Las mascotas anteriores al Sprint 2 no tienen valor guardado: se muestran como "Sin valorar"
    public EstadoSalud getEstadoSalud() { return estadoSalud == null ? EstadoSalud.SIN_VALORAR : estadoSalud; }
    public void setEstadoSalud(EstadoSalud estadoSalud) { this.estadoSalud = estadoSalud; }
}
