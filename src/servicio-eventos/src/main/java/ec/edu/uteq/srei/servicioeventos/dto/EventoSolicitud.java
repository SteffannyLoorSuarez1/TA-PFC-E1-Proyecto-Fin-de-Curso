package ec.edu.uteq.srei.servicioeventos.dto;

public record EventoSolicitud(
        String titulo,
        String descripcion,
        Long tipoEventoId,
        Long lugarId,
        String fecha,
        String horaInicio,
        String horaFin,
        Integer aforo,
        String responsableCorreo) {
}
