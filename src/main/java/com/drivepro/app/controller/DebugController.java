package com.drivepro.app.controller;

import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/debug")
public class DebugController {

    @GetMapping("/whoami")
    public ResponseEntity<String> whoami(@AuthenticationPrincipal DriveProUserDetails user) {
        if (user == null) return ResponseEntity.status(401).body("no-authenticated");
        String role = user.getUsuario().getRol() != null ? user.getUsuario().getRol().getNombreRol() : "(sin-rol)";
        return ResponseEntity.ok("USER:" + user.getUsername() + " ROLE:" + role + " ID:" + user.getId());
    }
}
