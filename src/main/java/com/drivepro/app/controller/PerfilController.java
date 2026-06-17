package com.drivepro.app.controller;

import com.drivepro.app.entity.Usuario;
import com.drivepro.app.repository.UsuarioRepository;
import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private final UsuarioRepository usuarioRepo;

    public PerfilController(UsuarioRepository ur) {
        this.usuarioRepo = ur;
    }

    @GetMapping
    public String perfil(@AuthenticationPrincipal DriveProUserDetails auth, Model model) {
        model.addAttribute("usuario", auth.getUsuario());
        return "alumno/perfil";
    }

    @PostMapping
    public String guardar(@AuthenticationPrincipal DriveProUserDetails auth,
                          @RequestParam String nombre,
                          @RequestParam String apellido,
                          @RequestParam(required=false) String telefono,
                          @RequestParam(required=false) String numeroDocumento,
                          RedirectAttributes ra) {

        Usuario u = auth.getUsuario();
        u.setNombre(nombre.trim());
        u.setApellido(apellido.trim());
        if (telefono != null)        u.setNumeroTelefono(telefono.trim());
        if (numeroDocumento != null) u.setNumeroDocumento(numeroDocumento.trim());
        usuarioRepo.save(u);

        ra.addFlashAttribute("msg", "Perfil actualizado correctamente.");
        return "redirect:/perfil";
    }
}
