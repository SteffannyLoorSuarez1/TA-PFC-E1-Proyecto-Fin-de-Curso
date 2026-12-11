package ec.edu.uteq.srei.servicioeventos.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "borradores", uniqueConstraints = @UniqueConstraint(
        name = "borradores_propietario_idempotencia_uk", columnNames = {"propietario_id", "idempotency_key"}))
public class Borrador {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name="propietario_id",nullable=false,updatable=false) private UUID propietarioId;
    @Column(name="idempotency_key",nullable=false,updatable=false) private UUID idempotencyKey;
    @Column(name="solicitud_sha256",nullable=false,updatable=false,length=64) private String solicitudSha256;
    @Column(nullable=false,length=150) private String titulo;
    @Column(nullable=false,length=500) private String descripcion;
    @Column(name="tipo_evento_id",nullable=false) private Long tipoEventoId;
    @Column(name="lugar_id",nullable=false) private Long lugarId;
    @Column(nullable=false) private LocalDate fecha;
    @Column(name="hora_inicio",nullable=false) private LocalTime horaInicio;
    @Column(name="hora_fin",nullable=false) private LocalTime horaFin;
    private Integer aforo;
    @Column(name="responsable_correo",nullable=false,length=254) private String responsableCorreo;
    @Column(name="fecha_creacion",nullable=false,updatable=false) private Instant fechaCreacion;

    protected Borrador() { }

    public Borrador(UUID propietarioId, UUID idempotencyKey, String solicitudSha256,
            String titulo, String descripcion, Long tipoEventoId, Long lugarId, LocalDate fecha,
            LocalTime horaInicio, LocalTime horaFin, Integer aforo, String responsableCorreo) {
        this.propietarioId=propietarioId; this.idempotencyKey=idempotencyKey; this.solicitudSha256=solicitudSha256;
        this.titulo=titulo; this.descripcion=descripcion; this.tipoEventoId=tipoEventoId; this.lugarId=lugarId;
        this.fecha=fecha; this.horaInicio=horaInicio; this.horaFin=horaFin; this.aforo=aforo; this.responsableCorreo=responsableCorreo;
    }
    @PrePersist private void registrarCreacion() { if (fechaCreacion==null) fechaCreacion=Instant.now().truncatedTo(ChronoUnit.MICROS); }
    public Long getId(){return id;}
    public UUID getPropietarioId(){return propietarioId;}
    public UUID getIdempotencyKey(){return idempotencyKey;}
    public String getSolicitudSha256(){return solicitudSha256;}
    public String getTitulo(){return titulo;}
    public String getDescripcion(){return descripcion;}
    public Long getTipoEventoId(){return tipoEventoId;}
    public Long getLugarId(){return lugarId;}
    public LocalDate getFecha(){return fecha;}
    public LocalTime getHoraInicio(){return horaInicio;}
    public LocalTime getHoraFin(){return horaFin;}
    public Integer getAforo(){return aforo;}
    public String getResponsableCorreo(){return responsableCorreo;}
    public Instant getFechaCreacion(){return fechaCreacion;}
}
