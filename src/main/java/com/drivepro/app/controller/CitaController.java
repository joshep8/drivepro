package com.drivepro.app.controller;

import com.drivepro.app.entity.Cita;
import com.drivepro.app.repository.CitaRepository;
import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Controller
@RequestMapping("/citas")
public class CitaController {

    private final CitaRepository citaRepo;

    public CitaController(CitaRepository cr) {
        this.citaRepo = cr;
    }

    @GetMapping("/nueva")
    public String nuevaCita(@AuthenticationPrincipal DriveProUserDetails auth,
                            @RequestParam(required = false) String progresoId,
                            @RequestParam(required = false) String licencia,
                            Model model) {
        // Pasar datos del alumno autenticado al wizard para saltar el Step 4
        if (auth != null) {
            model.addAttribute("alumnoNombre",    auth.getUsuario().getNombre());
            model.addAttribute("alumnoApellido",  auth.getUsuario().getApellido());
            model.addAttribute("alumnoDni",       auth.getUsuario().getNumeroDocumento());
            model.addAttribute("alumnoCorreo",    auth.getUsuario().getCorreo());
            model.addAttribute("alumnoTelefono",  auth.getUsuario().getNumeroTelefono());
            model.addAttribute("autenticado",     true);
        } else {
            model.addAttribute("autenticado", false);
        }
        // Pre-selección desde botón "Reservar siguiente clase" del paquete
        model.addAttribute("preProgresoId", progresoId != null ? progresoId : "");
        model.addAttribute("preLicencia",   licencia   != null ? licencia   : "");
        return "citas/nueva";
    }

    /**
     * Página de confirmación — carga la cita con JOIN FETCH
     * para evitar LazyInitializationException en Thymeleaf.
     */
    @GetMapping("/confirmacion/{idCita}")
    public String confirmacion(@PathVariable UUID idCita,
                               @RequestParam(defaultValue = "reserva") String status,
                               Model model) {
        citaRepo.findByIdWithRelations(idCita).ifPresent(cita -> {
            model.addAttribute("cita", cita);
            // Si tiene compra, cargar el progreso
            if (cita.getCompra() != null && cita.getProgreso() != null) {
                model.addAttribute("progreso", cita.getProgreso());
            }
        });
        model.addAttribute("successType", status);
        return "citas/confirmacion";
    }
}
