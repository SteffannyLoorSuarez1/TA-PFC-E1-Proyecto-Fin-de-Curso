package ec.edu.uteq.srei.servicioeventos.error;

public class ConflictoEvento extends RuntimeException {
    public ConflictoEvento(String mensaje) {
        super(mensaje);
    }
}
