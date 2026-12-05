package ec.edu.uteq.srei.servicioeventos.repository;

import ec.edu.uteq.srei.servicioeventos.model.Evento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {
    Optional<Evento> findByIdAndEstado(Long id, String estado);
}
