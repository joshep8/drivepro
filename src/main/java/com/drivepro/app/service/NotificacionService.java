package com.drivepro.app.service;

import com.drivepro.app.entity.*;
import com.drivepro.app.enums.NotifTipo;
import com.drivepro.app.repository.NotificacionRepository;
import com.drivepro.app.repository.CompraRepository;
import com.drivepro.app.util.HoraPeru;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Fase 5 — Servicio de notificaciones.
 *
 * Guarda notificaciones en BD Y envía email si app.mail.enabled=true.
 * El envío de email es @Async para no bloquear el hilo de la reserva.
 *
 * Uso:
 *   notificacionService.citaConfirmada(cita);
 *   notificacionService.citaCancelada(cita);
 *   notificacionService.recordatorio(cita);
 */
@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    private final NotificacionRepository notifRepo;
    private final Optional<JavaMailSender> mailSender;
    private final CompraRepository compraRepo;

    public NotificacionService(NotificacionRepository notifRepo,
                               Optional<JavaMailSender> mailSender,
                               CompraRepository compraRepo) {
        this.notifRepo  = notifRepo;
        this.mailSender = mailSender;
        this.compraRepo = compraRepo;
    }

    // ─────────────────────────────── Reserva confirmada

    public void citaConfirmada(Cita cita) {
        Usuario alumno    = cita.getAlumno();
        Usuario instructor = cita.getProfesor();
        String  fecha     = cita.getFechaHoraInicio().withOffsetSameInstant(HoraPeru.OFFSET).format(FMT);
        String  licencia  = cita.getTipoLicencia().getCodigo().name();

        // Notificación al alumno
        guardarNotif(alumno,
            "✅ Reserva confirmada",
            String.format("Tu clase de %s con %s está confirmada para el %s. ¡Te esperamos!",
                licencia, instructor.getNombreCompleto(), fecha),
            NotifTipo.reserva);

        // Notificación al instructor
        guardarNotif(instructor,
            "📅 Nueva clase asignada",
            String.format("Tienes una nueva clase de %s con %s el %s.",
                licencia, alumno.getNombreCompleto(), fecha),
            NotifTipo.reserva);

        // Email al alumno
        enviarEmail(alumno.getCorreo(),
            "DrivePro — Reserva confirmada",
            buildEmailConfirmacion(alumno, instructor, cita, fecha, licencia));
    }

    // ─────────────────────────────── Cita cancelada

    public void citaCancelada(Cita cita) {
        Usuario alumno = cita.getAlumno();
        String  fecha  = cita.getFechaHoraInicio().withOffsetSameInstant(HoraPeru.OFFSET).format(FMT);

        guardarNotif(alumno,
            "❌ Clase cancelada",
            "Tu clase del " + fecha + " ha sido cancelada. Puedes reagendar desde el sistema.",
            NotifTipo.reserva);

        enviarEmail(alumno.getCorreo(),
            "DrivePro — Clase cancelada",
            "Hola " + alumno.getNombre() + ",\n\n" +
            "Tu clase del " + fecha + " ha sido cancelada.\n" +
            "Puedes reservar una nueva clase en: http://localhost:8080/citas/nueva\n\n" +
            "Saludos,\nEquipo DrivePro");
    }

    // ─────────────────────────────── Inasistencia registrada

    public void inasistenciaRegistrada(Cita cita) {
        Usuario alumno = cita.getAlumno();
        String  fecha  = cita.getFechaHoraInicio().withOffsetSameInstant(HoraPeru.OFFSET).format(FMT);

        guardarNotif(alumno,
            "⚠️ Inasistencia Registrada",
            "Se ha registrado tu inasistencia para la clase del " + fecha + ". Puedes reprogramarla desde tu panel de alumno.",
            NotifTipo.info);

        enviarEmail(alumno.getCorreo(),
            "DrivePro — Inasistencia registrada",
            "Hola " + alumno.getNombre() + ",\n\n" +
            "Se ha registrado tu inasistencia para la clase del " + fecha + ".\n" +
            "Aún puedes reprogramar tu clase desde el sistema.\n\n" +
            "Saludos,\nEquipo DrivePro");
    }

    // ─────────────────────────────── Recordatorio 24h antes

    public void recordatorio(Cita cita) {
        Usuario alumno    = cita.getAlumno();
        Usuario instructor = cita.getProfesor();
        String  fecha     = cita.getFechaHoraInicio().withOffsetSameInstant(HoraPeru.OFFSET).format(FMT);

        guardarNotif(alumno,
            "⏰ Recordatorio de clase",
            "Mañana tienes clase con " + instructor.getNombreCompleto() + " a las " +
            cita.getFechaHoraInicio().withOffsetSameInstant(HoraPeru.OFFSET).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) + ". ¡Prepárate!",
            NotifTipo.recordatorio);

        enviarEmail(alumno.getCorreo(),
            "DrivePro — Recordatorio de clase",
            "Hola " + alumno.getNombre() + ",\n\n" +
            "Te recordamos que mañana tienes clase:\n" +
            "📅 Fecha: " + fecha + "\n" +
            "👨‍🏫 Instructor: " + instructor.getNombreCompleto() + "\n" +
            (cita.getVehiculo() != null
                ? "🚗 Vehículo: " + cita.getVehiculo().getMarca() + " " + cita.getVehiculo().getModelo() + "\n"
                : "") +
            "\nSaludos,\nEquipo DrivePro");
    }

    // ─────────────────────────────── Pago registrado

    @Transactional
    public void pagoRegistrado(java.util.UUID idCompra) {
        Compra compra = compraRepo.findById(idCompra).orElse(null);
        if (compra == null) return;

        Usuario alumno = compra.getUsuario();
        String licencia = compra.getPaquete() != null && compra.getPaquete().getTipoLicencia() != null
            ? compra.getPaquete().getTipoLicencia().getCodigo().name()
            : "-";
        String paquete = compra.getPaquete() != null
            ? compra.getPaquete().getTier().name()
            : "-";

        guardarNotif(alumno,
            "💰 Pago registrado",
            String.format("Recibimos tu pago de S/ %.2f por %s %s. ¡Gracias!",
                compra.getMontoTotal(), licencia, paquete),
            NotifTipo.pago);

        enviarEmail(alumno.getCorreo(),
            "DrivePro — Pago registrado",
            "Hola " + alumno.getNombre() + ",\n\n" +
            "Hemos registrado tu pago:\n" +
            "💳 Monto: S/ " + compra.getMontoTotal() + "\n" +
            "📦 Paquete: " + paquete + "\n" +
            "🔑 Código: " + compra.getCodigoPago() + "\n\n" +
            "Saludos,\nEquipo DrivePro");
    }

    // ─────────────────────────────── Documento validado

    public void documentoValidado(DocumentoAlumno doc) {
        String estado = doc.getEstadoValidacion().name();
        boolean aprobado = "aprobado".equals(estado);

        guardarNotif(doc.getUsuario(),
            aprobado ? "✅ Documento aprobado" : "❌ Documento rechazado",
            aprobado
                ? "Tu documento " + doc.getTipoDocumento().name() + " ha sido aprobado. ¡Estás listo para reservar!"
                : "Tu documento " + doc.getTipoDocumento().name() + " fue rechazado. " +
                  (doc.getNotas() != null ? "Motivo: " + doc.getNotas() : "Sube una versión corregida."),
            NotifTipo.info);
    }

    // ─────────────────────────────── Helpers privados

    private void guardarNotif(Usuario usuario, String titulo, String mensaje, NotifTipo tipo) {
        try {
            Notificacion n = new Notificacion();
            n.setUsuario(usuario);
            n.setTitulo(titulo);
            n.setMensaje(mensaje);
            n.setTipoNotificacion(tipo);
            notifRepo.save(n);
        } catch (Exception e) {
            log.error("Error guardando notificación para {}: {}", usuario.getCorreo(), e.getMessage());
        }
    }

    @Async
    protected void enviarEmail(String to, String subject, String body) {
        if (!mailEnabled) {
            log.info("Mail desactivado — email no enviado a {}: {}", to, subject);
            return;
        }
        mailSender.ifPresentOrElse(sender -> {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(to);
                msg.setSubject(subject);
                msg.setText(body);
                msg.setFrom("noreply@drivepro.pe");
                sender.send(msg);
                log.info("Email enviado a {}: {}", to, subject);
            } catch (Exception e) {
                log.error("Error enviando email a {}: {}", to, e.getMessage());
            }
        }, () -> log.warn("JavaMailSender no disponible — email no enviado"));
    }

    private String buildEmailConfirmacion(Usuario alumno, Usuario instructor,
                                          Cita cita, String fecha, String licencia) {
        String vehiculo = cita.getVehiculo() != null
            ? cita.getVehiculo().getMarca() + " " + cita.getVehiculo().getModelo()
            : "Por asignar";
        return "Hola " + alumno.getNombre() + ",\n\n" +
               "¡Tu clase ha sido confirmada!\n\n" +
               "📋 Detalles de tu reserva:\n" +
               "🔑 Licencia:    " + licencia + "\n" +
               "👨‍🏫 Instructor:  " + instructor.getNombreCompleto() + "\n" +
               "🚗 Vehículo:    " + vehiculo + "\n" +
               "📅 Fecha/Hora:  " + fecha + "\n" +
               "💰 Monto:       S/ " + cita.getPrecio() + "\n\n" +
               "Puedes ver todos tus detalles en: http://localhost:8080/alumno/dashboard\n\n" +
               "Saludos,\nEquipo DrivePro 🚗";
    }
}
