# Guía del código — Huellitas

Guía práctica para moverse por el proyecto: qué hace cada archivo importante, en qué línea está y cómo se conectan las piezas.

> Las líneas corresponden a la versión actual del código. Si editas un archivo, los números de abajo pueden moverse; usa el nombre de la clase/método como referencia principal.

---

## Índice

1. [Vista rápida](#1-vista-rápida)
2. [Arranque y configuración](#2-arranque-y-configuración)
3. [Seguridad y sesión](#3-seguridad-y-sesión)
4. [Modelo de datos](#4-modelo-de-datos)
5. [Repositorios](#5-repositorios)
6. [Servicios](#6-servicios)
7. [Controladores y rutas](#7-controladores-y-rutas)
8. [Plantillas Thymeleaf](#8-plantillas-thymeleaf)
9. [CSS](#9-css)
10. [JavaScript](#10-javascript)
11. [Flujos clave paso a paso](#11-flujos-clave-paso-a-paso)
12. [Reglas de negocio en el código](#12-reglas-de-negocio-en-el-código)
13. [Cómo agregar cosas (checklist)](#13-cómo-agregar-cosas-checklist)
14. [Trampas y detalles importantes](#14-trampas-y-detalles-importantes)
15. [Mapa de archivos](#15-mapa-de-archivos)

---

## 1. Vista rápida

| Pieza | Versión / tecnología | Dónde |
|---|---|---|
| Java | 21 (el runner de prueba usa Java 25) | `pom.xml:20` |
| Spring Boot | 3.3.5 | `pom.xml:6-11` |
| Dependencias | Web, Thymeleaf, JPA, PostgreSQL, spring-security-crypto | `pom.xml:23-46` |
| Base de datos | PostgreSQL en Neon, credenciales por variables de entorno | `application.properties:7-9` |
| Puerto | `8106` | `application.properties:4` |
| Plantillas | Thymeleaf + Bootstrap 5 + Font Awesome + Fredoka/Nunito | `fragmentos.html:10-13` |
| Persistencia | JPA/Hibernate con `ddl-auto=update` | `application.properties:12` |
| Seguridad | Interceptor propio + tabla de permisos (sin Spring Security completo) | `AccesoInterceptor.java`, `Permisos.java` |

Estructura general:

```
src/main/java/com/huellitas/
├── HuellitasApplication.java      arranque + coordinador de prueba
├── config/                        interceptor y tabla de permisos
├── controlador/                   rutas HTTP y armado de vistas
├── modelo/                        entidades JPA y enums
├── repositorio/                   interfaces Spring Data
└── servicio/                      reglas de negocio y transacciones

src/main/resources/
├── application.properties         puerto, BD, fotos, cookies
├── templates/                     vistas Thymeleaf
└── static/                        css, js, img
```

---

## 2. Arranque y configuración

### Punto de entrada

| Qué | Archivo:línea |
|---|---|
| `main` de Spring Boot | `src/main/java/com/huellitas/HuellitasApplication.java:12-14` |
| Coordinador de prueba si no hay usuarios | `HuellitasApplication.java:17-20` |
| Implementación del seed | `src/main/java/com/huellitas/servicio/UsuarioService.java:213` |

### `src/main/resources/application.properties`

| Línea | Clave | Para qué sirve |
|---|---|---|
| 3-4 | `server.port=8106` | URL `http://localhost:8106` |
| 6-9 | `spring.datasource.*` | Toma `NEON_URL`, `NEON_USER`, `NEON_PASSWORD` del entorno |
| 12 | `ddl-auto=update` | Hibernate crea/actualiza tablas desde las entidades |
| 13 | `open-in-view=false` | No hay carga perezosa fuera de la transacción (ver trampas) |
| 15 | `thymeleaf.cache=false` | Cambios de HTML visibles sin reiniciar |
| 18-19 | `multipart.max-file-size=5MB` | Límite del contenedor (el servicio valida 2 MB) |
| 22-24 | `resources.chain.strategy.content.*` | Versión por hash de CSS/JS para evitar caché vieja |
| 27-28 | cookie `same-site=lax`, `http-only` | Protección básica de la cookie de sesión |
| 32-35 | `huellitas.contacto.*` | Datos que muestra el pie de página |

### Cómo se arranca (PowerShell)

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:NEON_URL='jdbc:postgresql://...'
$env:NEON_USER='...'
$env:NEON_PASSWORD='...'
mvn spring-boot:run
```

La app queda en `http://localhost:8106`. Usuario de prueba documentado en `README.md:10`: `coordinador@huellitas.com` / `huellitas123`.

---

## 3. Seguridad y sesión

Esta es la parte más importante del backend: **cada petición pasa por un interceptor que consulta una tabla de permisos**.

| Pieza | Archivo:línea | Qué hace |
|---|---|---|
| Registro del interceptor | `config/WebConfig.java:17-20` | Aplica a `/**` y excluye `/css`, `/js`, `/img`, `/favicon.png` |
| Interceptor | `config/AccesoInterceptor.java:28-46` | Busca la regla, lee el usuario fresco y decide: público / login / 403 |
| Usuario fresco desde BD | `AccesoInterceptor.java:49-65` | Si lo desactivaron o cambió de rol, se nota al instante |
| Regla de "cuenta desactivada" | `AccesoInterceptor.java:59-61` | Invalida la sesión (RN-03) |
| Tabla de permisos | `config/Permisos.java:79-137` | Define rutas públicas, con sesión y por rol |
| Búsqueda de regla | `Permisos.java:140-147` | **Primera coincidencia** método + patrón; si no hay regla → `SIN_REGLA` |
| Regla de edición de ficha | `Permisos.java:151-153` | Coordinador edita todas; Rescatista solo las suyas |
| Debilidad por defecto | `Permisos.java:13-14` | Una ruta no listada **no** entra con sesión |
| Sesión | `controlador/Sesion.java:9-17` | Constante `"usuario"` y `Sesion.actual(session)` |
| Error 403 | `controlador/ManejadorErrores.java:14-21` | Devuelve `acceso-denegado.html` con estado 403 |
| Login | `controlador/AuthController.java:52-67` | Verifica credenciales y crea sesión nueva con `changeSessionId()` |
| Logout | `AuthController.java:70-74` | Invalida la sesión |

### Permisos por bloque (`Permisos.java`)

| Líneas | Bloque |
|---|---|
| 81-89 | Públicas: `/`, login, logout, registro, catálogo, fotos, error |
| 92-94 | Cualquier sesión: `/menu`, `/perfil`, `/historial` |
| 97-99 | Adoptante: solicitar, mis solicitudes, cancelar |
| 102-108 | Coordinador: solicitudes, reportes, usuarios, tareas |
| 112-119 | Fichas: crear/editar (Coordinador+Rescatista), fotos, estados |
| 122 | Rescatista: `/mis-rescates` |
| 125-130 | Veterinario: evaluaciones, vacunas, salud, revisión final, pendientes, atenciones |
| 133-136 | Voluntario: cuidados, mis tareas, cambio de estado de tarea |

### Detalle fino

- El interceptor **no** valida reglas de negocio por registro; eso lo hacen los servicios (por ejemplo, que un Rescatista solo edite su ficha).
- Los métodos sin `metodos(...)` aceptan cualquier verbo (`Permisos.java:37-38` y `68`).
- No hay token CSRF porque no se usa Spring Security completo. La mitigación actual es `SameSite=Lax` en la cookie (`application.properties:27`) y que las acciones que cambian datos son `POST`.
- Las fotos se protegen aparte: el controlador solo las entrega si `puedeVerFotos(...)` da verdadero (`MascotaController.java:179-196`, `MascotaService.java:300-310`).

---

## 4. Modelo de datos

### Entidades

| Entidad | Tabla | Archivo:línea | Puntos clave |
|---|---|---|---|
| `Usuario` | `usuarios` | `modelo/Usuario.java:6-30` | Correo único (17), contraseña BCrypt (23), rol (25-27), activo (29-30) |
| `Mascota` | `mascotas` | `modelo/Mascota.java:8-63` | Estado (25-27), foto principal `OneToOne` perezosa (38-40), datos de ficha (42-63) |
| `FotoMascota` | `fotos_mascota` | `modelo/FotoMascota.java:7-24` | Bytes en `datos` (15-16), tipo MIME (18-19), galería opcional (21-24) |
| `EventoMascota` | `eventos_mascota` | `modelo/EventoMascota.java:10-40` | Historial inmutable (8-9), tipo (23-25), detalle (27-28), autor (34-36), fecha de atención (38-40) |
| `SolicitudAdopcion` | `solicitudes_adopcion` | `modelo/SolicitudAdopcion.java:8-49` | Mascota/adoptante (16-22), estado (27-29), motivo/vivienda (31-38), respuesta (40-49) |
| `Tarea` | `tareas` | `modelo/Tarea.java:9-50` | Tipo (23-24), mascota opcional (26-29), voluntario (31-33), estado (45-47) |

### Ayudas dentro de las entidades

| Método | Archivo:línea | Uso |
|---|---|---|
| `tieneFoto()` | `Mascota.java:66-68` | Evita cargar bytes solo para saber si hay foto |
| `estaBloqueada()` | `Mascota.java:71-73` | Ficha adoptada no se edita |
| `estaDisponible()` | `Mascota.java:76-78` | Solo `APTA` aparece en el catálogo |
| `esDe(usuario)` | `Mascota.java:81-83` | Regla del Rescatista |
| `getEdadCategoria()` | `Mascota.java:86-100` | Cachorro / Joven / Adulto / Senior |
| `getEdadTexto()` | `Mascota.java:102-119` | "2 años y 3 meses" para las tarjetas |
| `puedeEditarFicha()` | `Usuario.java:46-48` | Coordinador o dueño de la ficha |
| `tieneDatosDeContacto()` | `Usuario.java:51-54` | Requisito para solicitar adopción |
| `puedeCambiarEstado()` | `Usuario.java:71-73` | Veterinario o Coordinador |

### Enums

| Enum | Archivo:línea | Valores |
|---|---|---|
| `Rol` | `modelo/Rol.java:4-9` | COORDINADOR, RESCATISTA, VETERINARIO, VOLUNTARIO, ADOPTANTE |
| `EstadoMascota` | `modelo/EstadoMascota.java:4-9` + `siguiente()` 23-31 | RESCATADA → EN_TRATAMIENTO → APTA → EN_PROCESO_ADOPCION → ADOPTADA |
| `EstadoSalud` | `modelo/EstadoSalud.java:4-9` | SIN_VALORAR, SALUDABLE, EN_RECUPERACION, CON_ENFERMEDAD, CRITICO |
| `EstadoSolicitud` | `modelo/EstadoSolicitud.java:4-8` | PENDIENTE, APROBADA, RECHAZADA, CANCELADA |
| `EstadoTarea` | `modelo/EstadoTarea.java:4-7` | PENDIENTE, EN_CURSO, COMPLETADA |
| `TipoEvento` | `modelo/TipoEvento.java:4-8` | EVALUACION, VACUNA, CUIDADO, ESTADO (con icono) |

> Importante: el flujo "manual" desde la ficha solo llega hasta `APTA` (`EstadoMascota.java:23-31`). `EN_PROCESO_ADOPCION` y `ADOPTADA` los pone el flujo de solicitudes (`MascotaService.java:441`).

---

## 5. Repositorios

Todas son interfaces de Spring Data; no hay implementaciones escritas a mano.

| Repositorio | Archivo:línea | Consultas destacadas |
|---|---|---|
| `UsuarioRepository` | `repositorio/UsuarioRepository.java:9-26` | `findByCorreo` (11), `existsByCorreo` (13), conteos por rol/estado (20-26) |
| `MascotaRepository` | `repositorio/MascotaRepository.java:13-42` | Búsqueda por nombre/estado (16-22), por rescatista (24), conteos (26-32), `findSinEventos` (37-39), ingresos desde fecha (42) |
| `FotoMascotaRepository` | `repositorio/FotoMascotaRepository.java:9-13` | IDs de galería por mascota |
| `EventoMascotaRepository` | `repositorio/EventoMascotaRepository.java:12-36` | Historial (15), últimos registros (18-20), existencia de revisión final (29), conteo de mascotas atendidas (35-36) |
| `SolicitudAdopcionRepository` | `repositorio/SolicitudAdopcionRepository.java:8-28` | Listados por estado/adoptante (10-16), pendiente por mascota (24) |
| `TareaRepository` | `repositorio/TareaRepository.java:8-22` | Listados por estado/voluntario (10-14), conteos (16-22) |

---

## 6. Servicios

Aquí vive la lógica de negocio y las transacciones. Los controladores no deberían tocar repositorios directamente.

| Servicio | Archivo | Métodos importantes |
|---|---|---|
| `UsuarioService` | `servicio/UsuarioService.java` | `iniciarSesion` 42, `registrarAdoptante` 54, `crearUsuarioDelRefugio` 69, `editar` 106, `desactivar` 137, `eliminar` 161, `actualizarPerfil` 184, seed 213, BCrypt 29/245, validaciones 252-281 |
| `MascotaService` | `servicio/MascotaService.java` | `registrar` 65, `editarFicha` 90, fotos 115-155, `buscar` 166, `disponibles` 179, `destacadas` 190, `disponiblePorId` 196, historial 257, foto/galería 271-296, `puedeVerFotos` 300, evaluación 316, vacuna 339, revisión final 360, salud 378, cuidado 403, cambio de estado 425, estado por adopción 441, guardar evento 490, validar ficha 502 |
| `AdopcionService` | `servicio/AdopcionService.java` | `solicitar` 45, `cancelar` 85, listados 100-124, `aprobar` 137, `rechazar` 164, `confirmarEntrega` 178, validaciones 195-223 |
| `TareaService` | `servicio/TareaService.java` | `crear` 37, `eliminar` 90, `cambiarEstado` 104, `listar` 124, `deVoluntario` 130 |
| `PanelService` | `servicio/PanelService.java` | `vistaDelRol` 52-54, datos de cada panel (coordinador 57, rescatista 79, …) |
| `DatosFicha` | `servicio/DatosFicha.java:8` | DTO del formulario de mascota; `desde(m)` 24 |
| `AccesoDenegadoException` | `servicio/AccesoDenegadoException.java:5` | Excepción que termina en 403 |

### Validaciones y límites que conviene conocer

| Regla | Archivo:línea |
|---|---|
| Correo único (RN-01) | `UsuarioService.java:252-269` |
| Contraseña mínimo 8 caracteres | `UsuarioService.java:277-281` |
| Siempre debe quedar un coordinador activo | `UsuarioService.java:234-238` |
| Foto máximo 2 MB | `MascotaService.java:36` |
| Foto redimensionada a 800 px en el navegador | `static/js/foto.js:9-11` |
| Ficha adoptada bloqueada | `Mascota.java:71-73`, validada en `MascotaService.java:471-478` |
| Historial solo se agrega | `EventoMascota.java:8-9` |

---

## 7. Controladores y rutas

Todas las rutas son relativas a `http://localhost:8106`.

### Públicas y sesión

| Método | Ruta | Archivo:línea | Notas |
|---|---|---|---|
| GET | `/` | `controlador/AuthController.java:32` | Carga `destacadas(6)` para el carrusel (37) |
| GET | `/login` | `AuthController.java:43` | Si ya hay sesión → `/menu` |
| POST | `/login` | `AuthController.java:52` | Crea sesión y `changeSessionId()` (60) |
| GET | `/logout` | `AuthController.java:70` | Invalida sesión |
| GET | `/registro` | `AuthController.java:77` | Formulario de adoptante |
| POST | `/registro` | `AuthController.java:86` | Crea adoptante y redirige al login |
| GET | `/menu` | `AuthController.java:107` | Elige panel según rol (110-118) |

### Catálogo y adopción

| Método | Ruta | Archivo:línea | Notas |
|---|---|---|---|
| GET | `/adoptar` | `controlador/CatalogoController.java:29` | Lista solo mascotas `APTA` |
| GET | `/adoptar/{id}` | `CatalogoController.java:48` | Ficha pública de adopción |
| POST | `/adoptar/{id}/solicitar` | `CatalogoController.java:66` | Solo Adoptante |
| GET | `/solicitudes` | `controlador/SolicitudController.java:26` | Bandeja del Coordinador |
| POST | `/solicitudes/{id}/aprobar` | `SolicitudController.java:40` | Pasa mascota a "En proceso" |
| POST | `/solicitudes/{id}/rechazar` | `SolicitudController.java:52` | Exige motivo |
| POST | `/solicitudes/{id}/entregar` | `SolicitudController.java:64` | Exige revisión final |
| GET | `/mis-solicitudes` | `SolicitudController.java:75` | Vista del Adoptante |
| POST | `/mis-solicitudes/{id}/cancelar` | `SolicitudController.java:82` | Solo si está pendiente |

### Mascotas y fichas

| Método | Ruta | Archivo:línea | Notas |
|---|---|---|---|
| GET | `/mascotas` | `controlador/MascotaController.java:150` | Listado del personal con filtros |
| GET | `/mascotas/nueva` | `MascotaController.java:39` | Formulario de ingreso |
| POST | `/mascotas/nueva` | `MascotaController.java:48` | Registra mascota + foto |
| GET | `/mascotas/{id}` | `controlador/FichaController.java:33` | Ficha interna (personal) |
| GET | `/mascotas/{id}/editar` | `MascotaController.java:67` | Editar ficha |
| POST | `/mascotas/{id}/editar` | `MascotaController.java:86` | Guardar cambios |
| POST | `/mascotas/{id}/fotos` | `MascotaController.java:114` | Agregar foto a galería |
| POST | `/mascotas/{id}/foto/eliminar` | `MascotaController.java:127` | Solo Coordinador |
| POST | `/mascotas/{id}/fotos/{fotoId}/eliminar` | `MascotaController.java:138` | Solo Coordinador |
| GET | `/mascotas/{id}/foto` | `MascotaController.java:179` | Foto principal con control de acceso |
| GET | `/mascotas/{id}/fotos/{fotoId}` | `MascotaController.java:189` | Foto de galería |
| GET | `/mis-rescates` | `MascotaController.java:168` | Mascotas del Rescatista |

### Atención veterinaria y cuidados

| Método | Ruta | Archivo:línea | Notas |
|---|---|---|---|
| POST | `/mascotas/{id}/evaluaciones` | `FichaController.java:52` | Solo Veterinario |
| POST | `/mascotas/{id}/vacunas` | `FichaController.java:69` | Solo Veterinario |
| POST | `/mascotas/{id}/salud` | `FichaController.java:84` | Estado de salud |
| POST | `/mascotas/{id}/revision-final` | `FichaController.java:99` | Requisito para entregar |
| POST | `/mascotas/{id}/cuidados` | `FichaController.java:114` | Solo Voluntario |
| POST | `/mascotas/{id}/estado` | `FichaController.java:129` | Cambio manual de estado |
| GET | `/pendientes` | `controlador/VeterinariaController.java:23` | Bandeja del Veterinario |
| GET | `/atenciones` | `VeterinariaController.java:35` | Registros propios |
| GET | `/cuidados` | `controlador/TareaController.java:109` | Formulario de cuidado |
| POST | `/cuidados` | `TareaController.java:120` | Registrar cuidado |

### Tareas, usuarios, perfil y reportes

| Método | Ruta | Archivo:línea | Notas |
|---|---|---|---|
| GET | `/tareas` | `controlador/TareaController.java:37` | Listado del Coordinador |
| GET | `/tareas/nueva` | `TareaController.java:46` | Formulario |
| POST | `/tareas/nueva` | `TareaController.java:52` | Asignar tarea |
| POST | `/tareas/{id}/eliminar` | `TareaController.java:77` | Solo si está pendiente |
| GET | `/mis-tareas` | `TareaController.java:89` | Vista del Voluntario |
| POST | `/mis-tareas/{id}/estado` | `TareaController.java:96` | Avanzar estado |
| GET | `/usuarios` | `controlador/UsuarioController.java:29` | Clase mapeada a `/usuarios` (19) |
| GET | `/usuarios/nuevo` | `UsuarioController.java:41` | Crear usuario |
| POST | `/usuarios/nuevo` | `UsuarioController.java:48` | Guardar usuario |
| GET | `/usuarios/{id}/editar` | `UsuarioController.java:71` | Editar |
| POST | `/usuarios/{id}/editar` | `UsuarioController.java:86` | Guardar cambios |
| POST | `/usuarios/desactivar/{id}` | `UsuarioController.java:115` | Desactivar |
| POST | `/usuarios/activar/{id}` | `UsuarioController.java:126` | Activar |
| POST | `/usuarios/eliminar/{id}` | `UsuarioController.java:137` | Solo sin registros |
| GET | `/perfil` | `controlador/PerfilController.java:23` | Datos propios |
| POST | `/perfil` | `PerfilController.java:33` | Guardar perfil |
| GET | `/historial` | `controlador/HistorialController.java:44` | Historial filtrable |
| GET | `/reportes` | `controlador/ReporteController.java:18` | Estadísticas |

### Advice (datos para todas las vistas)

| Qué | Archivo:línea | Efecto |
|---|---|---|
| `usuarioActual` | `controlador/DatosComunes.java:31-34` | Permite `${usuarioActual}` en cualquier plantilla |
| `contacto` | `DatosComunes.java:36-44` | Datos del pie desde `application.properties` |
| Manejo de 403 | `ManejadorErrores.java:14-21` | Plantilla `acceso-denegado.html` |

---

## 8. Plantillas Thymeleaf

### Fragmentos compartidos — `templates/fragmentos.html`

| Fragmento | Línea | Para qué |
|---|---|---|
| `cabeza(titulo)` | 5-14 | `<head>` común: Bootstrap, Font Awesome, fuentes, CSS |
| `cabecera` | 18-24 | Logo + saludo del usuario en pantallas con sesión |
| `menu(activo)` | 27-68 | Menú lateral que cambia según el rol |
| `barra-publica(activo)` | 71-79 | Barra superior de páginas públicas |
| `pie-publico` | 82-90 | Pie de contacto público |
| `alertas` | 93-96 | Mensajes de error/éxito |
| `adornos-lados` | 99-128 | Huellitas decorativas del login/registro |

### Inicio — `templates/inicio.html`

| Bloque | Línea | Contenido |
|---|---|---|
| Ola del hero | 9-12 | Dos capas; la inferior `#FCBAD3` empalma con el carrusel |
| Decoración del hero | 14-45 | Huellitas, corazones y rayitas |
| Perro | 46 | `hero-cachorro.png` |
| Barra superior | 48-56 | Logo, navegación y botón de login |
| Hero | 58-67 | Título en imagen, frase y CTA |
| **Sección del carrusel** | **72-138** | Todo lo que se rediseñó |
| Onda superior | 73 | `#FCBAD3`, 60 px, conecta con el hero |
| Huellitas de esquinas | 74-75 | Decorativas, semitransparentes |
| Onda inferior | 76 | `#FFF1E4`, conecta con "Así cuidamos…" |
| Título + corazón | 78-87 | "Mascotas que buscan hogar" |
| Tarjetas | 95-123 | `th:each` sobre `destacadas`, clases `activa/anterior/siguiente/oculta` |
| Etiqueta "Adoptable" | 103 | Píldora sobre la foto |
| Datos de la tarjeta | 109-119 | Especie, edad y personalidad derivada de la descripción |
| Botón "Conocer" | 121 | Lleva a `/adoptar/{id}` |
| Flechas laterales | 126-127 | Sobre las fotos laterales |
| Controles inferiores | 130-134 | Flechas + puntos generados por JS |
| Botón "Ver todas" | 137 | Lleva a `/adoptar` |
| Script del carrusel | 237 | Carga `carrusel.js` |
| "Así cuidamos…" | 139-148 | Pasos del proceso |
| "Encontraron hogar" | 151-210 | Historias con fotos locales |
| "Nosotros" | 212-222 | Objetivos |
| Contacto | 224-235 | Datos desde `application.properties` |

### Catálogo — `templates/catalogo-fragmentos.html`

| Fragmento | Línea | Contenido |
|---|---|---|
| `lista` | 6-46 | Título, filtros (9) y tarjetas (33) |
| `detalle` | 48-104 | Ficha, vacunas, galería y formulario de solicitud (86) |

`adoptar.html` y `adoptar-detalle.html` deciden el layout según haya sesión (`adoptar.html:7-22`, `adoptar-detalle.html:7-22`) e insertan el fragmento correspondiente.

### Resto de plantillas

| Plantilla | Archivo:línea clave | Para qué |
|---|---|---|
| `login.html` | formulario 22 | Login con panel e ilustración |
| `registro.html` | formulario 22 | Registro de adoptante |
| `mascotas.html` | filtros 15, tarjetas 32 | Listado interno |
| `mascota-ficha.html` | ficha 13, fotos 59-84, acciones 86-101, formularios vet 103-156 | Ficha completa |
| `mascota-form.html` | formulario 12, secciones 13/40/55 | Alta/edición de mascota |
| `historial.html` | chips 18, eventos 26 | Historial cronológico |
| `solicitudes.html` | lista 26, aprobar 40, rechazar 44, entregar 52 | Bandeja del Coordinador |
| `mis-solicitudes.html` | lista 15, cancelar 26 | Vista del Adoptante |
| `tareas.html` | tabla 24, eliminar 30 | Tareas del Coordinador |
| `tarea-nueva.html` | formulario 12 | Asignar tarea |
| `mis-tareas.html` | tarjetas 14, estados 27-29 | Tareas del Voluntario |
| `cuidados.html` | formulario 13, registros 28-31 | Registrar cuidado |
| `usuarios.html` | tabla 24, acciones 32-36 | Gestión de usuarios |
| `usuario-form.html` | formulario 12 | Crear/editar usuario |
| `perfil.html` | formulario 13 | Datos y contraseña |
| `reportes.html` | tarjetas 18-50 | Estadísticas |
| `atenciones.html` | tabla 15 | Registros del Veterinario |
| `acceso-denegado.html` | mensaje 12 | Pantalla 403 |
| `panel-coordinador.html` | 28-52 | Panel del Coordinador |
| `panel-rescatista.html` | 24-38 | Panel del Rescatista |
| `panel-veterinario.html` | 27-53 | Panel del Veterinario |
| `panel-voluntario.html` | 26-41 | Panel del Voluntario |
| `panel-adoptante.html` | 26-38 | Panel del Adoptante |

---

## 9. CSS

Todo el estilo vive en `src/main/resources/static/css/huellitas.css`.

### Variables y base

| Bloque | Línea |
|---|---|
| Variables de color | 2-9 |
| Fondo global y huellitas | 13-31 |
| Tipografía Fredoka/Nunito | 33 |
| Botones píldora (`.btn-huella`) | 37-54 |
| Campos de formulario | 56-81 |
| Alertas | 83-86 |
| Insignias de rol/estado | 88-98 |
| Decoración | 100-101 |
| Fondo plano (inicio/login/registro) | 103-106 |
| Panel de login/registro | 108-156 |
| Pantalla del inicio | 158-186 |
| Pantallas con sesión (`app`, menú, tarjeta) | 187-287 |
| Responsive del inicio | 288-317 |
| Ficha e historial | 318-440 |
| Paneles, formularios y listas | 375-441 |
| Movimiento reducido | 441 |
| Secciones nuevas del inicio | 443-488 |
| Ficha de mascota | 489-519 |
| Tarjeta de mascota (catálogo) | 520-541 |
| Menú: tarjeta de cierre | 542-553 |
| Ajustes de layout | 554-572 |
| Formularios de mascota | 573-605 |
| Historial | 606-613 |
| Adopción | 614-619 |
| **Carrusel** | **620-933** |

### Carrusel en detalle

| Selector | Línea | Qué controla |
|---|---|---|
| `.bloque-disponibles` | 621-628 | Degradado rosa y padding de la sección |
| Capas del contenido | 629 | Deja ondas y huellitas detrás del contenido |
| `.disponibles-deco` | 630-632 | Huellitas de esquinas |
| `.disponibles-onda-arriba` | 633 | Curva de entrada (60 px) |
| `.disponibles-onda` | 634 | Curva de salida (60 px) |
| `.disponibles-cabecera` | 636-651 | Título entre huellitas |
| `.titulo-carrusel` | 652-659 | Tamaño y color del título |
| `.disponibles-corazon` | 660-675 | Corazón y líneas rosas |
| `.carrusel-mascotas` | 678 | Escenario a todo el ancho |
| `.carrusel-ventana` | 680 | Alto del área visible |
| `.tarjeta-carrusel` | 683-702 | Tarjeta base y transición |
| `.tarjeta-carrusel.activa` | 703-710 | Tarjeta central, escala 1 |
| `.anterior` / `.siguiente` | 711-720 | Laterales, escala .78 y desplazamiento |
| `.oculta` | 722 | Fuera de vista |
| `.tm-foto` / `img` | 724-737 | Foto redondeada y recorte |
| `.tm-etiqueta` | 738-755 | Píldora "Adoptable" |
| `.tm-nombre-carrusel` | 764-776 | Nombre con huellita |
| `.tm-detalle` | 777-782 | Descripción + lista en dos columnas |
| `.tm-descripcion` | 783-793 | Dos líneas máximo |
| `.tm-lista` | 794-814 | Línea vertical y datos |
| `.tm-conocer` | 815-832 | Botón ancho rosa |
| `.carrusel-lateral` | 834-855 | Flechas sobre las fotos |
| `.carrusel-controles` | 857-858 | Controles inferiores (se ocultan si hay 1 sola) |
| `.carrusel-flecha` | 859-873 | Flechas pequeñas |
| `.carrusel-punto` | 874-885 | Puntos y punto activo |
| `.btn-ver-todas` | 888-906 | Píldora "Ver todas las mascotas" |
| Responsive ≤720 px | 908-927 | Tarjeta más chica, datos en fila |
| Responsive ≤420 px | 928-933 | Ajustes finos |

---

## 10. JavaScript

Solo hay tres archivos y ninguno usa frameworks.

### `static/js/carrusel.js`

| Función / bloque | Línea | Qué hace |
|---|---|---|
| Arranque en `DOMContentLoaded` | 3-12 | Busca el carrusel y las tarjetas |
| Constantes | 21-26 | Autoplay 5 s, pausa, `prefers-reduced-motion` |
| `clasePara(posicion)` | 33-39 | Decide `activa`, `siguiente`, `anterior` u `oculta` |
| `actualizarPuntos()` | 41-54 | Punto activo y `aria-label` |
| `pintar()` | 56-70 | Aplica clases, `aria-hidden` e `inert` |
| `crearPuntos()` | 72-85 | Genera un botón por mascota |
| `iniciarAuto()` | 94-102 | Avanza cada 5 s si no está pausado |
| `irA(nuevo)` | 104-108 | Movimiento circular |
| Flechas y puntos | 118-128 | Clics |
| Clic en tarjeta lateral | 131-136 | La centra |
| Pausa al pasar el mouse / foco | 139-156 | No cambia mientras se lee |
| Teclado | 158-166 | Flechas izquierda/derecha |
| Gestos táctiles | 169-192 | Deslizar |
| Pestaña oculta | 194-200 | Detiene el autoplay |
| Inicialización | 202-208 | Oculta controles si hay una sola mascota |

### Otros scripts

| Archivo | Línea | Qué hace |
|---|---|---|
| `static/js/foto.js` | 3-68 | Valida JPG/PNG/WebP, máximo 2 MB y reduce a 800 px antes de enviar |
| `static/js/contrasena.js` | 2-10 | Ojito para mostrar/ocultar contraseña |

---

## 11. Flujos clave paso a paso

### Login

1. `login.html:22` envía `POST /login`.
2. `AuthController.java:52` recibe correo/contraseña.
3. `UsuarioService.java:42` busca el usuario y compara con BCrypt.
4. `AuthController.java:58-60` guarda el usuario en sesión y renueva el ID.
5. Redirige a `/menu` (`AuthController.java:107`).
6. `PanelService.java:52` elige `panel-{rol}.html`.

### Registro de adoptante

1. `registro.html:22` → `POST /registro`.
2. `AuthController.java:86` → `UsuarioService.java:54`.
3. Valida nombre, correo único, teléfono y contraseña.
4. `UsuarioService.java:240-249` hashea con BCrypt y guarda como `ADOPTANTE`.
5. Redirige al login con mensaje de éxito.

### Registrar una mascota

1. `mascota-form.html:12` → `POST /mascotas/nueva`.
2. `MascotaController.java:48` → `MascotaService.java:65`.
3. Valida la ficha (`MascotaService.java:502`) y guarda la foto (`MascotaService.java:115` en adelante).
4. Se crea en estado `RESCATADA` (`Mascota.java:27`).

### Atención veterinaria

1. `mascota-ficha.html:106` (evaluación), `:116` (vacuna), `:124` (salud), `:137` (revisión final).
2. `FichaController.java:52/69/84/99`.
3. `MascotaService.java:316/339/378/360`.
4. Cada acción crea un `EventoMascota` con `guardarEvento` (`MascotaService.java:490`), que es lo que alimenta el historial.

### Adopción y entrega

1. Catálogo: `CatalogoController.java:29` → `MascotaService.java:179` (solo `APTA`).
2. Solicitud: `catalogo-fragmentos.html:86` → `CatalogoController.java:66` → `AdopcionService.java:45`.
3. Coordinador aprueba: `solicitudes.html:40` → `AdopcionService.java:137`; la mascota pasa a `EN_PROCESO_ADOPCION` y se rechazan otras pendientes.
4. Veterinario registra revisión final: `MascotaService.java:360`.
5. Coordinador entrega: `solicitudes.html:52` → `AdopcionService.java:178` → `MascotaService.java:441`; queda `ADOPTADA` y la ficha se bloquea.

### Tareas de voluntarios

1. Coordinador crea: `tarea-nueva.html:12` → `TareaService.java:37`.
2. Voluntario ve: `mis-tareas.html:14` → `TareaService.java:130`.
3. Cambia estado: `mis-tareas.html:27-29` → `TareaService.java:104`.
   - Cambios válidos: `PENDIENTE → EN_CURSO`, `PENDIENTE → COMPLETADA` y `EN_CURSO → COMPLETADA` (`TareaService.java:110-115`).
   - Al completar se guarda `fechaCompletada` (`TareaService.java:117-119`); no crea un `EventoMascota`.

---

## 12. Reglas de negocio en el código

El código está comentado con códigos `HU-`, `RF-`, `RN-`, `ADR-` y `D-`. Sirven para rastrear requisitos.

| Regla | Dónde se ve |
|---|---|
| RN-01 correo único y contraseña ≥ 8 | `UsuarioService.java:252-281` |
| RN-02 roles que puede asignar el Coordinador | `UsuarioService.java:19-20` |
| RN-03 cuenta desactivada no entra | `UsuarioService.java:47-49`, `AccesoInterceptor.java:59-61` |
| RN-04 toda mascota nace `RESCATADA` | `Mascota.java:27`, `EstadoMascota.java:3` |
| RN-07 historial inmutable | `EventoMascota.java:8-9` |
| Solo `APTA` se publica | `Mascota.java:76-78`, `MascotaService.java:179` |
| Ficha adoptada bloqueada | `Mascota.java:71-73` |
| Revisión final antes de entregar | `AdopcionService.java:178`, `MascotaService.java:210` |
| Solo el dueño/Coordinador edita ficha | `Permisos.java:151-153`, `Usuario.java:46-48` |
| Foto 2 MB / 800 px | `MascotaService.java:36`, `foto.js:9-11` |
| Sesión con `HttpSession` (sin Spring Security) | `Sesion.java:6-17` |
| Foto en tabla aparte | `FotoMascota.java:5-8` |
| Credenciales solo por entorno | `application.properties:6-9` |

---

## 13. Cómo agregar cosas (checklist)

### Nueva ruta o pantalla

1. Crea el método en el controlador correspondiente (`controlador/`).
2. Agrega la regla en `config/Permisos.java:79-137`. **Si no la agregas, nadie con sesión puede entrar** (deny by default).
3. Crea la plantilla en `templates/` empezando con:
   ```html
   <head th:replace="~{fragmentos :: cabeza('Título')}"></head>
   ```
4. Si es del personal, agrega el enlace en `fragmentos.html:27-68`.

### Nuevo campo en mascota

1. Agrega la columna en `modelo/Mascota.java:42-63` + getter/setter.
2. Agrega el campo en `servicio/DatosFicha.java:10-21` y en `desde(...)` (24).
3. Léelo/valídelo en `MascotaService.java:502-556`.
4. Agrega el input en `templates/mascota-form.html` (secciones 13/40/55).
5. Muéstralo en `mascota-ficha.html` o en el carrusel (`inicio.html:109-119`).

### Nueva mascota en el carrusel

No hay que tocar el HTML: `AuthController.java:37` pide `destacadas(6)` y la plantilla itera con `th:each` (`inicio.html:96`). El JS asigna las clases solo. Si quieres cambiar el límite, edita `AuthController.java:37`.

### Cambiar colores del tema

- Variables globales: `huellitas.css:2-9`.
- Carrusel: `huellitas.css:620-933`.
- El rosa del carrusel (`#E8688F`) está repetido a propósito en botones y puntos.

---

## 14. Trampas y detalles importantes

1. **Permisos: gana la primera regla.** `Permisos.buscar` recorre en orden (`Permisos.java:140-147`). Si agregas una regla general antes que una específica, la general tapa a la específica.
2. **Ruta no listada = sin acceso con sesión.** Para hacerla pública hay que usar `publica(...)` (`Permisos.java:81`).
3. **El interceptor no reemplaza validaciones de negocio.** Que un Rescatista pueda entrar a `/mascotas/{id}/editar` no significa que pueda editar cualquier ficha: eso se valida en el servicio.
4. **`open-in-view=false`.** No cuentes con lazy loading en la plantilla. Los servicios cargan lo necesario dentro de `@Transactional`; por ejemplo, `foto.getDatos()` se fuerza en `MascotaService.java:277` y `294`.
5. **No hay migraciones formales.** `ddl-auto=update` crea/actualiza columnas, pero no borra ni renombra. Para cambios destructivos hay que hacerlo a mano en la base.
6. **No hay CSRF token.** La cookie usa `SameSite=Lax` (`application.properties:27`). Si en el futuro se agrega Spring Security, hay que activar CSRF y actualizar los formularios.
7. **Caché de estáticos.** `application.properties:22-24` agrega hash a CSS/JS y `cache.period=0`. Si un cambio no aparece, revisa que la ruta usada sea la versionada (`th:href="@{/css/huellitas.css}"`).
8. **Dos fichas distintas de mascota:**
   - Pública: `/adoptar/{id}` (`CatalogoController.java:48`).
   - Interna: `/mascotas/{id}` (`FichaController.java:33`).
9. **Fotos con control de acceso.** No son estáticas; pasan por `/mascotas/{id}/foto`. El personal ve todas y el visitante solo las publicadas (`MascotaService.java:300-310`).
10. **El carrusel depende de las clases CSS.** Si renombras `activa`, `anterior`, `siguiente` u `oculta`, actualiza también `carrusel.js:33-39` y el `th:classappend` de `inicio.html:98`.
11. **Autoplay respeta accesibilidad.** Se desactiva con `prefers-reduced-motion` (`carrusel.js:25` y `96`) y al pasar el mouse o enfocar (`139-156`).
12. **Contraseñas.** Se guardan con BCrypt (`UsuarioService.java:29` y `245`), no en texto plano. No imprimas ni loguees el campo `contrasena`.
13. **Credenciales de BD.** Nunca las pongas en `application.properties` ni en el README; vienen de variables de entorno (`application.properties:6-9`).

---

## 15. Mapa de archivos

```
pom.xml                                      dependencias y versión de Java
README.md                                    resumen funcional y cómo ejecutar
GUIA-CODIGO.md                               esta guía

src/main/resources/application.properties    puerto, BD, fotos, cookies, contacto

src/main/java/com/huellitas/
├── HuellitasApplication.java                arranque + seed
├── config/
│   ├── AccesoInterceptor.java               guardia por petición
│   ├── Permisos.java                        tabla de rutas por rol
│   └── WebConfig.java                       registro del interceptor
├── controlador/
│   ├── AuthController.java                  /, login, logout, registro, menú
│   ├── CatalogoController.java              /adoptar y solicitudes
│   ├── DatosComunes.java                    usuarioActual y contacto globales
│   ├── FichaController.java                 ficha interna y acciones clínicas
│   ├── HistorialController.java             /historial
│   ├── ManejadorErrores.java                403
│   ├── MascotaController.java               CRUD de mascotas y fotos
│   ├── PerfilController.java                /perfil
│   ├── ReporteController.java               /reportes
│   ├── Sesion.java                          utilidad de sesión
│   ├── SolicitudController.java             bandejas de solicitudes
│   ├── TareaController.java                 tareas y cuidados
│   ├── UsuarioController.java               gestión de usuarios
│   └── VeterinariaController.java           pendientes y atenciones
├── modelo/                                  entidades y enums
├── repositorio/                             Spring Data JPA
└── servicio/                                reglas de negocio

src/main/resources/templates/                vistas Thymeleaf
src/main/resources/static/css/huellitas.css  todos los estilos
src/main/resources/static/js/carrusel.js     carrusel del inicio
src/main/resources/static/js/foto.js         validación/reducción de fotos
src/main/resources/static/js/contrasena.js   mostrar/ocultar contraseña
src/main/resources/static/img/               logos, hero, ilustraciones, hogares
```

---

Si algo de esta guía no coincide con el código después de un cambio, busca el nombre del método o la clase: los comentarios del proyecto ya están marcados con `HU-`, `RF-`, `RN-` y `ADR-`, así que también puedes rastrear desde ahí.
