package ec.edu.uteq.srei.servicioeventos.dto;

import ec.edu.uteq.srei.servicioeventos.model.Evento;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public record EventoRespuesta(
        Long id,
        Long propuestaId,
        String titulo,
        String descripcion,
        Long tipoEventoId,
        Long lugarId,
        String fecha,
        String horaInicio,
        String horaFin,
        Integer aforo,
        String responsableCorreo,
        String estado,
        OffsetDateTime fechaPublicacion,
        OffsetDateTime fechaActualizacion) {

    private static final ZoneId ZONA_ECUADOR = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    public static EventoRespuesta de(Evento evento) {
        var inicio = evento.getFechaInicio().atZoneSameInstant(ZONA_ECUADOR);
        var fin = evento.getFechaFin().atZoneSameInstant(ZONA_ECUADOR);
        var actualizacion = evento.getFechaActualizacion() == null
                ? null
                : evento.getFechaActualizacion().truncatedTo(ChronoUnit.MICROS);
        return new EventoRespuesta(
                evento.getId(),
                evento.getPropuestaId(),
                evento.getNombre(),
                evento.getDescripcion(),
                evento.getTipoEventoId(),
                evento.getLugarId(),
                inicio.toLocalDate().toString(),
                inicio.toLocalTime().format(FORMATO_HORA),
                fin.toLocalTime().format(FORMATO_HORA),
                evento.getAforo(),
                evento.getResponsableCorreo(),
                evento.getEstado(),
                evento.getFechaPublicacion().truncatedTo(ChronoUnit.MICROS),
                actualizacion);
    }
}
