package ec.edu.uteq.srei.servicioeventos.repository;

import ec.edu.uteq.srei.servicioeventos.model.EventoPublicado;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoPublicadoRepository extends JpaRepository<EventoPublicado, Long> {
    boolean existsByLugarIdAndFechaAndEstadoAndIdNotAndHoraInicioLessThanAndHoraFinGreaterThan(
            Long lugarId, LocalDate fecha, String estado, Long id, LocalTime horaFin, LocalTime horaInicio);
}
