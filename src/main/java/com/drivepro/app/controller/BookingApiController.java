package com.drivepro.app.controller;

import com.drivepro.app.entity.*;
import com.drivepro.app.enums.*;
import com.drivepro.app.repository.*;
import com.drivepro.app.security.DriveProUserDetails;
import com.drivepro.app.service.AsistenciaService;
import com.drivepro.app.service.DniService;
import com.drivepro.app.service.NotificacionService;
import com.drivepro.app.util.HoraPeru;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api")
public class BookingApiController {

    private final UsuarioRepository         usuarioRepo;
    private final VehiculoRepository        vehiculoRepo;
    private final TipoLicenciaRepository    licenciaRepo;
    private final CitaRepository            citaRepo;
    private final CompraRepository          compraRepo;
    private final ProgresoPaqueteRepository progresoRepo;
    private final PaqueteRepository         paqueteRepo;
    private final AsistenciaService         asistenciaService;
    private final DniService                dniService;
    private final NotificacionService       notifService;

    public BookingApiController(UsuarioRepository ur, VehiculoRepository vr,
                                TipoLicenciaRepository lr, CitaRepository cr,
                                CompraRepository cmr, ProgresoPaqueteRepository pr,
                                PaqueteRepository pkr, AsistenciaService as,
                                DniService ds, NotificacionService ns) {
        this.usuarioRepo       = ur;  this.vehiculoRepo  = vr;
        this.licenciaRepo      = lr;  this.citaRepo      = cr;
        this.compraRepo        = cmr; this.progresoRepo  = pr;
        this.paqueteRepo       = pkr; this.asistenciaService = as;
        this.dniService        = ds;  this.notifService  = ns;
    }

    // ─────────────────────────────── /api/instructores
    @GetMapping("/instructores")
    public List<Map<String,Object>> instructores(@RequestParam String licencia) {
        return usuarioRepo.findAllInstructoresActivos().stream()
            .map(u -> {
                Map<String,Object> m = new LinkedHashMap<>();
                m.put("id",        u.getIdUsuario());
                m.put("nombre",    u.getNombre());
                m.put("apellido",  u.getApellido());
                m.put("bio",       u.getBio());
                m.put("licencias", u.getLicenciasTexto() != null
                    ? Arrays.asList(u.getLicenciasTexto().split(",")) : List.of());
                return m;
            }).toList();
    }

    // ─────────────────────────────── /api/vehiculos
    @GetMapping("/vehiculos")
    public List<Map<String,Object>> vehiculos(@RequestParam UUID instructorId,
                                               @RequestParam String licencia) {
        return vehiculoRepo.findActivosByProfesor(instructorId)
            .stream()
            .map(v -> {
                Map<String,Object> m = new LinkedHashMap<>();
                m.put("id",       v.getIdVehiculo());
                m.put("marca",    v.getMarca());
                m.put("modelo",   v.getModelo());
                m.put("placa",    v.getPlaca());
                m.put("color",    v.getColor());
                m.put("anio",     v.getAnioFabricacion());
                m.put("licencia", v.getTipoLicencia().getCodigo().getDbValue());
                return m;
            }).toList();
    }

    // ─────────────────────────────── /api/slots
    @GetMapping("/slots")
    public List<String> slots(@RequestParam UUID instructorId,
                               @RequestParam String fecha) {
        ZoneId peru = HoraPeru.ZONE;
        OffsetDateTime desde = LocalDate.parse(fecha).atStartOfDay(peru).toOffsetDateTime();
        OffsetDateTime hasta = desde.plusDays(1);
        return citaRepo.findSlotsOcupadosProfesor(instructorId, desde, hasta)
            .stream()
            .flatMap(c -> {
                int startH = c.getFechaHoraInicio().atZoneSameInstant(peru).getHour();
                int endH   = c.getFechaHoraFin().atZoneSameInstant(peru).getHour();
                List<String> s = new ArrayList<>();
                for (int h = startH; h < endH; h++)
                    s.add(String.format("%02d:00:00", h));
                return s.stream();
            })
            .distinct().toList();
    }

