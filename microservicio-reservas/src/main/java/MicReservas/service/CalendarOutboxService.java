package MicReservas.service;

import MicReservas.CalendarOutboxEvent;
import MicReservas.Reserva;
import MicReservas.model.CalendarOutboxOperation;
import MicReservas.model.CalendarOutboxStatus;
import MicReservas.model.EstadoReserva;
import MicReservas.repository.CalendarOutboxRepository;
import MicReservas.repository.ReservaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CalendarOutboxService {
    private static final Logger log=LoggerFactory.getLogger(CalendarOutboxService.class);
    private final CalendarOutboxRepository outbox;
    private final ReservaRepository reservas;
    private final GoogleCalendarService calendar;

    public CalendarOutboxService(CalendarOutboxRepository outbox, ReservaRepository reservas, GoogleCalendarService calendar) {
        this.outbox=outbox; this.reservas=reservas; this.calendar=calendar;
    }

    @Transactional
    public void encolar(Reserva reserva, CalendarOutboxOperation operation) {
        if(!calendar.isEnabled()) return;

        List<CalendarOutboxStatus> activos=List.of(CalendarOutboxStatus.PENDING,CalendarOutboxStatus.PROCESSING);
        if(!outbox.existsByReservaIdAndStatusIn(reserva.getId(),activos))
            outbox.save(new CalendarOutboxEvent(reserva.getId(),operation,LocalDateTime.now()));
    }

    @Scheduled(fixedDelayString="${google.calendar.outbox-poll-ms:5000}")
    public void procesarPendientes() {
        if(!calendar.isEnabled()) return;
        List<CalendarOutboxEvent> pending=outbox.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                CalendarOutboxStatus.PENDING,LocalDateTime.now());
        List<CalendarOutboxEvent> abandoned=outbox.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                CalendarOutboxStatus.PROCESSING,LocalDateTime.now());
        for(CalendarOutboxEvent event:pending) procesar(event.getId());
        for(CalendarOutboxEvent event:abandoned) procesar(event.getId());
    }

    @Transactional
    public void procesar(Long eventId) {
        CalendarOutboxEvent event=outbox.findById(eventId).orElse(null);
        if(event==null || event.getStatus()!=CalendarOutboxStatus.PENDING && event.getStatus()!=CalendarOutboxStatus.PROCESSING) return;
        event.processing();
        outbox.save(event);
        try {
            Reserva reserva=reservas.findById(event.getReservaId()).orElse(null);
            if(reserva==null) { event.done(); outbox.save(event); return; }
            if(event.getOperation()==CalendarOutboxOperation.DELETE || reserva.getEstado()==EstadoReserva.CANCELADA) {
                calendar.cancelarEvento(reserva);
            } else {
                reserva.setGoogleCalendarEventId(calendar.crearOActualizarEvento(reserva));
                reservas.save(reserva);
            }
            event.done();
            outbox.save(event);
        } catch(Exception ex) {
            boolean permanent=calendar.esErrorPermanente(ex);
            long delay=calendar.demoraReintentoMs(event.getAttempts());
            event.retry(LocalDateTime.now().plusNanos(delay*1_000_000L),ex.getMessage(),permanent);
            outbox.save(event);
            log.error("Falló sincronización Calendar para reserva {} (permanente={})",
                    event.getReservaId(),permanent,ex);
        }
    }

    @Scheduled(fixedDelayString="${google.calendar.reconciliation-ms:300000}")
    @Transactional
    public void reconciliar() {
        if(!calendar.isEnabled()) return;
        for(Reserva r:reservas.findAll()) {
            boolean necesita=(r.getEstado()==EstadoReserva.ACTIVA)
                    || (r.getEstado()==EstadoReserva.CANCELADA && r.getGoogleCalendarEventId()!=null);
            if(necesita) encolar(r,r.getEstado()==EstadoReserva.CANCELADA?CalendarOutboxOperation.DELETE:CalendarOutboxOperation.UPSERT);
        }
    }
}
