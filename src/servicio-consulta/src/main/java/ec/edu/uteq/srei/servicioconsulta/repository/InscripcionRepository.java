package ec.edu.uteq.srei.servicioconsulta.repository;

import ec.edu.uteq.srei.servicioconsulta.model.Inscripcion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InscripcionRepository
        extends JpaRepository<Inscripcion, Long> {

    List<Inscripcion> findByEventoId(Long eventoId);

    List<Inscripcion> findByUsuarioId(Long usuarioId);

    Optional<Inscripcion> findByEventoIdAndUsuarioId(
            Long eventoId, Long usuarioId);

    boolean existsByEventoIdAndUsuarioId(
            Long eventoId, Long usuarioId);
}
