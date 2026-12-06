package ec.edu.uteq.srei.servicioeventos.error;

public class ParametroInvalido extends RuntimeException {
    private final String campo;
    public ParametroInvalido(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }
    public String getCampo() { return campo; }
}
