package ec.edu.uteq.srei.servicioeventos.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "eventos")
public class Evento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String nombre;
    @Column(nullable = false, length = 2000)
    private String descripcion;
    @Column(name = "fecha_inicio", nullable = false)
    private OffsetDateTime fechaInicio;
    @Column(name = "fecha_fin", nullable = false)
    private OffsetDateTime fechaFin;
    @Column(nullable = false, length = 200)
    private String ubicacion;
    @Column
    private Integer aforo;
    @Column(nullable = false, length = 30)
    private String estado;
    @Column(name = "dato_prueba", nullable = false)
    private boolean datoPrueba;

    @Column(name="propuesta_id") private Long propuestaId;
    @Column(name="tipo_evento_id") private Long tipoEventoId;
    @Column(name="lugar_id") private Long lugarId;
    @Column(name="responsable_correo") private String responsableCorreo;
    @Column(name="fecha_publicacion") private OffsetDateTime fechaPublicacion;
    @Column(name="fecha_actualizacion") private OffsetDateTime fechaActualizacion;

    public Long getPropuestaId() { return propuestaId; }
    public Long getTipoEventoId() { return tipoEventoId; }
    public Long getLugarId() { return lugarId; }
    public String getResponsableCorreo() { return responsableCorreo; }
    public OffsetDateTime getFechaPublicacion() { return fechaPublicacion; }
    public OffsetDateTime getFechaActualizacion() { return fechaActualizacion; }

    public void actualizarPublicacion(String titulo, String descripcion, Long tipoEventoId,
            Long lugarId, String ubicacion, OffsetDateTime fechaInicio, OffsetDateTime fechaFin,
            Integer aforo, String responsableCorreo, OffsetDateTime fechaActualizacion) {
        this.nombre = titulo;
        this.descripcion = descripcion;
        this.tipoEventoId = tipoEventoId;
        this.lugarId = lugarId;
        this.ubicacion = ubicacion;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.aforo = aforo;
        this.responsableCorreo = responsableCorreo;
        this.fechaActualizacion = fechaActualizacion;
    }

    protected Evento() { }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public OffsetDateTime getFechaInicio() { return fechaInicio; }
    public OffsetDateTime getFechaFin() { return fechaFin; }
    public String getUbicacion() { return ubicacion; }
    public Integer getAforo() { return aforo; }
    public String getEstado() { return estado; }
}
