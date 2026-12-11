package ec.edu.uteq.srei.servicioeventos.error;

import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(ParametroInvalido.class)
    public ResponseEntity<Object> invalido(ParametroInvalido ex, WebRequest request) {
        return errorCampo(ex.getCampo(), ex.getMessage(), request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String campo = ex instanceof MethodArgumentTypeMismatchException e ? e.getName() : "solicitud";
        return errorCampo(campo, "Debe ser un entero del rango admitido.", request);
    }

    @ExceptionHandler(EventoNoEncontrado.class)
    public ResponseEntity<Object> noEncontrado(WebRequest request) {
        return respuesta(HttpStatus.NOT_FOUND, "No se encontró el evento aprobado solicitado.", request);
    }

    @ExceptionHandler(RecursoNoEncontrado.class)
    public ResponseEntity<Object> recursoNoEncontrado(RecursoNoEncontrado ex, WebRequest request) {
        return respuesta(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(ConflictoEvento.class)
    public ResponseEntity<Object> conflictoEvento(ConflictoEvento ex, WebRequest request) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler({DataAccessException.class, CannotCreateTransactionException.class})
    public ResponseEntity<Object> baseNoDisponible(WebRequest request) {
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE, "La base de eventos no está disponible temporalmente.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> inesperado(Exception ex, WebRequest request) {
        logger.error("Error inesperado al atender la solicitud", ex);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "No fue posible completar la solicitud.", request);
    }

    private ResponseEntity<Object> errorCampo(String campo, String mensaje, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revise los parámetros de la solicitud.");
        body.setProperty("errores", List.of(Map.of("campo", campo, "mensaje", mensaje)));
        return createResponseEntity(body, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    private ResponseEntity<Object> respuesta(HttpStatus status, String mensaje, WebRequest request) {
        return createResponseEntity(ProblemDetail.forStatusAndDetail(status, mensaje), new HttpHeaders(), status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            problem.setType(URI.create("about:blank"));
            var peticion = ((ServletWebRequest) request).getRequest();
            if (peticion.getMethod().equals("GET") && peticion.getRequestURI().equals("/api/v1/eventos")) {
                if (status.value() == 400) {
                    problem.setType(URI.create("https://srei.example/problemas/solicitud-invalida"));
                    problem.setTitle("Solicitud inválida");
                } else if (status.value() == 500) {
                    problem.setType(URI.create("https://srei.example/problemas/error-interno"));
                    problem.setTitle("Error interno");
                }
            }
            problem.setInstance(URI.create(((ServletWebRequest) request).getRequest().getRequestURI()));
            if (problem.getDetail() == null) problem.setDetail("No fue posible atender la solicitud.");
            if (status.value() == 400 && (problem.getProperties() == null || !problem.getProperties().containsKey("errores"))) {
                problem.setProperty("errores", List.of(Map.of("campo", "solicitud", "mensaje", "Revise la solicitud.")));
            }
        }
        return super.createResponseEntity(body, headers, status, request);
    }
}
