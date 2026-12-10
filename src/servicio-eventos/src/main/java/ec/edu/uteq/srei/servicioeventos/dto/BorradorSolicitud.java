package ec.edu.uteq.srei.servicioeventos.dto;

public record BorradorSolicitud(String titulo, String descripcion, Long tipoEventoId, Long lugarId,
        String fecha, String horaInicio, String horaFin, Integer aforo, String responsableCorreo) {
}
