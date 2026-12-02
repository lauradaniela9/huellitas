package com.huellitas.modelo;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// HU-07 a HU-11 / RF-10 a RF-14: tabla "eventos_mascota" (historial de cada mascota).
// Solo se agregan registros: no hay forma de editarlos ni de borrarlos (RN-07).
@Entity
@Table(name = "eventos_mascota")
public class EventoMascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Muchos eventos, una mascota
    @ManyToOne
    @JoinColumn(name = "mascota_id", nullable = false)
    private Mascota mascota;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEvento tipo;

    @Column(nullable = false, length = 1200)
    private String detalle;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // Muchos eventos, un usuario que los registró
    @ManyToOne
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    // fecha en que el Veterinario atendió a la mascota (opcional, solo en evaluaciones y vacunas)
    @Column(name = "fecha_atencion")
    private LocalDate fechaAtencion;

    public String getFechaAtencionTexto() {
        return fechaAtencion == null ? "" : fechaAtencion.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String getFechaTexto() {
        return fecha == null ? "" : fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Mascota getMascota() { return mascota; }
    public void setMascota(Mascota mascota) { this.mascota = mascota; }
    public TipoEvento getTipo() { return tipo; }
    public void setTipo(TipoEvento tipo) { this.tipo = tipo; }
    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public LocalDate getFechaAtencion() { return fechaAtencion; }
    public void setFechaAtencion(LocalDate fechaAtencion) { this.fechaAtencion = fechaAtencion; }
    public Usuario getAutor() { return autor; }
    public void setAutor(Usuario autor) { this.autor = autor; }
}
