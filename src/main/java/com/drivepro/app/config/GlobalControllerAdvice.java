package com.drivepro.app.config;

import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.Year;

/**
 * Inyecta variables globales a TODOS los templates Thymeleaf.
 * Evita tener que pasar currentYear, usuario, etc. en cada controller.
 */
@ControllerAdvice
public class GlobalControllerAdvice {

    /** Año actual — usado en el footer */
    @ModelAttribute("currentYear")
    public int currentYear() {
        return Year.now().getValue();
    }

    /** Usuario autenticado disponible en todos los templates como ${authUser} */
    @ModelAttribute("authUser")
    public DriveProUserDetails authUser(
            @AuthenticationPrincipal DriveProUserDetails user) {
        return user;
    }
}