    // ─────────────────────────────── /api/dni/{dni}
    @GetMapping("/dni/{dni}")
    public Map<String,Object> dni(@PathVariable String dni) {
        if (dni == null || !dni.matches("^\\d{8}$"))
            return Map.of("success", false, "error", "DNI debe tener 8 dígitos");

        var local = usuarioRepo.findAll().stream()
            .filter(u -> dni.equals(u.getNumeroDocumento()))
            .findFirst();
        if (local.isPresent()) {
            Usuario u = local.get();
            String[] p = u.getApellido().split(" ", 2);
            return Map.of(
                "success",          true,
                "dni",              dni,
                "nombres",          u.getNombre(),
                "apellidos",        u.getApellido(),
                "apellido_paterno", p.length > 0 ? p[0] : u.getApellido(),
                "apellido_materno", p.length > 1 ? p[1] : ""
            );
        }
        return dniService.consultar(dni);
    }

    // ─────────────────────────────── POST /api/citas
    @PostMapping("/citas")
    public ResponseEntity<Map<String,Object>> crearCita(
            @RequestBody Map<String,Object> body,
            @AuthenticationPrincipal DriveProUserDetails auth) {
        try {
            String licCodigo     = (String) body.get("licencia");
            String idInstr       = (String) body.get("idInstructor");
            String idVeh         = (String) body.get("idVehiculo");
            String fecha         = (String) body.get("fecha");
            String hora          = (String) body.get("hora");
            int    horasCita     = body.get("horas") != null
                                    ? ((Number) body.get("horas")).intValue() : 1;
            String paquete       = (String) body.getOrDefault("paquete", "suelto");
            double monto         = body.get("monto") != null
                                    ? ((Number) body.get("monto")).doubleValue() : 0;
            String codigoOp      = body.get("codigoOp") != null
                                    ? body.get("codigoOp").toString()
                                    : "YP" + System.currentTimeMillis();
            String progresoIdStr = body.get("progresoId") != null
                                    ? body.get("progresoId").toString() : null;

            // ── Resolver alumno ────────────────────────────────────────────────
            Usuario alumno;
            if (auth != null) {
                alumno = auth.getUsuario();
            } else {
                String correo = ((String) body.getOrDefault("correo", "")).trim().toLowerCase();
                alumno = usuarioRepo.findByCorreo(correo).orElseGet(() -> {
                    Rol rol = new Rol(); rol.setIdRol(3);
                    Usuario u = new Usuario();
                    u.setIdUsuario(UUID.randomUUID());
                    u.setNombre((String) body.getOrDefault("nombres", ""));
                    u.setApellido((String) body.getOrDefault("apellidos", ""));
                    u.setCorreo(correo);
                    u.setNumeroDocumento((String) body.getOrDefault("dni", ""));
                    u.setNumeroTelefono((String) body.getOrDefault("telefono", ""));
                    u.setRol(rol); u.setActivo(true);
                    u.setEstadoUsuario(EstadoUsuario.activo);
                    return usuarioRepo.save(u);
                });
            }

            // ── Instructor y vehículo ──────────────────────────────────────────
            Usuario instructor = usuarioRepo.findById(UUID.fromString(idInstr))
                .orElseThrow(() -> new IllegalArgumentException("Instructor no encontrado"));
            Vehiculo vehiculo = (idVeh != null && !idVeh.isBlank())
                ? vehiculoRepo.findById(UUID.fromString(idVeh)).orElse(null) : null;

            // ── Fecha/hora Lima (UTC-5) ────────────────────────────────────────
            ZoneId peru = HoraPeru.ZONE;
            OffsetDateTime inicio = LocalDate.parse(fecha)
                .atTime(LocalTime.parse(hora, DateTimeFormatter.ofPattern("HH:mm:ss")))
                .atZone(peru)
                .toOffsetDateTime();
            OffsetDateTime fin = inicio.plusHours(horasCita);

            // ── Compra y progreso según el flujo ──────────────────────────────
            Compra          compra = null;
            ProgresoPaquete prog   = null;
            TipoLicencia    tipoLic;

            boolean esProgresoExistente = "__progreso__".equals(paquete)
                && progresoIdStr != null && !progresoIdStr.isBlank();

            if (esProgresoExistente) {
                // ── CASO A: Clase dentro de paquete ya pagado ─────────────────
                // No se crea nueva compra. Se reutiliza el progreso existente.
                UUID progresoUUID = UUID.fromString(progresoIdStr);
                prog = progresoRepo.findByIdWithRelations(progresoUUID)
                    .orElseThrow(() -> new IllegalArgumentException(
                        "Progreso de paquete no encontrado: " + progresoIdStr));

                compra  = prog.getCompra();
                tipoLic = prog.getPaquete().getTipoLicencia();

                if (prog.getHorasRestantes() < horasCita) {
                    return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "No quedan suficientes horas en tu paquete. Horas restantes: "
                                   + prog.getHorasRestantes()));
                }

            } else {
                // ── Resolver tipoLicencia por código ──────────────────────────
                // Buscar por código en lugar de ID hardcodeado
                tipoLic = licenciaRepo.findAll().stream()
                    .filter(tl -> tl.getCodigo().getDbValue().equals(licCodigo))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                        "Tipo de licencia no encontrado: " + licCodigo));

                if ("suelto".equals(paquete)) {
                    // ── CASO B: Clase suelta ───────────────────────────────────
                    Paquete pkg = paqueteRepo.findAll().stream()
                        .filter(p -> p.getTier() == PackageTier.suelto
                                  && p.getTipoLicencia().getIdTipoLicencia()
                                     .equals(tipoLic.getIdTipoLicencia())
                                  && p.getEstado())
                        .findFirst().orElse(null);

                    if (pkg != null) {
                        compra = new Compra();
                        compra.setIdCompra(UUID.randomUUID());
                        compra.setUsuario(alumno);
                        compra.setPaquete(pkg);
                        compra.setMontoTotal(BigDecimal.valueOf(monto));
                        compra.setMetodo("yape");
                        compra.setCodigoPago(codigoOp);
                        compra.setEstadoPago(PaymentStatus.pagado);
                        compra.setPaidAt(OffsetDateTime.now());
                        compra = compraRepo.save(compra);
                    }

                } else {
                    // ── CASO C: Paquete nuevo bronce/plata/oro ────────────────
                    PackageTier tier = PackageTier.valueOf(paquete);
                    Paquete pkg = paqueteRepo.findAll().stream()
                        .filter(p -> p.getTier() == tier
                                  && p.getTipoLicencia().getIdTipoLicencia()
                                     .equals(tipoLic.getIdTipoLicencia())
                                  && p.getEstado())
                        .findFirst().orElse(null);

                    if (pkg != null) {
                        compra = new Compra();
                        compra.setIdCompra(UUID.randomUUID());
                        compra.setUsuario(alumno);
                        compra.setPaquete(pkg);
                        compra.setMontoTotal(BigDecimal.valueOf(monto));
                        compra.setMetodo("yape");
                        compra.setCodigoPago(codigoOp);
                        compra.setEstadoPago(PaymentStatus.pagado);
                        compra.setPaidAt(OffsetDateTime.now());
                        compra = compraRepo.save(compra);

                        prog = new ProgresoPaquete();
                        prog.setIdProgreso(UUID.randomUUID());
                        prog.setUsuario(alumno);
                        prog.setPaquete(pkg);
                        prog.setCompra(compra);
                        prog.setHorasTotales(pkg.getCantidadHoras());
                        prog.setHorasConsumidas(0);
                        prog.setEstadoProgreso(ProgresoEstado.activo);
                        prog = progresoRepo.save(prog);
                    }
                }
            }

            // ── Crear cita ────────────────────────────────────────────────────
            Cita cita = new Cita();
            cita.setIdCita(UUID.randomUUID());
            cita.setAlumno(alumno);
            cita.setProfesor(instructor);
            cita.setTipoLicencia(tipoLic);
            cita.setVehiculo(vehiculo);
            cita.setCompra(compra);
            cita.setProgreso(prog);
            cita.setFechaHoraInicio(inicio);
            cita.setFechaHoraFin(fin);
            cita.setEstadoCita(BookingStatus.confirmada);
            cita.setPrecio(BigDecimal.valueOf(monto));
            citaRepo.save(cita);

            // Recibo solo si hay compra nueva
            if (compra != null && !esProgresoExistente)
                asistenciaService.generarRecibo(compra);

            // Notificaciones
            notifService.citaConfirmada(cita);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "idCita",  cita.getIdCita().toString()
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("success", false, "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                .body(Map.of("success", false, "message",
                    "Error interno: " + e.getMessage()));
        }
    }
}