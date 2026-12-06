package ec.edu.uteq.srei.serviciousuarios;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ManejadorErrores {

    private static final URI TIPO_ABOUT_BLANK = URI.create("about:blank");

    @ExceptionHandler(ConflictoUsuarioException.class)
    public ResponseEntity<ProblemDetail> manejarConflictoUsuario(
            ConflictoUsuarioException ex,
            HttpServletRequest peticion) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage(), peticion);
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ProblemDetail> manejarCredencialesInvalidas(
            CredencialesInvalidasException ex,
            HttpServletRequest peticion) {
        return construirRespuesta(HttpStatus.UNAUTHORIZED, ex.getMessage(), peticion);
    }

    @ExceptionHandler(TokenInvalidoException.class)
    public ResponseEntity<ProblemDetail> manejarTokenInvalido(
            TokenInvalidoException ex,
            HttpServletRequest peticion) {
        return construirRespuesta(HttpStatus.UNAUTHORIZED, ex.getMessage(), peticion);
    }

    private ResponseEntity<ProblemDetail> construirRespuesta(
            HttpStatus estado,
            String mensaje,
            HttpServletRequest peticion) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, mensaje);
        problema.setTitle(estado.getReasonPhrase());
        problema.setType(TIPO_ABOUT_BLANK);
        problema.setInstance(URI.create(peticion.getRequestURI()));

        return ResponseEntity.status(estado)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }
}
