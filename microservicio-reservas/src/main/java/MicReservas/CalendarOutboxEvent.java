package MicReservas;

import MicReservas.model.CalendarOutboxOperation;
import MicReservas.model.CalendarOutboxStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "google_calendar_outbox", indexes = {
    @Index(name = "idx_calendar_outbox_due", columnList = "status,next_attempt_at")
})
public class CalendarOutboxEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name="reserva_id", nullable=false)
    private Long reservaId;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16)
    private CalendarOutboxOperation operation;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16)
    private CalendarOutboxStatus status = CalendarOutboxStatus.PENDING;
    @Column(nullable=false) private int attempts = 0;
    @Column(name="next_attempt_at", nullable=false) private LocalDateTime nextAttemptAt;
    @Column(name="last_error", length=1000) private String lastError;
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt;

    protected CalendarOutboxEvent() {}
    public CalendarOutboxEvent(Long reservaId, CalendarOutboxOperation operation, LocalDateTime now) {
        this.reservaId=reservaId; this.operation=operation; this.createdAt=now; this.nextAttemptAt=now;
    }
    public Long getId(){return id;} public Long getReservaId(){return reservaId;}
    public CalendarOutboxOperation getOperation(){return operation;}
    public CalendarOutboxStatus getStatus(){return status;}
    public int getAttempts(){return attempts;}
    public LocalDateTime getNextAttemptAt(){return nextAttemptAt;}
    public String getLastError(){return lastError;}
    public void processing(){status=CalendarOutboxStatus.PROCESSING; nextAttemptAt=LocalDateTime.now().plusMinutes(2);}
    public void done(){status=CalendarOutboxStatus.DONE; lastError=null;}
    public void retry(LocalDateTime next, String error, boolean permanent){
        attempts++; nextAttemptAt=next; lastError=error==null?"Error desconocido":error.substring(0,Math.min(1000,error.length()));
        status=permanent?CalendarOutboxStatus.FAILED:CalendarOutboxStatus.PENDING;
    }
}
