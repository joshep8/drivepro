package com.drivepro.app.controller;

import com.drivepro.app.entity.Cita;
import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.BookingStatus;
import com.drivepro.app.repository.*;
import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/alumno")
public class AlumnoDashboardController {

    private final CitaRepository          citaRepo;
    private final ProgresoPaqueteRepository progresoRepo;
    private final DocumentoAlumnoRepository docRepo;
    private final NotificacionRepository   notifRepo;
    private final AsistenciaRepository     asistenciaRepo;

    public AlumnoDashboardController(CitaRepository cr, ProgresoPaqueteRepository pr,
                                     DocumentoAlumnoRepository dr, NotificacionRepository nr,
                                     AsistenciaRepository ar) {
        this.citaRepo    = cr;
        this.progresoRepo = pr;
        this.docRepo     = dr;
        this.notifRepo   = nr;
        this.asistenciaRepo = ar;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal DriveProUserDetails auth, Model model) {
        Usuario u = auth.getUsuario();
        var citas     = citaRepo.findByAlumnoIdUsuarioOrderByFechaHoraInicioDesc(u.getIdUsuario());
        var progreso  = progresoRepo.findByUsuarioIdUsuario(u.getIdUsuario());
        var docs      = docRepo.findByUsuarioIdUsuario(u.getIdUsuario());
        long notifs   = notifRepo.countByUsuarioIdUsuarioAndEstadoNotificacion(
                            u.getIdUsuario(), com.drivepro.app.enums.NotifEstado.no_leida);

        // Clases sueltas activas (pendiente o confirmada, sin paquete)
        // Se muestran en Mi Progreso ANTES de que se consuma la hora
        List<Cita> clasesSueltasActivas = citas.stream()
            .filter(c -> c.getProgreso() == null)
            .filter(c -> c.getEstadoCita() == BookingStatus.pendiente
                      || c.getEstadoCita() == BookingStatus.confirmada)
            .toList();

        java.util.Set<java.util.UUID> faltas = asistenciaRepo.findIdCitasFaltadasByAlumno(u.getIdUsuario());

        model.addAttribute("usuario",   u);
        model.addAttribute("citas",     citas);
        model.addAttribute("progreso",  progreso);
        model.addAttribute("clasesSueltasActivas", clasesSueltasActivas);
        model.addAttribute("documentos", docs);
        model.addAttribute("notifCount", notifs);
        model.addAttribute("faltas",    faltas);
        model.addAttribute("stats", Map.of(
            "total",       citas.size(),
            "confirmadas", citas.stream().filter(c -> c.getEstadoCita() == BookingStatus.confirmada).count(),
            "pendientes",  citas.stream().filter(c -> c.getEstadoCita() == BookingStatus.pendiente).count(),
            "completadas", citas.stream().filter(c -> c.getEstadoCita() == BookingStatus.completada).count()
        ));
        return "alumno/dashboard";
    }
}
