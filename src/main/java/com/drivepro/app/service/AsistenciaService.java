package com.drivepro.app.service;

import com.drivepro.app.entity.*;
import com.drivepro.app.enums.BookingStatus;
import com.drivepro.app.enums.ProgresoEstado;
import com.drivepro.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Lógica de negocio para registrar asistencia y consumir horas.
 *
 * Reglas:
 *  - Si presente=true → horas_consumidas += duración de la cita (en horas)
 *  - Si presente=false → no se consume hora, pero se registra la falta
 *  - Si horas_consumidas >= horas_totales → estado_progreso = 'consumido'
 *  - La cita queda en estado 'completada' en ambos casos
 */
@Service
public class AsistenciaService {

    private static final Logger log = LoggerFactory.getLogger(AsistenciaService.class);

    private final AsistenciaRepository     asistenciaRepo;
    private final CitaRepository           citaRepo;
    private final ProgresoPaqueteRepository progresoRepo;
    private final ReciboRepository         reciboRepo;
    private final CompraRepository         compraRepo;
    private final PaqueteRepository        paqueteRepo;
    private final NotificacionService      notifService;

    public AsistenciaService(AsistenciaRepository ar, CitaRepository cr,
                             ProgresoPaqueteRepository pr, ReciboRepository rr,
                             CompraRepository cmr, PaqueteRepository pkr,
                             NotificacionService ns) {
        this.asistenciaRepo = ar; this.citaRepo      = cr;
        this.progresoRepo   = pr; this.reciboRepo     = rr;
        this.compraRepo     = cmr; this.paqueteRepo    = pkr;
        this.notifService   = ns;
    }

    /**
     * Registra la asistencia y consume la hora si el alumno asistió.
     * @return la asistencia creada
     */
    @Transactional
    public Asistencia registrar(UUID idCita, boolean presente,
                                String observaciones, Usuario instructor) {

        // Verificar que no exista ya
        if (asistenciaRepo.existsByCitaIdCita(idCita)) {
            throw new IllegalStateException("La asistencia de esta cita ya fue registrada.");
        }

        Cita cita = citaRepo.findById(idCita)
            .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada: " + idCita));

        // 1. Crear registro de asistencia
        Asistencia asistencia = new Asistencia();
        asistencia.setCita(cita);
        asistencia.setPresente(presente);
        asistencia.setObservaciones(observaciones);
        asistencia.setRegistradoPor(instructor);
        asistenciaRepo.save(asistencia);

        // 2. Marcar la cita como completada
        cita.setEstadoCita(BookingStatus.completada);
        citaRepo.save(cita);

        // 3. Consumir hora en progreso_paquete (solo si asistió)
        if (presente && cita.getProgreso() != null) {
            consumirHora(cita);
        } else if (presente && cita.getProgreso() == null) {
            // Clase suelta sin paquete — crear/actualizar progreso de todas formas
            // para que aparezca en el dashboard
            crearProgresoSuelto(cita);
        }

        if (!presente) {
            notifService.inasistenciaRegistrada(cita);
        }

        log.info("Asistencia registrada: cita={} presente={} alumno={}",
            idCita, presente, cita.getAlumno().getCorreo());

        return asistencia;
    }

    private void consumirHora(Cita cita) {
        ProgresoPaquete progreso = cita.getProgreso();
        int horasCita = (int) cita.getDuracionMinutos() / 60;
        if (horasCita < 1) horasCita = 1; // mínimo 1 hora

        int nuevasConsumidas = progreso.getHorasConsumidas() + horasCita;
        progreso.setHorasConsumidas(Math.min(nuevasConsumidas, progreso.getHorasTotales()));

        // Marcar como consumido si se agotaron las horas
        if (progreso.getHorasConsumidas() >= progreso.getHorasTotales()) {
            progreso.setEstadoProgreso(ProgresoEstado.consumido);
            log.info("Paquete consumido completamente para usuario {}",
                cita.getAlumno().getCorreo());
        }

        progresoRepo.save(progreso);
        log.info("Horas consumidas: {}/{} para usuario {}",
            progreso.getHorasConsumidas(), progreso.getHorasTotales(),
            cita.getAlumno().getCorreo());
    }

    private void crearProgresoSuelto(Cita cita) {
        // Para clases sueltas sin paquete previo — buscar paquete suelto
        if (cita.getCompra() == null) return;
        ProgresoPaquete prog = new ProgresoPaquete();
        prog.setIdProgreso(UUID.randomUUID());
        prog.setUsuario(cita.getAlumno());
        prog.setPaquete(cita.getCompra().getPaquete());
        prog.setCompra(cita.getCompra());
        prog.setHorasTotales(1);
        prog.setHorasConsumidas(1);
        prog.setEstadoProgreso(ProgresoEstado.consumido);
        progresoRepo.save(prog);
    }

    /**
     * Crea o recupera el recibo de una compra.
     * Se llama desde BookingApiController al confirmar el pago.
     */
    @Transactional
    public Recibo generarRecibo(Compra compra) {
        return reciboRepo.findByCompraIdCompra(compra.getIdCompra())
            .orElseGet(() -> {
                Recibo r = new Recibo();
                r.setIdRecibo(UUID.randomUUID());
                r.setCompra(compra);
                // Código: YP + últimos 8 chars del código de pago
                String cod = compra.getCodigoPago() != null
                    ? compra.getCodigoPago()
                    : "YP" + System.currentTimeMillis();
                r.setCodigoRecibo("REC-" + cod.toUpperCase());
                return reciboRepo.save(r);
            });
    }
}
