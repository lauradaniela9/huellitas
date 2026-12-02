package com.huellitas.controlador;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.FotoMascota;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.Usuario;
import com.huellitas.servicio.AccesoDenegadoException;
import com.huellitas.servicio.DatosFicha;
import com.huellitas.servicio.MascotaService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// HU-05, HU-06 / RF-07, RF-08. Los permisos por rol están en config/Permisos;
// la regla "el Rescatista solo edita lo suyo" la revisa además el servicio.
@Controller
public class MascotaController {

    private final MascotaService mascotaService;

    public MascotaController(MascotaService mascotaService) {
        this.mascotaService = mascotaService;
    }

    // HU-05 / RF-07: formulario para registrar una mascota (Rescatista y Coordinador)
    @GetMapping("/mascotas/nueva")
    public String formulario(Model model) {
        DatosFicha datos = new DatosFicha();
        datos.setFechaIngreso(LocalDate.now());
        prepararFormulario(model, datos, null);
        return "mascota-form";
    }

    // HU-05 / RF-07: guardar la mascota (queda en estado RESCATADA)
    @PostMapping("/mascotas/nueva")
    public String guardar(@ModelAttribute("f") DatosFicha datos, BindingResult errores,
                          @RequestParam(value = "foto", required = false) MultipartFile foto,
                          HttpSession session, Model model, RedirectAttributes redirect) {
        try {
            if (errores.hasErrors()) {
                throw new IllegalArgumentException("Revisa los datos: la fecha y la edad deben ser válidas");
            }
            Mascota mascota = mascotaService.registrar(datos, foto, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "¡La mascota fue registrada!");
            return "redirect:/mascotas/" + mascota.getId();
        } catch (IllegalArgumentException e) {
            prepararFormulario(model, datos, null);
            model.addAttribute("error", e.getMessage());
            return "mascota-form";
        }
    }

