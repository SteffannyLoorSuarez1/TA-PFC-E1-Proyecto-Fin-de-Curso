package ec.edu.uteq.srei.servicioeventos.repository;

import ec.edu.uteq.srei.servicioeventos.model.Evento;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {
    Optional<Evento> findByIdAndEstado(Long id, String estado);

    boolean existsByLugarIdAndEstadoAndIdNotAndFechaInicioLessThanAndFechaFinGreaterThan(
            Long lugarId, String estado, Long id, OffsetDateTime fechaFin, OffsetDateTime fechaInicio);
}
