package ec.edu.uteq.srei.servicioconsulta.controller;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ConsultaControllerTest {

    private HttpServer servidor;
    private ConsultaController controlador;

    @BeforeEach
    void preparar() throws IOException {
        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);

        servidor.start();

        String url = "http://127.0.0.1:"
                + servidor.getAddress().getPort();

        controlador = new ConsultaController(url, 500, 1000);
    }

    @AfterEach
    void finalizar() {
        servidor.stop(0);
    }

    @Test
    void consultarEventoExistente() {
        String json = """
                {
                    "id": 101,
                    "nombre": "Festival intercultural",
                    "descripcion": "Evento cultural",
                    "fechaInicio": "2026-12-10T09:00:00-05:00",
                    "fechaFin": "2026-12-10T12:00:00-05:00",
                    "ubicacion": "UTEQ",
                    "aforo": 100,
                    "estado": "APROBADO"
                }
                """;

        prepararRespuesta(101L, 200, json);

        ResponseEntity<?> respuesta =
                controlador.consultarEvento(101L);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());

        var evento = assertInstanceOf(
                ConsultaController.EventoConsultado.class,
                respuesta.getBody());

        assertEquals(101L, evento.id());
        assertEquals("Festival intercultural", evento.nombre());
        assertEquals("APROBADO", evento.estado());
        assertEquals(100, evento.aforo());
    }

    @Test
    void rechazarIdentificadorInvalido() {
        ResponseEntity<?> respuesta =
                controlador.consultarEvento(-1L);

        comprobarError(respuesta, HttpStatus.BAD_REQUEST);
    }

    @Test
    void rechazarIdentificadorCero() {
        ResponseEntity<?> respuesta =
                controlador.consultarEvento(0L);

        comprobarError(respuesta, HttpStatus.BAD_REQUEST);
    }

    @Test
    void consultarEventoInexistente() {
        prepararRespuesta(999L, 404, "");

        ResponseEntity<?> respuesta =
                controlador.consultarEvento(999L);

        comprobarError(respuesta, HttpStatus.NOT_FOUND);
    }

    @Test
    void detectarRespuestaVacia() {
        prepararRespuesta(101L, 200, "");

        ResponseEntity<?> respuesta =
                controlador.consultarEvento(101L);

        comprobarError(respuesta,
                HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void detectarErrorDelProveedor() {
        prepararRespuesta(101L, 500, "");

        ResponseEntity<?> respuesta =
                controlador.consultarEvento(101L);

        comprobarError(respuesta,
                HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void detectarProveedorNoDisponible() {
        servidor.stop(0);

        ResponseEntity<?> respuesta =
                controlador.consultarEvento(101L);

        comprobarError(respuesta,
                HttpStatus.SERVICE_UNAVAILABLE);
    }

    private void comprobarError(
            ResponseEntity<?> respuesta, HttpStatus estado) {

        assertEquals(estado, respuesta.getStatusCode());

        ProblemDetail problema = assertInstanceOf(
                ProblemDetail.class, respuesta.getBody());

        assertEquals(estado.value(), problema.getStatus());
        assertNotNull(problema.getTitle());
        assertNotNull(problema.getDetail());
    }

    private void prepararRespuesta(
            Long id, int estado, String contenido) {

        servidor.createContext("/api/v1/eventos/" + id,
                intercambio -> {

                    byte[] datos = contenido.getBytes(
                            StandardCharsets.UTF_8);

                    intercambio.getResponseHeaders().set(
                            "Content-Type", "application/json");

                    intercambio.sendResponseHeaders(
                            estado, datos.length == 0
                                    ? -1 : datos.length);

                    if (datos.length > 0) {
                        intercambio.getResponseBody().write(datos);
                    }

                    intercambio.close();
                });
    }
}
