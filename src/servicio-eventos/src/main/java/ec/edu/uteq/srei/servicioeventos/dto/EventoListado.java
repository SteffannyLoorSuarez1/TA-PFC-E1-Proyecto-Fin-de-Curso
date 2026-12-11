package ec.edu.uteq.srei.servicioeventos.dto;

import ec.edu.uteq.srei.servicioeventos.model.Evento;
import java.time.*;
import com.fasterxml.jackson.annotation.JsonFormat;

public record EventoListado(Long id, Long propuestaId, String titulo, String descripcion,
        Long tipoEventoId, Long lugarId, LocalDate fecha,
        @JsonFormat(pattern="HH:mm") LocalTime horaInicio,
        @JsonFormat(pattern="HH:mm") LocalTime horaFin,
        Integer aforo, String responsableCorreo, String estado,
        OffsetDateTime fechaPublicacion, OffsetDateTime fechaActualizacion) {
    public static EventoListado de(Evento e) {
        // El calendario del PFC usa la fecha y hora local de Ecuador.
        var inicio=e.getFechaInicio().atZoneSameInstant(ZoneId.of("America/Guayaquil"));
        var fin=e.getFechaFin().atZoneSameInstant(ZoneId.of("America/Guayaquil"));
        return new EventoListado(e.getId(), e.getPropuestaId(), e.getNombre(), e.getDescripcion(),
                e.getTipoEventoId(), e.getLugarId(), inicio.toLocalDate(), inicio.toLocalTime(),
                fin.toLocalTime(), e.getAforo(), e.getResponsableCorreo(), e.getEstado(),
                e.getFechaPublicacion(), e.getFechaActualizacion());
    }
}
