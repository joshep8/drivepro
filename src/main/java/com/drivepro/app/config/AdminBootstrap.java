package com.drivepro.app.config;

import com.drivepro.app.entity.Rol;
import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.EstadoUsuario;
import com.drivepro.app.repository.RolRepository;
import com.drivepro.app.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final String ADMIN_EMAIL = "admin00@gmail.com";
    private static final String ADMIN_PASSWORD = "admin123";

    private final UsuarioRepository usuarioRepo;
    private final RolRepository    rolRepo;
    private final PasswordEncoder  passwordEncoder;

    public AdminBootstrap(UsuarioRepository ur, RolRepository rr, PasswordEncoder pe) {
        this.usuarioRepo = ur;
        this.rolRepo = rr;
        this.passwordEncoder = pe;
    }

    @Override
    public void run(ApplicationArguments args) {
        Rol adminRole = rolRepo.findById(1).orElseGet(() -> {
            Rol r = new Rol();
            r.setIdRol(1);
            r.setNombreRol("administrador");
            return rolRepo.save(r);
        });

        createOrUpdateAdmin(ADMIN_EMAIL, ADMIN_PASSWORD, adminRole);
    }

    private void createOrUpdateAdmin(String email, String rawPassword, Rol adminRole) {
        Usuario admin = usuarioRepo.findByCorreo(email).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setIdUsuario(UUID.randomUUID());
            u.setNombre("Administrador");
            u.setApellido("DrivePro");
            u.setCorreo(email);
            u.setNumeroDocumento("00000000");
            u.setActivo(true);
            u.setEstadoUsuario(EstadoUsuario.activo);
            u.setRol(adminRole);
            return u;
        });

        admin.setRol(adminRole);
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        usuarioRepo.save(admin);
    }
}
