# Huellitas - Sprint 1, 2 y 3

Java 21 · Spring Boot 3.3 · Maven · JPA · Thymeleaf · Bootstrap 5 · PostgreSQL (Neon).

> Guía del código con archivos y líneas: [GUIA-CODIGO.md](GUIA-CODIGO.md)

## Ejecutar (puerto 8106)
1. Variables de entorno: `NEON_URL`, `NEON_USER`, `NEON_PASSWORD`.
2. Ejecuta `HuellitasApplication` y abre **http://localhost:8106**
3. Usuario de prueba: `coordinador@huellitas.com` / `huellitas123`.

## Base de datos
Se actualiza sola (`ddl-auto=update`), sin borrar datos. Se agregan columnas opcionales a `mascotas`
(edad_meses, sexo, tamano, descripcion, condicion_inicial, observaciones_rescate, estado_salud), a `eventos_mascota`
(fecha_atencion) y a `fotos_mascota` (mascota_id), y la tabla nueva `tareas`.

## Qué incluye
- **Inicio:** el diseño original, con las secciones "Así cuidamos a cada mascota", "Nosotros" y "Contacto" agregadas debajo.
  Los datos de contacto se cambian en `application.properties` (`huellitas.contacto.*`).
- **Permisos en el backend:** `config/Permisos.java` (tabla de rutas por rol) + `AccesoInterceptor` en cada petición.
- **Coordinador:** panel con estadísticas, usuarios (crear, editar, cambiar entre Rescatista/Veterinario/Voluntario, activar, desactivar, eliminar si no tiene registros), mascotas, tareas para voluntarios.
- **Rescatista:** registrar ingreso (lugar, fecha, condición inicial, observaciones, fotos), "Mis rescates", editar solo sus fichas.
- **Veterinario:** evaluaciones (con fecha de atención), vacunas, estado de salud, pendientes, mis atenciones, cambio de estado.
- **Voluntario:** mis tareas, registrar paseos/alimentación/actividades, datos médicos solo de lectura.
- **Adoptante:** registro, inicio de sesión, panel con mensaje amable y mi perfil.
- Historial cronológico sin editar ni borrar; fichas de mascotas adoptadas bloqueadas.


## Sprint 3 (solicitudes de adopción y entrega)
- **HU-12** El adoptante ve las mascotas **Aptas** (`/adoptar`, con filtros) y envía una solicitud. Reglas: la mascota debe estar Apta, el adoptante debe tener nombre, correo y teléfono completos y no puede tener otra solicitud pendiente para la misma mascota. Queda **Pendiente** con su fecha.
- **HU-13** "Mis solicitudes": el adoptante consulta el estado de las suyas (y puede cancelar las pendientes).
- **HU-14** El coordinador aprueba o rechaza **indicando el motivo**. Al aprobar, la mascota pasa a *En proceso de adopción* y las otras solicitudes pendientes de esa mascota se rechazan.
- **HU-15 / CR-001** El veterinario registra la **revisión médica final** en la ficha (mascota Apta o en proceso). El coordinador solo puede **registrar la entrega** si esa revisión existe; la mascota queda *Adoptada* y su ficha se bloquea.
- **HU-16** "Reportes": resumen de mascotas y solicitudes por estado (más especie, salud, tareas y usuarios).
- El inicio muestra las mascotas disponibles y "Adoptar" lleva al catálogo.
- Tabla nueva: `solicitudes_adopcion` (se crea sola al arrancar).

