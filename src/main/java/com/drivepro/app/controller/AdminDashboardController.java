package com.drivepro.app.controller;

import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.*;
import com.drivepro.app.repository.*;
import com.drivepro.app.security.DriveProUserDetails;
import com.drivepro.app.service.NotificacionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AdminDashboardController {

    private final UsuarioRepository         usuarioRepo;
    private final CitaRepository            citaRepo;
    private final CompraRepository          compraRepo;
    private final VehiculoRepository        vehiculoRepo;
    private final DocumentoAlumnoRepository docRepo;
    private final NotificacionService       notifService;

    public AdminDashboardController(UsuarioRepository ur, CitaRepository cr,
                                    CompraRepository cmr, VehiculoRepository vr,
                                    DocumentoAlumnoRepository dr, NotificacionService ns) {
        this.usuarioRepo = ur; this.citaRepo    = cr;
        this.compraRepo  = cmr; this.vehiculoRepo = vr;
        this.docRepo     = dr; this.notifService  = ns;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal DriveProUserDetails auth, Model model) {
        Usuario u = auth.getUsuario();

        var instructores   = usuarioRepo.findAllInstructoresActivos();
        var todosInstr     = usuarioRepo.findByRolIdRolAndActivo(2, true);
        // findAllWithRelations() carga tipoLicencia, alumno, profesor en una sola query
        var todasCitas     = citaRepo.findAllWithRelations();
        var compras        = compraRepo.findAllWithRelations();
        // findAllWithRelations() carga tipoLicencia y profesor del vehículo
        var vehiculos      = vehiculoRepo.findAllWithRelations();
        var docsPendientes = docRepo.findByEstadoValidacionWithUsuario(DocumentoEstado.pendiente);

long confirmadasOCompletadas = todasCitas.stream()
    .filter(c -> c.getEstadoCita() == BookingStatus.confirmada 
              || c.getEstadoCita() == BookingStatus.completada)
    .count();

BigDecimal ingresos = todasCitas.stream()
    .filter(c -> c.getEstadoCita() == BookingStatus.confirmada 
              || c.getEstadoCita() == BookingStatus.completada)
    .map(c -> c.getPrecio() != null ? c.getPrecio() : BigDecimal.ZERO)
    .reduce(BigDecimal.ZERO, BigDecimal::add);


        model.addAttribute("usuario",              u);
        model.addAttribute("instructores",         instructores);
        model.addAttribute("vehiculos",            vehiculos);
        model.addAttribute("todasCitas",           todasCitas);
        model.addAttribute("compras",              compras);
        model.addAttribute("documentosPendientes", docsPendientes);
        model.addAttribute("stats", Map.of(
            "instructoresActivos", instructores.size(),
            "instructoresTotal",   todosInstr.size(),
            "reservasTotal",       todasCitas.size(),
            "reservasConfirmadas", confirmadasOCompletadas,
            "ingresos",            ingresos
        ));
        return "admin/dashboard";
    }

    @GetMapping("/reservas")
    public String reservas(Model model, @AuthenticationPrincipal DriveProUserDetails auth) {
        model.addAttribute("usuario", auth.getUsuario());
        model.addAttribute("citas", citaRepo.findAllWithRelations());
        return "admin/reservas";
    }

    @GetMapping("/pagos")
    public String pagos(Model model, @AuthenticationPrincipal DriveProUserDetails auth) {
        model.addAttribute("usuario", auth.getUsuario());
        model.addAttribute("compras", compraRepo.findAllWithRelations());
        return "admin/pagos";
    }

    @GetMapping("/alumnos")
    public String alumnos(Model model, @AuthenticationPrincipal DriveProUserDetails auth) {
        model.addAttribute("usuario", auth.getUsuario());
        model.addAttribute("alumnos", usuarioRepo.findByRolIdRolAndActivo(3, true));
        return "admin/alumnos";
    }

    @PostMapping("/documentos/{id}/aprobar")
    public String aprobarDoc(@PathVariable UUID id,
                             @AuthenticationPrincipal DriveProUserDetails auth) {
        docRepo.findById(id).ifPresent(doc -> {
            doc.setEstadoValidacion(DocumentoEstado.aprobado);
            doc.setValidadoPor(auth.getUsuario());
            doc.setValidadoAt(OffsetDateTime.now());
            docRepo.save(doc);
            notifService.documentoValidado(doc);
        });
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/documentos/{id}/rechazar")
    public String rechazarDoc(@PathVariable UUID id,
                              @AuthenticationPrincipal DriveProUserDetails auth) {
        docRepo.findById(id).ifPresent(doc -> {
            doc.setEstadoValidacion(DocumentoEstado.rechazado);
            doc.setValidadoPor(auth.getUsuario());
            doc.setValidadoAt(OffsetDateTime.now());
            docRepo.save(doc);
            notifService.documentoValidado(doc);
        });
        return "redirect:/admin/dashboard";
    }
}
