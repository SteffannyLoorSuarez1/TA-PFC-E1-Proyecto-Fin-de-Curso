package ec.edu.uteq.srei.servicioeventos.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EventoSolicitud(
        String titulo,
        String descripcion,
        Long tipoEventoId,
        Long lugarId,
        String fecha,
        String horaInicio,
        String horaFin,
        @JsonProperty(value = "aforo", required = true) Integer aforo,
        String responsableCorreo) {
}
