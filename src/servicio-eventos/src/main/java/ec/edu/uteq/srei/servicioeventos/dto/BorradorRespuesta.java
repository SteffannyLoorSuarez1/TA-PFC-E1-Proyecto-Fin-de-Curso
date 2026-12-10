package ec.edu.uteq.srei.servicioeventos.dto;

import ec.edu.uteq.srei.servicioeventos.model.Borrador;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record BorradorRespuesta(Long id, String titulo, String descripcion, Long tipoEventoId, Long lugarId,
        String fecha, String horaInicio, String horaFin, Integer aforo, String responsableCorreo,
        Instant fechaCreacion) {
    public static BorradorRespuesta de(Borrador borrador) {
        return new BorradorRespuesta(borrador.getId(), borrador.getTitulo(), borrador.getDescripcion(),
                borrador.getTipoEventoId(), borrador.getLugarId(), borrador.getFecha().toString(),
                borrador.getHoraInicio().toString(), borrador.getHoraFin().toString(),
                borrador.getAforo(), borrador.getResponsableCorreo(),
                borrador.getFechaCreacion().truncatedTo(ChronoUnit.MICROS));
    }
}
