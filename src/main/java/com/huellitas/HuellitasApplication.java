package com.huellitas;

import com.huellitas.servicio.UsuarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class HuellitasApplication {

    public static void main(String[] args) {
        SpringApplication.run(HuellitasApplication.class, args);
    }

    // D-05: al iniciar, si no hay usuarios, se crea un Coordinador de prueba (datos ficticios)
    @Bean
    CommandLineRunner crearCoordinadorDePrueba(UsuarioService usuarioService) {
        return args -> usuarioService.crearCoordinadorDePruebaSiNoHayUsuarios();
    }
}
