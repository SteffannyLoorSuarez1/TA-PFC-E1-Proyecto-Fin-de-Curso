package ec.edu.uteq.srei.servicioeventos.repository;

import ec.edu.uteq.srei.servicioeventos.model.Borrador;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BorradorRepository extends JpaRepository<Borrador, Long> {
    Optional<Borrador> findByIdAndPropietarioId(Long id, UUID propietarioId);
    Optional<Borrador> findByPropietarioIdAndIdempotencyKey(UUID propietarioId, UUID idempotencyKey);
}
