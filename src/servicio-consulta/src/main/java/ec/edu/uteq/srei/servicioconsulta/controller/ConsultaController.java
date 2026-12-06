package ec.edu.uteq.srei.servicioconsulta.controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ProblemDetail;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClientException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import org.springframework.web.client.HttpClientErrorException;
import java.time.Duration;
import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/consultas")
public class ConsultaController {

    private final RestClient cliente;


    public ConsultaController(
            @Value("${servicio.eventos.url}") String urlProveedor,
            @Value("${servicio.eventos.timeout-conexion-ms}") int timeoutConexion,
            @Value("${servicio.eventos.timeout-respuesta-ms}") int timeoutRespuesta) {


        SimpleClientHttpRequestFactory fabrica =
                new SimpleClientHttpRequestFactory();

        fabrica.setConnectTimeout(Duration.ofMillis(timeoutConexion));
        fabrica.setReadTimeout(Duration.ofMillis(timeoutRespuesta));

        this.cliente = RestClient.builder()
                .baseUrl(urlProveedor)
                .requestFactory(fabrica)
                .build();
    }

    public record EventoConsultado(
            Long id,
            String nombre,
            String descripcion,
            OffsetDateTime fechaInicio,
            OffsetDateTime fechaFin,
            String ubicacion,
            int aforo,
            String estado) {
    }

    @GetMapping("/evento/{id}")
    public ResponseEntity<?> consultarEvento(@PathVariable Long id) {

        if (id <= 0) {
            return error(HttpStatus.BAD_REQUEST,
                    "Identificador invalido",
                    "El identificador debe ser positivo.");
        }

        EventoConsultado evento;

        try {
            evento = cliente.get()
                    .uri("/api/v1/eventos/{id}", id)
                    .retrieve()
                    .body(EventoConsultado.class);

        } catch (HttpClientErrorException.NotFound excepcion) {
            return error(HttpStatus.NOT_FOUND,
                    "Evento no encontrado",
                    "El evento no existe o no esta publicado.");

        } catch (RestClientException excepcion) {
            return error(HttpStatus.SERVICE_UNAVAILABLE,
                    "Servicio no disponible",
                    "No fue posible consultar el servicio de eventos.");
        }

        if (evento == null) {
            return error(HttpStatus.SERVICE_UNAVAILABLE,
                    "Respuesta vacia",
                    "El proveedor no devolvio informacion.");
        }

        return ResponseEntity.ok(evento);
    }

    private ResponseEntity<ProblemDetail> error(
            HttpStatus estado, String titulo, String detalle) {

        ProblemDetail problema =
                ProblemDetail.forStatusAndDetail(estado, detalle);

        problema.setTitle(titulo);

        return ResponseEntity.status(estado).body(problema);
    }
}
