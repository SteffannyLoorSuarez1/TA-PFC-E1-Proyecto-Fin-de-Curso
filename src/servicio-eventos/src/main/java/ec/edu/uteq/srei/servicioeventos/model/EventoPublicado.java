package ec.edu.uteq.srei.servicioeventos.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "eventos_publicados")
public class EventoPublicado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "propuesta_id", nullable = false, updatable = false)
    private Long propuestaId;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(name = "tipo_evento_id", nullable = false)
    private Long tipoEventoId;

    @Column(name = "lugar_id", nullable = false)
    private Long lugarId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    private Integer aforo;

    @Column(name = "responsable_correo", nullable = false, length = 254)
    private String responsableCorreo;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(name = "fecha_publicacion", nullable = false, updatable = false)
    private Instant fechaPublicacion;

    @Column(name = "fecha_actualizacion")
    private Instant fechaActualizacion;

    protected EventoPublicado() { }

    public void actualizarDatos(String titulo, String descripcion, Long tipoEventoId, Long lugarId,
            LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Integer aforo, String responsableCorreo) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.tipoEventoId = tipoEventoId;
        this.lugarId = lugarId;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.aforo = aforo;
        this.responsableCorreo = responsableCorreo;
        this.fechaActualizacion = Instant.now();
    }

    public Long getId() { return id; }
    public Long getPropuestaId() { return propuestaId; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public Long getTipoEventoId() { return tipoEventoId; }
    public Long getLugarId() { return lugarId; }
    public LocalDate getFecha() { return fecha; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public Integer getAforo() { return aforo; }
    public String getResponsableCorreo() { return responsableCorreo; }
    public String getEstado() { return estado; }
    public Instant getFechaPublicacion() { return fechaPublicacion; }
    public Instant getFechaActualizacion() { return fechaActualizacion; }
}
