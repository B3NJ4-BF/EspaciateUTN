package MicReservas.repository;

import MicReservas.CalendarOutboxEvent;
import MicReservas.model.CalendarOutboxOperation;
import MicReservas.model.CalendarOutboxStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class CalendarOutboxRepositoryTest {
    @Autowired CalendarOutboxRepository repository;

    @Test void persisteYRecuperaOperacionesPendientesParaProcesamiento() {
        repository.save(new CalendarOutboxEvent(777L, CalendarOutboxOperation.UPSERT, LocalDateTime.now().minusSeconds(1)));
        List<CalendarOutboxEvent> pending=repository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                CalendarOutboxStatus.PENDING,LocalDateTime.now());
        assertTrue(pending.stream().anyMatch(e -> e.getReservaId().equals(777L)));
    }
}
