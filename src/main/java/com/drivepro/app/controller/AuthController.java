package com.drivepro.app.controller;

import com.drivepro.app.entity.Rol;
import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.EstadoUsuario;
import com.drivepro.app.repository.UsuarioRepository;
import com.drivepro.app.security.DriveProUserDetails;
import com.drivepro.app.security.JwtService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder   passwordEncoder;
    private final JwtService        jwtService;

    public AuthController(UsuarioRepository ur, PasswordEncoder pe, JwtService js) {
        this.usuarioRepository = ur;
        this.passwordEncoder   = pe;
        this.jwtService        = js;
    }

    // ─── GET /login ───────────────────────────────────────────────────────────
    @GetMapping("/login")
    public String loginPage(@RequestParam(required=false) String error,
                            @RequestParam(required=false) String logout,
                            @RequestParam(required=false) String registro,
                            Model model) {
        if (error    != null) model.addAttribute("error", "Correo o contraseña incorrectos.");
        if (logout   != null) model.addAttribute("msg",   "Sesión cerrada correctamente.");
        if (registro != null) model.addAttribute("msg",   "¡Cuenta creada! Ya puedes iniciar sesión.");
        return "auth/login";
    }

    // ─── GET /registro ────────────────────────────────────────────────────────
    @GetMapping("/registro")
    public String registroPage() {
        return "auth/registro";
    }

    // ─── POST /login ──────────────────────────────────────────────────────────
    @PostMapping("/login")
    public String doLogin(@RequestParam String correo,
                          @RequestParam String password,
                          HttpServletResponse response,
                          Model model) {

        var opt = usuarioRepository.findByCorreo(correo.trim().toLowerCase());

        if (opt.isEmpty()) {
            log.warn("Login fallido — correo no encontrado: {}", correo);
            model.addAttribute("error", "Correo o contraseña incorrectos.");
            return "auth/login";
        }

        Usuario u = opt.get();

        if (u.getPasswordHash() == null || u.getPasswordHash().isBlank()) {
            model.addAttribute("error", "Esta cuenta no tiene contraseña configurada. Contacta al administrador.");
            return "auth/login";
        }

        if (!passwordEncoder.matches(password, u.getPasswordHash())) {
            log.warn("Login fallido — contraseña incorrecta: {}", correo);
            model.addAttribute("error", "Correo o contraseña incorrectos.");
            return "auth/login";
        }

        if (!u.getActivo()) {
            model.addAttribute("error", "Tu cuenta está desactivada. Contacta al administrador.");
            return "auth/login";
        }

        String token = jwtService.generateToken(u.getCorreo());
        Cookie cookie = new Cookie("dp_token", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false);
        cookie.setPath("/");
        cookie.setMaxAge(86400);
        response.addCookie(cookie);

        log.info("Login OK: {} [{}]", correo, u.getRol().getNombreRol());
        return "redirect:/dashboard";
    }

    // ─── POST /registro ───────────────────────────────────────────────────────
    @PostMapping("/registro")
    public String doRegistro(@RequestParam String nombre,
                             @RequestParam String apellido,
                             @RequestParam String correo,
                             @RequestParam String password,
                             @RequestParam String password2,
                             @RequestParam(required=false) String telefono,
                             @RequestParam(required=false) String numeroDocumento,
                             Model model) {

        correo = correo.trim().toLowerCase();

        if (!password.equals(password2)) {
            model.addAttribute("regError", "Las contraseñas no coinciden.");
            return "auth/registro";
        }
        if (password.length() < 8) {
            model.addAttribute("regError", "La contraseña debe tener al menos 8 caracteres.");
            return "auth/registro";
        }
        if (usuarioRepository.existsByCorreo(correo)) {
            model.addAttribute("regError", "Ya existe una cuenta con ese correo.");
            return "auth/registro";
        }

        Rol rolAlumno = new Rol();
        rolAlumno.setIdRol(3);

        Usuario nuevo = new Usuario();
        nuevo.setIdUsuario(UUID.randomUUID());
        nuevo.setNombre(nombre.trim());
        nuevo.setApellido(apellido.trim());
        nuevo.setCorreo(correo);
        nuevo.setPasswordHash(passwordEncoder.encode(password));
        nuevo.setNumeroTelefono(telefono);
        nuevo.setNumeroDocumento(numeroDocumento != null ? numeroDocumento : "");
        nuevo.setRol(rolAlumno);
        nuevo.setActivo(true);
        nuevo.setEstadoUsuario(EstadoUsuario.activo);
        usuarioRepository.save(nuevo);

        log.info("Nuevo alumno registrado: {}", correo);
        return "redirect:/login?registro=true";
    }

    // ─── GET /dashboard ───────────────────────────────────────────────────────
    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal DriveProUserDetails user) {
        if (user == null) return "redirect:/login";
        return switch (user.getUsuario().getRol().getIdRol()) {
            case 1  -> "redirect:/admin/dashboard";
            case 2  -> "redirect:/instructor/dashboard";
            default -> "redirect:/alumno/dashboard";
        };
    }

    // ─── GET /logout ──────────────────────────────────────────────────────────
    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        Cookie c = new Cookie("dp_token", "");
        c.setMaxAge(0);
        c.setPath("/");
        response.addCookie(c);
        return "redirect:/login?logout=true";
    }
}
