# 🐾 Huellitas

Aplicación web para la gestión de un refugio de mascotas. Cubre todo el ciclo: **rescate, atención médica, cuidados diarios y adopción**, con acceso diferenciado para cinco roles.

## 👥 Autores

- Daniel Jerez
- Julieth León
- Laura Galvis

---

## 🛠️ Tecnologías

| Pieza | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 3.3 |
| Construcción | Maven |
| Persistencia | JPA / Hibernate |
| Base de datos | PostgreSQL (Neon) |
| Vistas | Thymeleaf + Bootstrap 5 |
| Seguridad | Interceptor propio + tabla de permisos por ruta, contraseñas con `spring-security-crypto` |

---

## 🚀 Cómo ejecutarlo

1. Configura las variables de entorno de la base de datos:
   - `NEON_URL`
   - `NEON_USER`
   - `NEON_PASSWORD`
2. Ejecuta la clase `HuellitasApplication` (desde el IDE o con `mvn spring-boot:run`).
3. Abre **http://localhost:8106**

**Usuario de prueba (Coordinador):**

| Correo | Contraseña |
|---|---|
| `coordinador@huellitas.com` | `huellitas123` |

> Las tablas se crean y actualizan solas al arrancar (`ddl-auto=update`), sin borrar datos.

---

## 🐶 Ciclo de vida de una mascota

```
Rescatada → En tratamiento → Apta → En proceso de adopción → Adoptada
```

Cuando una mascota queda **Adoptada**, su ficha se bloquea. El historial es cronológico y no se puede editar ni borrar.

---

## 🔐 Roles y qué hace cada uno

Cada usuario tiene **un solo rol**.

### Coordinador
- Gestiona usuarios: crea, edita, cambia entre Rescatista / Veterinario / Voluntario, activa, desactiva o elimina (si no tienen registros).
- Ve todas las mascotas y puede editar cualquier ficha.
- Asigna tareas a los voluntarios.
- Aprueba o rechaza solicitudes de adopción **indicando el motivo**. Al aprobar, la mascota pasa a *En proceso de adopción* y las demás solicitudes pendientes de esa mascota se rechazan.
- Registra la entrega final, solo si el veterinario hizo la revisión médica final.
- Consulta reportes y estadísticas.

### Rescatista
- Registra el ingreso de una mascota: lugar, fecha, condición inicial, observaciones y fotos.
- Consulta "Mis rescates".
- Solo edita las fichas que él mismo creó.

### Veterinario
- Registra evaluaciones (con fecha de atención), vacunas y estado de salud.
- Consulta "Pendientes" y "Mis atenciones".
- Cambia el estado de la mascota.
- Registra la **revisión médica final**, requisito para la entrega.

### Voluntario
- Consulta "Mis tareas" y actualiza su estado.
- Registra paseos, alimentación y actividades.
- Ve los datos médicos solo en modo lectura.

### Adoptante
- Es el único rol que se registra por su cuenta.
- Ve el catálogo de mascotas **Aptas** con filtros y envía solicitudes de adopción.
- Requisitos: nombre, correo y teléfono completos, y no tener otra solicitud pendiente para la misma mascota.
- Consulta "Mis solicitudes" y puede cancelar las pendientes.

---

## 🌐 Zonas públicas (sin sesión)

Inicio, inicio de sesión, registro de adoptante y catálogo de adopción (solo muestra mascotas Aptas).

---

## 🛡️ Seguridad

- `config/Permisos.java` es una **tabla única de rutas por rol**.
- `AccesoInterceptor` la consulta en **cada petición**: cambiar la URL a mano no sirve.
- Si una ruta no tiene regla, el acceso se niega por defecto.
- Cookie de sesión `HttpOnly` y `SameSite=Lax`.

---

## 📁 Estructura del proyecto

```
src/main/java/com/huellitas/
├── HuellitasApplication.java   arranque + coordinador de prueba
├── config/                     interceptor y tabla de permisos
├── controlador/                rutas HTTP y armado de vistas
├── modelo/                     entidades JPA y enums
├── repositorio/                interfaces Spring Data
└── servicio/                   reglas de negocio y transacciones

src/main/resources/
├── application.properties      puerto, BD, fotos, cookies, contacto
├── templates/                  vistas Thymeleaf
└── static/                     css, js, img
```

> Para un recorrido detallado archivo por archivo, consulta [GUIA-CODIGO.md](GUIA-CODIGO.md).

---

## ⚙️ Configuración útil

Los datos de contacto que aparecen al final de la página de inicio se cambian en `application.properties`:

```properties
huellitas.contacto.correo=
huellitas.contacto.telefono=
huellitas.contacto.direccion=
huellitas.contacto.horario=
```

Si dejas uno vacío, no se muestra. Las fotos de las mascotas tienen un límite de 2 MB.

---

## 📦 Avance por sprints

- **Sprint 1 y 2:** usuarios y roles, fichas de mascotas, historial, evaluaciones, vacunas, cuidados y tareas de voluntarios.
- **Sprint 3:** solicitudes de adopción, aprobación o rechazo con motivo, revisión médica final, entrega y reportes.
