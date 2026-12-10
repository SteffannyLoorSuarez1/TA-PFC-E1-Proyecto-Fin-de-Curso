package ec.edu.uteq.srei.servicioeventos.dto;

import java.time.Instant;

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
        Instant fechaPublicacion,
        Instant fechaActualizacion) {
}
