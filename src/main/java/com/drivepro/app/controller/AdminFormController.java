package com.drivepro.app.controller;

import com.drivepro.app.entity.*;
import com.drivepro.app.enums.*;
import com.drivepro.app.repository.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AdminFormController {

    private final UsuarioRepository      usuarioRepo;
    private final VehiculoRepository     vehiculoRepo;
    private final TipoLicenciaRepository licenciaRepo;
    private final PasswordEncoder        passwordEncoder;

    public AdminFormController(UsuarioRepository ur, VehiculoRepository vr,
                               TipoLicenciaRepository lr, PasswordEncoder pe) {
        this.usuarioRepo = ur; this.vehiculoRepo = vr;
        this.licenciaRepo = lr; this.passwordEncoder = pe;
    }

    // ───────────────────────────── INSTRUCTORES ─────────────────────────────

    @GetMapping("/instructores/nuevo")
    public String nuevoInstructor(Model model) {
        model.addAttribute("instructor", null);
        return "admin/instructor-form";
    }

    @GetMapping("/instructores/{id}")
    public String editarInstructor(@PathVariable UUID id, Model model) {
        model.addAttribute("instructor", usuarioRepo.findById(id).orElse(null));
        return "admin/instructor-form";
    }

    @PostMapping("/instructores/guardar")
    public String guardarInstructor(
            @RequestParam(required = false) UUID   idUsuario,
            @RequestParam String nombre,
            @RequestParam String apellido,
            @RequestParam String correo,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String dni,
            @RequestParam(required = false) String password,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) String[] licencias,
            @RequestParam(required = false) String activo,
            Model model) {

        correo = correo.trim().toLowerCase();

        if (idUsuario == null && usuarioRepo.existsByCorreo(correo)) {
            model.addAttribute("error", "Ya existe un usuario con ese correo.");
            model.addAttribute("instructor", null);
            return "admin/instructor-form";
        }

        Rol rolInstructor = new Rol();
        rolInstructor.setIdRol(2);

        Usuario u = idUsuario != null
                ? usuarioRepo.findById(idUsuario).orElse(new Usuario())
                : new Usuario();

        if (u.getIdUsuario() == null) u.setIdUsuario(UUID.randomUUID());
        u.setNombre(nombre.trim());
        u.setApellido(apellido.trim());
        u.setCorreo(correo);
        u.setNumeroTelefono(telefono);
        u.setNumeroDocumento(dni != null ? dni : "");
        u.setBio(bio);
        u.setRol(rolInstructor);
        u.setActivo("true".equals(activo));
        u.setEstadoUsuario(EstadoUsuario.activo);

        if (password != null && !password.isBlank())
            u.setPasswordHash(passwordEncoder.encode(password));

        // Licencias: el form envía "A-I","A-IIa" — guardar como texto separado por coma
        if (licencias != null && licencias.length > 0) {
            u.setLicenciasTexto(String.join(",", licencias));
        } else {
            u.setLicenciasTexto("");
        }

        usuarioRepo.save(u);
        return "redirect:/admin/dashboard";
    }

    // ───────────────────────────── VEHÍCULOS ────────────────────────────────

    @GetMapping("/vehiculos/nuevo")
    public String nuevoVehiculo(Model model) {
        model.addAttribute("vehiculo",     null);
        model.addAttribute("licencias",    licenciaRepo.findAll());
        model.addAttribute("instructores", usuarioRepo.findAllInstructoresActivos());
        return "admin/vehiculo-form";
    }

    @GetMapping("/vehiculos/{id}")
    public String editarVehiculo(@PathVariable UUID id, Model model) {
        model.addAttribute("vehiculo",     vehiculoRepo.findById(id).orElse(null));
        model.addAttribute("licencias",    licenciaRepo.findAll());
        model.addAttribute("instructores", usuarioRepo.findAllInstructoresActivos());
        return "admin/vehiculo-form";
    }

    @PostMapping("/vehiculos/guardar")
    public String guardarVehiculo(
            @RequestParam(required = false) UUID    idVehiculo,
            @RequestParam String  marca,
            @RequestParam String  modelo,
            @RequestParam String  placa,
            @RequestParam(required = false) String  color,
            @RequestParam(required = false) Integer anio,
            @RequestParam Integer idTipoLicencia,
            @RequestParam(required = false) UUID    idProfesor,
            @RequestParam String  estado) {

        Vehiculo v = idVehiculo != null
                ? vehiculoRepo.findById(idVehiculo).orElse(new Vehiculo())
                : new Vehiculo();

        if (v.getIdVehiculo() == null) v.setIdVehiculo(UUID.randomUUID());
        v.setMarca(marca.trim());
        v.setModelo(modelo.trim());
        v.setPlaca(placa.trim().toUpperCase());
        v.setColor(color);
        v.setAnioFabricacion(anio);
        v.setEstado(VehiculoEstado.valueOf(estado));
        v.setTipoLicencia(licenciaRepo.findById(idTipoLicencia).orElseThrow());
        v.setProfesor(idProfesor != null
                ? usuarioRepo.findById(idProfesor).orElse(null)
                : null);

        vehiculoRepo.save(v);
        return "redirect:/admin/dashboard";
    }
}
