package ec.edu.uteq.srei.servicioeventos.model;

import jakarta.persistence.*;

@Entity
@Table(name = "lugares")
public class Lugar {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String nombre;
    @Column(name = "tipo_espacio", nullable = false, length = 10)
    private String tipoEspacio;

    protected Lugar() { }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getTipoEspacio() { return tipoEspacio; }
    public boolean isAbierto() { return "ABIERTO".equalsIgnoreCase(tipoEspacio); }
}
