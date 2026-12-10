package ec.edu.uteq.srei.servicioeventos.repository;

import ec.edu.uteq.srei.servicioeventos.model.Lugar;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LugarRepository extends JpaRepository<Lugar, Long> {
}
