package MicReservas.service;

import MicReservas.CalendarOutboxEvent;
import MicReservas.Reserva;
import MicReservas.model.CalendarOutboxOperation;
import MicReservas.model.CalendarOutboxStatus;
import MicReservas.model.EstadoReserva;
import MicReservas.repository.CalendarOutboxRepository;
import MicReservas.repository.ReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CalendarOutboxServiceTest {
    private CalendarOutboxRepository outbox;
    private ReservaRepository reservas;
    private GoogleCalendarService calendar;
    private CalendarOutboxService service;

    @BeforeEach void setUp() {
        outbox=mock(CalendarOutboxRepository.class);
        reservas=mock(ReservaRepository.class);
        calendar=mock(GoogleCalendarService.class);
        when(calendar.isEnabled()).thenReturn(true);
        service=new CalendarOutboxService(outbox,reservas,calendar);
    }

    @Test void encolaEventoPersistenteCuandoNoHayOtroPendiente() {
        Reserva reserva=mock(Reserva.class);
        when(reserva.getId()).thenReturn(42L);
        when(outbox.existsByReservaIdAndStatusIn(eq(42L),anyList())).thenReturn(false);
        service.encolar(reserva,CalendarOutboxOperation.UPSERT);
        verify(outbox).save(argThat(e -> e.getReservaId().equals(42L)
                && e.getOperation()==CalendarOutboxOperation.UPSERT
                && e.getStatus()==CalendarOutboxStatus.PENDING));
    }

    @Test void evitaDuplicarEventosPendientesDeLaMismaReserva() {
        Reserva reserva=mock(Reserva.class);
        when(reserva.getId()).thenReturn(42L);
        when(outbox.existsByReservaIdAndStatusIn(eq(42L),anyList())).thenReturn(true);
        service.encolar(reserva,CalendarOutboxOperation.UPSERT);
        verify(outbox,never()).save(any());
    }

    @Test void procesaUpsertYMarcaOutboxComoCompletado() {
        Reserva reserva=mock(Reserva.class);
        when(reserva.getId()).thenReturn(42L);
        when(reserva.getEstado()).thenReturn(EstadoReserva.ACTIVA);
        CalendarOutboxEvent event=new CalendarOutboxEvent(42L,CalendarOutboxOperation.UPSERT,LocalDateTime.now());
        when(outbox.findById(1L)).thenReturn(Optional.of(event));
        when(reservas.findById(42L)).thenReturn(Optional.of(reserva));
        when(calendar.crearOActualizarEvento(reserva)).thenReturn("reserva1a");
        service.procesar(1L);
        verify(reserva).setGoogleCalendarEventId("reserva1a");
        verify(reservas).save(reserva);
        assertEquals(CalendarOutboxStatus.DONE,event.getStatus());
    }

    @Test void reservaCanceladaProcesaDeleteAunqueElEventoSeHayaEncoladoComoUpsert() {
        Reserva reserva=mock(Reserva.class);
        when(reserva.getEstado()).thenReturn(EstadoReserva.CANCELADA);
        CalendarOutboxEvent event=new CalendarOutboxEvent(42L,CalendarOutboxOperation.UPSERT,LocalDateTime.now());
        when(outbox.findById(1L)).thenReturn(Optional.of(event));
        when(reservas.findById(42L)).thenReturn(Optional.of(reserva));
        service.procesar(1L);
        verify(calendar).cancelarEvento(reserva);
        assertEquals(CalendarOutboxStatus.DONE,event.getStatus());
    }
}
