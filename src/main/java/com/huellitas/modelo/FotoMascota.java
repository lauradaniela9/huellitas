package com.huellitas.modelo;

import jakarta.persistence.*;

// HU-05 / RF-07 (ADR-07): la foto vive en su propia tabla "fotos_mascota"
// para que las búsquedas de mascotas no carguen las imágenes.
@Entity
@Table(name = "fotos_mascota")
public class FotoMascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private byte[] datos;       // bytea en PostgreSQL

    @Column(nullable = false)
    private String tipo;        // image/jpeg, image/png o image/webp

    // fotos extra de la galería. La foto principal sigue enlazada desde mascotas.foto_id (este campo queda null)
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    private Mascota mascota;

    public Mascota getMascota() { return mascota; }
    public void setMascota(Mascota mascota) { this.mascota = mascota; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public byte[] getDatos() { return datos; }
    public void setDatos(byte[] datos) { this.datos = datos; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
}
