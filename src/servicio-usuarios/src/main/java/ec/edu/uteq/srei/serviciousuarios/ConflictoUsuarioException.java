package ec.edu.uteq.srei.serviciousuarios;

public class ConflictoUsuarioException extends RuntimeException {

    public static final String MENSAJE_POR_DEFECTO = "La cedula o el correo ya estan registrados.";

    public ConflictoUsuarioException() {
        super(MENSAJE_POR_DEFECTO);
    }

    public ConflictoUsuarioException(String message) {
        super(message);
    }

    public ConflictoUsuarioException(String message, Throwable cause) {
        super(message, cause);
    }
}
