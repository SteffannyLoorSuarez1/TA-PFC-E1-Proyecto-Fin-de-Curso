package ec.edu.uteq.srei.servicioconsulta.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "inscripciones")
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "fecha_inscripcion", nullable = false)
    private Instant fechaInscripcion;

    @Column(nullable = false, length = 20)
    private String estado;

    protected Inscripcion() {
    }

    public Inscripcion(Long eventoId, Long usuarioId) {
        this.eventoId = eventoId;
        this.usuarioId = usuarioId;
        this.fechaInscripcion = Instant.now();
        this.estado = "ACTIVA";
    }

    public Long getId() {
        return id;
    }

    public Long getEventoId() {
        return eventoId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public Instant getFechaInscripcion() {
        return fechaInscripcion;
    }

    public String getEstado() {
        return estado;
    }

    public void cancelar() {
        this.estado = "CANCELADA";
    }
}
