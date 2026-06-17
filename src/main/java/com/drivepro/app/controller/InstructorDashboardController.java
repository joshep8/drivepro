package com.drivepro.app.controller;

import com.drivepro.app.entity.*;
import com.drivepro.app.enums.BookingStatus;
import com.drivepro.app.enums.NotifEstado;
import com.drivepro.app.repository.*;
import com.drivepro.app.security.DriveProUserDetails;
import com.drivepro.app.service.AsistenciaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.drivepro.app.util.HoraPeru;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/instructor")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','INSTRUCTOR')")
public class InstructorDashboardController {

    private static final Logger log = LoggerFactory.getLogger(InstructorDashboardController.class);

    private final CitaRepository         citaRepo;
    private final AsistenciaRepository   asistenciaRepo;
    private final NotificacionRepository notifRepo;
    private final AsistenciaService      asistenciaService;

    public InstructorDashboardController(CitaRepository cr, AsistenciaRepository ar,
                                         NotificacionRepository nr, AsistenciaService as) {
        this.citaRepo          = cr;
        this.asistenciaRepo    = ar;
        this.notifRepo         = nr;
        this.asistenciaService = as;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal DriveProUserDetails auth,
                            @RequestParam(required = false)
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                            Model model) {

        Usuario u = auth.getUsuario();

        // Si no se pasa fecha, usar hoy en la zona de Perú
        LocalDate fechaFiltro = (fecha != null) ? fecha : LocalDate.now(HoraPeru.ZONE);
        ZoneOffset peru = HoraPeru.OFFSET;
        OffsetDateTime inicioDia = fechaFiltro.atStartOfDay().atOffset(peru);
        OffsetDateTime finDia    = inicioDia.plusDays(1);

        // Todas las citas del instructor (historial completo)
        var todasCitas = citaRepo.findByProfesorIdUsuarioOrderByFechaHoraInicioDesc(u.getIdUsuario());

        // Citas del día filtrado con relaciones cargadas
        var citasDelDia = citaRepo.findCitasDelDia(inicioDia, finDia).stream()
            .filter(c -> c.getProfesor().getIdUsuario().equals(u.getIdUsuario()))
            .filter(c -> c.getEstadoCita() == BookingStatus.confirmada
                      || c.getEstadoCita() == BookingStatus.pendiente)
            .toList();

        // IDs de citas con asistencia ya registrada
        Set<UUID> conAsistencia = citasDelDia.stream()
            .filter(c -> asistenciaRepo.existsByCitaIdCita(c.getIdCita()))
            .map(Cita::getIdCita)
            .collect(Collectors.toSet());

        long notifs = notifRepo.countByUsuarioIdUsuarioAndEstadoNotificacion(
            u.getIdUsuario(), NotifEstado.no_leida);

        String ahora = OffsetDateTime.now().toString();

        model.addAttribute("usuario",             u);
        model.addAttribute("citas",               todasCitas);
        model.addAttribute("citasHoy",            citasDelDia);
        model.addAttribute("citasConAsistencia",  conAsistencia);
        model.addAttribute("fechaFiltro",         fechaFiltro);
        model.addAttribute("notifCount",          notifs);
        model.addAttribute("stats", Map.of(
            "total",       todasCitas.size(),
            "proximas",    todasCitas.stream().filter(c ->
                c.getFechaHoraInicio().toString().compareTo(ahora) >= 0 &&
                (c.getEstadoCita() == BookingStatus.confirmada ||
                 c.getEstadoCita() == BookingStatus.pendiente)).count(),
            "confirmadas", todasCitas.stream().filter(c -> c.getEstadoCita() == BookingStatus.confirmada).count(),
            "completadas", todasCitas.stream().filter(c -> c.getEstadoCita() == BookingStatus.completada).count()
        ));
        return "instructor/dashboard";
    }

    @PostMapping("/asistencia/{idCita}")
    public String registrarAsistencia(
            @PathVariable UUID idCita,
            @RequestParam boolean presente,
            @RequestParam(required = false, defaultValue = "") String observaciones,
            @RequestParam(required = false) String fechaFiltro,
            @AuthenticationPrincipal DriveProUserDetails auth,
            RedirectAttributes redirectAttrs) {
        try {
            asistenciaService.registrar(idCita, presente, observaciones, auth.getUsuario());
            redirectAttrs.addFlashAttribute("msg",
                presente ? "✅ Asistencia registrada. Hora consumida."
                         : "📋 Falta registrada. No se consumió hora.");
        } catch (IllegalStateException e) {
            redirectAttrs.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Error asistencia {}: {}", idCita, e.getMessage());
            redirectAttrs.addFlashAttribute("error", "Error al registrar la asistencia.");
        }
        // Volver al mismo día filtrado
        String redirect = "redirect:/instructor/dashboard";
        if (fechaFiltro != null && !fechaFiltro.isBlank())
            redirect += "?fecha=" + fechaFiltro;
        return redirect;
    }
}
