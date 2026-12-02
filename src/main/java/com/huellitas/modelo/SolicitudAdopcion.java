package com.huellitas.modelo;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Sprint 3: tabla "solicitudes_adopcion". Un Adoptante pide una mascota APTA y el Coordinador la resuelve.
@Entity
@Table(name = "solicitudes_adopcion")
public class SolicitudAdopcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "mascota_id", nullable = false)
    private Mascota mascota;

    @ManyToOne
    @JoinColumn(name = "adoptante_id", nullable = false)
    private Usuario adoptante;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    @Column(nullable = false, length = 1000)
    private String motivo;

    @Column(nullable = false, length = 40)
    private String vivienda;

    @Column(name = "otras_mascotas", nullable = false)
    private boolean otrasMascotas;

    // Motivo de la decisión del Coordinador (aprobar o rechazar)
    @Column(length = 500)
    private String respuesta;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;

    @ManyToOne
    @JoinColumn(name = "resuelta_por")
    private Usuario resueltaPor;

    public boolean estaPendiente() {
        return estado == EstadoSolicitud.PENDIENTE;
    }

    public String getFechaTexto() {
        return fecha == null ? "" : fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public String getFechaRespuestaTexto() {
        return fechaRespuesta == null ? "" : fechaRespuesta.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Mascota getMascota() { return mascota; }
    public void setMascota(Mascota mascota) { this.mascota = mascota; }
    public Usuario getAdoptante() { return adoptante; }
    public void setAdoptante(Usuario adoptante) { this.adoptante = adoptante; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getVivienda() { return vivienda; }
    public void setVivienda(String vivienda) { this.vivienda = vivienda; }
    public boolean isOtrasMascotas() { return otrasMascotas; }
    public void setOtrasMascotas(boolean otrasMascotas) { this.otrasMascotas = otrasMascotas; }
    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public void setFechaRespuesta(LocalDateTime fechaRespuesta) { this.fechaRespuesta = fechaRespuesta; }
    public Usuario getResueltaPor() { return resueltaPor; }
    public void setResueltaPor(Usuario resueltaPor) { this.resueltaPor = resueltaPor; }
}
