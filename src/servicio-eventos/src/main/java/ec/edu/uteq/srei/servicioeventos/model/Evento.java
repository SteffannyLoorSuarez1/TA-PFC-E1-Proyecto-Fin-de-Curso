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
    @Column(nullable = false)
    private int aforo;
    @Column(nullable = false, length = 30)
    private String estado;
    @Column(name = "dato_prueba", nullable = false)
    private boolean datoPrueba;

    protected Evento() { }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public OffsetDateTime getFechaInicio() { return fechaInicio; }
    public OffsetDateTime getFechaFin() { return fechaFin; }
    public String getUbicacion() { return ubicacion; }
    public int getAforo() { return aforo; }
    public String getEstado() { return estado; }
}
