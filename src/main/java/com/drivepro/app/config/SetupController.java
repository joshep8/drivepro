package com.drivepro.app.config;

import com.drivepro.app.entity.Rol;
import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.EstadoUsuario;
import com.drivepro.app.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Ruta /setup — solo disponible si no hay admin con password.
 * Permite crear el primer administrador del sistema.
 * Una vez que existe un admin con password, redirige al login.
 */
@Controller
@RequestMapping("/setup")
public class SetupController {

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder   passwordEncoder;

    public SetupController(UsuarioRepository ur, PasswordEncoder pe) {
        this.usuarioRepo     = ur;
        this.passwordEncoder = pe;
    }

    private boolean setupNecesario() {
        return usuarioRepo.findByCorreo("admin@drivepro.pe")
            .map(u -> u.getPasswordHash() == null || u.getPasswordHash().isBlank())
            .orElse(true);
    }

    @GetMapping
    public String setupPage(Model model) {
        if (!setupNecesario()) return "redirect:/login";
        model.addAttribute("step", "form");
        return "setup";
    }

    @PostMapping
    public String doSetup(@RequestParam String password,
                          @RequestParam String password2,
                          Model model) {
        if (!setupNecesario()) return "redirect:/login";

        if (!password.equals(password2)) {
            model.addAttribute("error", "Las contraseñas no coinciden.");
            return "setup";
        }
        if (password.length() < 8) {
            model.addAttribute("error", "La contraseña debe tener mínimo 8 caracteres.");
            return "setup";
        }

        // Actualizar o crear admin
        Usuario admin = usuarioRepo.findByCorreo("admin@drivepro.pe").orElseGet(() -> {
            Rol rol = new Rol(); rol.setIdRol(1);
            Usuario u = new Usuario();
            u.setIdUsuario(UUID.randomUUID());
            u.setNombre("Administrador");
            u.setApellido("DrivePro");
            u.setCorreo("admin@drivepro.pe");
            u.setNumeroDocumento("00000000");
            u.setRol(rol);
            u.setActivo(true);
            u.setEstadoUsuario(EstadoUsuario.activo);
            return u;
        });

        admin.setPasswordHash(passwordEncoder.encode(password));
        usuarioRepo.save(admin);

        model.addAttribute("step", "done");
        return "setup";
    }
}