    // editar la ficha (Coordinador: cualquiera; Rescatista: solo las suyas)
    @GetMapping("/mascotas/{id}/editar")
    public String formularioEditar(@PathVariable Long id, HttpSession session, Model model, RedirectAttributes redirect) {
        Usuario usuario = Sesion.actual(session);
        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null) {
            redirect.addFlashAttribute("error", "No se encontró la mascota");
            return "redirect:/mascotas";
        }
        if (!usuario.puedeEditarFicha(mascota)) {
            throw new AccesoDenegadoException("Solo puedes editar las fichas que tú registraste.");
        }
        if (mascota.estaBloqueada()) {
            redirect.addFlashAttribute("error", "La ficha de una mascota adoptada no se puede modificar");
            return "redirect:/mascotas/" + id;
        }
        prepararFormulario(model, DatosFicha.desde(mascota), mascota);
        return "mascota-form";
    }

    @PostMapping("/mascotas/{id}/editar")
    public String editar(@PathVariable Long id, @ModelAttribute("f") DatosFicha datos, BindingResult errores,
                         @RequestParam(value = "foto", required = false) MultipartFile foto,
                         HttpSession session, Model model, RedirectAttributes redirect) {
        Usuario usuario = Sesion.actual(session);
        try {
            if (errores.hasErrors()) {
                throw new IllegalArgumentException("Revisa los datos: la fecha y la edad deben ser válidas");
            }
            mascotaService.editarFicha(id, datos, foto, usuario);
            redirect.addFlashAttribute("exito", "La ficha quedó actualizada.");
            return "redirect:/mascotas/" + id;
        } catch (IllegalArgumentException e) {
            Mascota mascota = mascotaService.buscarPorId(id);
            if (mascota == null) {
                redirect.addFlashAttribute("error", e.getMessage());
                return "redirect:/mascotas";
            }
            if (!usuario.puedeEditarFicha(mascota)) {
                throw new AccesoDenegadoException("Solo puedes editar las fichas que tú registraste.");
            }
            prepararFormulario(model, datos, mascota);
            model.addAttribute("error", e.getMessage());
            return "mascota-form";
        }
    }

    // agregar una foto extra a la galería
    @PostMapping("/mascotas/{id}/fotos")
    public String agregarFoto(@PathVariable Long id, @RequestParam(value = "foto", required = false) MultipartFile foto,
                              HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.agregarFoto(id, foto, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La foto fue agregada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // El Coordinador borra fotos (la principal o las de la galería)
    @PostMapping("/mascotas/{id}/foto/eliminar")
    public String borrarFotoPrincipal(@PathVariable Long id, HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.eliminarFotoPrincipal(id, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La foto principal fue borrada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    @PostMapping("/mascotas/{id}/fotos/{fotoId}/eliminar")
    public String borrarFoto(@PathVariable Long id, @PathVariable Long fotoId, HttpSession session, RedirectAttributes redirect) {
        try {
            mascotaService.eliminarFotoDeGaleria(id, fotoId, Sesion.actual(session));
            redirect.addFlashAttribute("exito", "La foto fue borrada.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    // HU-06 / RF-08 : buscar mascotas por nombre, estado o especie (todo el personal)
    @GetMapping("/mascotas")
    public String buscar(@RequestParam(defaultValue = "") String nombre,
                         @RequestParam(required = false) EstadoMascota estado,
                         @RequestParam(required = false) String especie,
                         Model model) {
        model.addAttribute("mascotas", mascotaService.buscar(nombre, estado, especie));
        model.addAttribute("estados", EstadoMascota.values());
        model.addAttribute("especies", MascotaService.ESPECIES);
        model.addAttribute("nombre", nombre);
        model.addAttribute("estadoElegido", estado);
        model.addAttribute("especieElegida", especie);
        model.addAttribute("titulo", "Mascotas del refugio");
        model.addAttribute("conFiltros", true);
        model.addAttribute("activo", "mascotas");
        return "mascotas";
    }

    // "Mis rescates" (Rescatista): solo las mascotas que él registró
    @GetMapping("/mis-rescates")
    public String misRescates(HttpSession session, Model model) {
        Usuario usuario = Sesion.actual(session);
        model.addAttribute("mascotas", mascotaService.deRescatista(usuario.getId()));
        model.addAttribute("titulo", "Mis rescates");
        model.addAttribute("conFiltros", false);
        model.addAttribute("activo", "mis-rescates");
        return "mascotas";
    }

    // HU-05, HU-06 / RF-07, RF-08: la foto principal. El personal ve todas; los demás solo las de mascotas publicadas.
    @GetMapping("/mascotas/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id, HttpSession session) {
        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null || !mascotaService.puedeVerFotos(mascota, Sesion.actual(session))) {
            return ResponseEntity.notFound().build();
        }
        return responder(mascotaService.obtenerFoto(id));
    }

    // una foto de la galería, con las mismas reglas de visibilidad
    @GetMapping("/mascotas/{id}/fotos/{fotoId}")
    public ResponseEntity<byte[]> fotoDeGaleria(@PathVariable Long id, @PathVariable Long fotoId, HttpSession session) {
        Mascota mascota = mascotaService.buscarPorId(id);
        if (mascota == null || !mascotaService.puedeVerFotos(mascota, Sesion.actual(session))) {
            return ResponseEntity.notFound().build();
        }
        return responder(mascotaService.obtenerFotoDeGaleria(id, fotoId));
    }

    private ResponseEntity<byte[]> responder(FotoMascota foto) {
        if (foto == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipo()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
                .body(foto.getDatos());
    }

    private void prepararFormulario(Model model, DatosFicha datos, Mascota mascota) {
        model.addAttribute("f", datos);
        model.addAttribute("m", mascota);               // null al registrar; la mascota al editar
        model.addAttribute("especies", MascotaService.ESPECIES);
        model.addAttribute("sexos", MascotaService.SEXOS);
        model.addAttribute("tamanos", MascotaService.TAMANOS);
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("activo", "registrar");
    }
}
