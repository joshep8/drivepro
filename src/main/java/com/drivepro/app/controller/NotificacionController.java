package com.drivepro.app.controller;

import com.drivepro.app.entity.Notificacion;
import com.drivepro.app.enums.NotifEstado;
import com.drivepro.app.repository.NotificacionRepository;
import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionController {

    private final NotificacionRepository notifRepo;

    public NotificacionController(NotificacionRepository nr) {
        this.notifRepo = nr;
    }

    @GetMapping
    public String listar(@AuthenticationPrincipal DriveProUserDetails auth, Model model) {
        UUID uid = auth.getUsuario().getIdUsuario();
        List<Notificacion> todas = notifRepo.findByUsuarioIdUsuarioOrderByFechaEnvioDesc(uid);
        long noLeidas = notifRepo.countByUsuarioIdUsuarioAndEstadoNotificacion(uid, NotifEstado.no_leida);
        model.addAttribute("notificaciones", todas);
        model.addAttribute("noLeidas", noLeidas);
        model.addAttribute("usuario", auth.getUsuario());
        return "notificaciones/lista";
    }

    @PostMapping("/{id}/leer")
    @ResponseBody
    public ResponseEntity<Void> marcarLeida(@PathVariable UUID id,
                                            @AuthenticationPrincipal DriveProUserDetails auth) {
        notifRepo.findById(id).ifPresent(n -> {
            if (n.getUsuario().getIdUsuario().equals(auth.getUsuario().getIdUsuario())) {
                n.setEstadoNotificacion(NotifEstado.leida);
                notifRepo.save(n);
            }
        });
        return ResponseEntity.ok().build();
    }

    @PostMapping("/leer-todas")
    public String marcarTodasLeidas(@AuthenticationPrincipal DriveProUserDetails auth) {
        UUID uid = auth.getUsuario().getIdUsuario();
        notifRepo.findByUsuarioIdUsuarioOrderByFechaEnvioDesc(uid).forEach(n -> {
            if (n.getEstadoNotificacion() == NotifEstado.no_leida) {
                n.setEstadoNotificacion(NotifEstado.leida);
                notifRepo.save(n);
            }
        });
        return "redirect:/notificaciones";
    }
}
