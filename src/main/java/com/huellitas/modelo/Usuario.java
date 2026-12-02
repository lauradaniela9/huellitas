package com.huellitas.modelo;

import jakarta.persistence.*;

// HU-02, HU-03 / RF-03, RF-04: tabla "usuarios"
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)   // RN-01: correo único
    private String correo;

    private String telefono;

    @Column(nullable = false)
    private String contrasena;                  // se guarda con hash BCrypt (D-02)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;              // RN-03: cuenta desactivada no entra

    // ----- Ayudas para saber qué puede hacer cada rol (HU-04 / RF-05, RF-06) -----
    public boolean esCoordinador() {
        return rol == Rol.COORDINADOR;
    }

    public boolean esRescatista() {
        return rol == Rol.RESCATISTA;
    }

    public boolean esAdoptante() {
        return rol == Rol.ADOPTANTE;
    }

    // el Coordinador edita todas las fichas; el Rescatista solo las que él mismo registró
    public boolean puedeEditarFicha(Mascota mascota) {
        return mascota != null && (esCoordinador() || (esRescatista() && mascota.esDe(this)));
    }

    // HU-12: para pedir una adopción hay que tener nombre, correo y teléfono completos
    public boolean tieneDatosDeContacto() {
        return nombre != null && !nombre.isBlank() && correo != null && !correo.isBlank()
                && telefono != null && !telefono.isBlank();
    }

    public boolean puedeRegistrarMascotas() {
        return rol == Rol.COORDINADOR || rol == Rol.RESCATISTA;
    }

    // HU-07, HU-08: solo el Veterinario registra evaluaciones y vacunas
    public boolean esVeterinario() {
        return rol == Rol.VETERINARIO;
    }

    // HU-10: solo el Voluntario registra cuidados
    public boolean esVoluntario() {
        return rol == Rol.VOLUNTARIO;
    }

    // HU-09: el Veterinario y el Coordinador cambian el estado de una mascota
    public boolean puedeCambiarEstado() {
        return rol == Rol.VETERINARIO || rol == Rol.COORDINADOR;
    }

    // Personal del refugio = Coordinador, Rescatista, Veterinario y Voluntario
    public boolean esPersonal() {
        return rol != Rol.ADOPTANTE;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
