package MicReservas.repository;

import MicReservas.CalendarOutboxEvent;
import MicReservas.model.CalendarOutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface CalendarOutboxRepository extends JpaRepository<CalendarOutboxEvent, Long> {
    List<CalendarOutboxEvent> findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
        CalendarOutboxStatus status, LocalDateTime now);
    boolean existsByReservaIdAndStatusIn(Long reservaId, List<CalendarOutboxStatus> statuses);
    List<CalendarOutboxEvent> findByReservaIdOrderByCreatedAtDesc(Long reservaId);
}
