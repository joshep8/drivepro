package com.drivepro.app.service;

import com.drivepro.app.entity.Cita;
import com.drivepro.app.enums.BookingStatus;
import com.drivepro.app.repository.CitaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.drivepro.app.util.HoraPeru;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Fase 5 — Scheduler de recordatorios automáticos.
 * Corre cada hora y envía recordatorio a alumnos cuya clase
 * empieza entre 23 y 25 horas después (ventana de 2h para no duplicar).
 */
@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final CitaRepository       citaRepo;
    private final NotificacionService  notifService;

    public ReminderScheduler(CitaRepository cr, NotificacionService ns) {
        this.citaRepo    = cr;
        this.notifService = ns;
    }

    @Scheduled(cron = "0 0 * * * *")   // cada hora en punto
    public void enviarRecordatorios() {
        OffsetDateTime ahora  = HoraPeru.now();
        OffsetDateTime desde  = ahora.plusHours(23);
        OffsetDateTime hasta  = ahora.plusHours(25);

        List<Cita> citas = citaRepo.findCitasDelDia(desde, hasta).stream()
            .filter(c -> c.getEstadoCita() == BookingStatus.confirmada)
            .toList();

        if (citas.isEmpty()) return;

        log.info("Enviando {} recordatorio(s) de clases próximas", citas.size());
        citas.forEach(cita -> {
            try {
                notifService.recordatorio(cita);
            } catch (Exception e) {
                log.error("Error enviando recordatorio para cita {}: {}", cita.getIdCita(), e.getMessage());
            }
        });
    }
}
