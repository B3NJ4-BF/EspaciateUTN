package MicReservas.service;

import MicReservas.Reserva;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class GoogleCalendarService {
    private final String credentialsPath, calendarId, zoneId;
    private final boolean enabled;

    public GoogleCalendarService(
            @Value("${google.calendar.enabled:false}") boolean enabled,
            @Value("${google.calendar.credentials-file:}") String credentialsPath,
            @Value("${google.calendar.calendar-id:primary}") String calendarId,
            @Value("${google.calendar.time-zone:America/Argentina/Buenos_Aires}") String zoneId) {
        this.enabled=enabled; this.credentialsPath=credentialsPath; this.calendarId=calendarId; this.zoneId=zoneId;
    }

    public boolean isEnabled(){ return enabled; }

    public String crearOActualizarEvento(Reserva reserva) {
        if (!enabled) return null;
        String eventId = eventId(reserva);
        try {
            Calendar calendar=getCalendar();
            Event event=toEvent(reserva, eventId);
            try {
                Event existing=calendar.events().get(calendarId,eventId).execute();
                calendar.events().update(calendarId,existing.getId(),event).execute();
            } catch (GoogleJsonResponseException ex) {
                if (ex.getStatusCode()!=404) throw ex;
                try { calendar.events().insert(calendarId,event).execute(); }
                catch (GoogleJsonResponseException insertError) {

                    if (insertError.getStatusCode()!=409) throw insertError;
                    calendar.events().update(calendarId,eventId,event).execute();
                }
            }
            return eventId;
        } catch (Exception e) { throw new CalendarSyncException("No se pudo sincronizar la reserva con Google Calendar",e); }
    }

    public void cancelarEvento(Reserva reserva) {
        if (!enabled) return;
        String id= reserva.getGoogleCalendarEventId()!=null ? reserva.getGoogleCalendarEventId() : eventId(reserva);
        try {
            getCalendar().events().delete(calendarId,id).execute();
        } catch (GoogleJsonResponseException ex) {
            if (ex.getStatusCode()!=404) throw new CalendarSyncException("No se pudo eliminar el evento de Google Calendar",ex);
        } catch (Exception ex) { throw new CalendarSyncException("No se pudo eliminar el evento de Google Calendar",ex); }
        reserva.setGoogleCalendarEventId(null);
    }

    private String eventId(Reserva r) {

        return "reserva" + Long.toString(r.getId(), 32);
    }

    public boolean esErrorPermanente(Throwable error) {
        Throwable t=error;
        while(t!=null) {
            if(t instanceof GoogleJsonResponseException g) {
                int code=g.getStatusCode();
                return code==400 || code==401 || code==403 || code==422;
            }
            t=t.getCause();
        }
        return false;
    }

    public long demoraReintentoMs(int intento) {
        long base=Math.min(300_000L, 1_000L * (1L << Math.min(intento,8)));
        return base + ThreadLocalRandom.current().nextLong(Math.max(1,base/2));
    }

    private Calendar getCalendar() throws Exception {
        if(credentialsPath==null || credentialsPath.isBlank()) throw new IllegalStateException("Falta GOOGLE_CALENDAR_CREDENTIALS_FILE: configure la ruta al JSON de la cuenta de servicio");
        java.io.File credentialsFile = new java.io.File(credentialsPath);
        if (!credentialsFile.isFile() || !credentialsFile.canRead()) throw new IllegalStateException("No se puede leer el archivo de credenciales de Google Calendar: " + credentialsPath);
        if (calendarId==null || calendarId.isBlank()) throw new IllegalStateException("Falta GOOGLE_CALENDAR_ID: configure el ID del calendario destino");
        GoogleCredentials credentials=GoogleCredentials.fromStream(new FileInputStream(credentialsFile))
                .createScoped(List.of(CalendarScopes.CALENDAR_EVENTS));
        return new Calendar.Builder(GoogleNetHttpTransport.newTrustedTransport(), GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials)).setApplicationName("Espaciate - Reservas").build();
    }

    private Event toEvent(Reserva r,String id) {

        String summary="Reserva de espacio " + r.getEspacioId();
        String description="Reserva #" + r.getId() + " | Espacio #" + r.getEspacioId()
                + " | Personas: " + r.getCantidadEstudiantes();
        ZoneId zone=ZoneId.of(zoneId);
        DateTimeFormatter fmt=DateTimeFormatter.ISO_OFFSET_DATE_TIME;
        EventDateTime start=new EventDateTime().setDateTime(new com.google.api.client.util.DateTime(r.getFechaHoraInicio().atZone(zone).format(fmt))).setTimeZone(zoneId);
        EventDateTime end=new EventDateTime().setDateTime(new com.google.api.client.util.DateTime(r.getFechaHoraFin().atZone(zone).format(fmt))).setTimeZone(zoneId);
        return new Event().setId(id).setSummary(summary).setDescription(description).setStart(start).setEnd(end);
    }

    public static class CalendarSyncException extends RuntimeException {
        public CalendarSyncException(String message,Throwable cause){super(message,cause);}
    }
}
