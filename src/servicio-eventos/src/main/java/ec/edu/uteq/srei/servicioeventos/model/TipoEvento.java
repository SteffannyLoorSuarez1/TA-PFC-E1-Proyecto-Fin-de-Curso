package ec.edu.uteq.srei.servicioeventos.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tipos_evento")
public class TipoEvento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    protected TipoEvento() { }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
}
