package ec.edu.uteq.srei.servicioeventos.dto;

import ec.edu.uteq.srei.servicioeventos.model.Evento;
import java.time.OffsetDateTime;

public record EventoResponse(Long id, String nombre, String descripcion,
        OffsetDateTime fechaInicio, OffsetDateTime fechaFin, String ubicacion, Integer aforo, String estado) {
    public static EventoResponse de(Evento evento) {
        return new EventoResponse(evento.getId(), evento.getNombre(), evento.getDescripcion(),
                evento.getFechaInicio(), evento.getFechaFin(), evento.getUbicacion(),
                evento.getAforo(), evento.getEstado());
    }
}
