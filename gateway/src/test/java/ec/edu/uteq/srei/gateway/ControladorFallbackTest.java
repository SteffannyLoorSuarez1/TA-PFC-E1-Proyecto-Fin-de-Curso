package ec.edu.uteq.srei.gateway;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.netty.channel.ConnectTimeoutException;
import io.netty.handler.timeout.ReadTimeoutException;
import java.net.ConnectException;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;

class ControladorFallbackTest {

    private final ControladorFallback controlador = new ControladorFallback();

    private WebTestClient clienteConAtributos(Throwable excepcion, String rutaOriginal) {
        return WebTestClient.bindToController(controlador)
                .webFilter((exchange, chain) -> {
                    if (excepcion != null) {
                        exchange.getAttributes().put(
                                ServerWebExchangeUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR,
                                excepcion
                        );
                    }
                    if (rutaOriginal != null) {
                        Set<URI> urlsOriginales = new LinkedHashSet<>();
                        urlsOriginales.add(URI.create("http://localhost:8000" + rutaOriginal));
                        exchange.getAttributes().put(
                                ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR,
                                urlsOriginales
                        );
                    }
                    return chain.filter(exchange);
                })
                .build();
    }

    @Test
    void timeoutDeTimeLimiterResponde504ConProblemDetails() {
        WebTestClient client = clienteConAtributos(
                new TimeoutException("Did not observe any item or terminal signal within 2000ms"),
                "/api/v1/eventos"
        );

        client.get()
                .uri("/fallback/eventos")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.GATEWAY_TIMEOUT)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Gateway Timeout")
                .jsonPath("$.status").isEqualTo(504)
                .jsonPath("$.detail").value(detail -> ((String) detail).contains("eventos"))
                .jsonPath("$.instance").isEqualTo("/api/v1/eventos");
    }

    @Test
    void timeoutDeLecturaNettyEnvueltoResponde504ConProblemDetails() {
        WebTestClient client = clienteConAtributos(
                new RuntimeException("Error de lectura", ReadTimeoutException.INSTANCE),
                "/api/v1/inscripciones/15"
        );

        client.post()
                .uri("/fallback/consulta")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.GATEWAY_TIMEOUT)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Gateway Timeout")
                .jsonPath("$.status").isEqualTo(504)
                .jsonPath("$.detail").value(detail -> ((String) detail).contains("consulta"))
                .jsonPath("$.instance").isEqualTo("/api/v1/inscripciones/15");
    }

    @Test
    void responseStatusException504Responde504() {
        WebTestClient client = clienteConAtributos(
                new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Response took longer than timeout: PT1.8S"),
                "/api/v1/eventos"
        );

        client.get()
                .uri("/fallback/eventos")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.GATEWAY_TIMEOUT)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Gateway Timeout")
                .jsonPath("$.status").isEqualTo(504)
                .jsonPath("$.detail").value(detail -> {
                    String texto = (String) detail;
                    org.junit.jupiter.api.Assertions.assertTrue(texto.contains("eventos"));
                    org.junit.jupiter.api.Assertions.assertTrue(texto.contains("excedio el tiempo de espera"));
                })
                .jsonPath("$.instance").isEqualTo("/api/v1/eventos");
    }

    @Test
    void servicioCaidoConnectExceptionResponde503ConProblemDetails() {
        WebTestClient client = clienteConAtributos(
                new ConnectException("Connection refused"),
                "/api/v1/usuarios/perfil"
        );

        client.get()
                .uri("/fallback/usuarios")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Service Unavailable")
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.detail").value(detail -> ((String) detail).contains("usuarios"))
                .jsonPath("$.instance").isEqualTo("/api/v1/usuarios/perfil");
    }

    @Test
    void connectTimeoutExceptionResponde503ConProblemDetails() {
        WebTestClient client = clienteConAtributos(
                new ConnectTimeoutException("connection timed out"),
                "/api/v1/auth/login"
        );

        client.post()
                .uri("/fallback/usuarios")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Service Unavailable")
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.instance").isEqualTo("/api/v1/auth/login");
    }

    @Test
    void circuitoAbiertoResponde503ConProblemDetails() {
        CallNotPermittedException circuitoAbierto =
                CallNotPermittedException.createCallNotPermittedException(
                        CircuitBreaker.ofDefaults("servicio-eventos")
                );
        WebTestClient client = clienteConAtributos(circuitoAbierto, "/api/v1/eventos/1");

        client.delete()
                .uri("/fallback/eventos")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Service Unavailable")
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.instance").isEqualTo("/api/v1/eventos/1");
    }

    @Test
    void sinExcepcionNiUrlOriginalUsaFallbackDeRutaYResponde503() {
        WebTestClient client = clienteConAtributos(null, null);

        client.put()
                .uri("/fallback/consulta")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.type").isEqualTo("about:blank")
                .jsonPath("$.title").isEqualTo("Service Unavailable")
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.instance").isEqualTo("/fallback/consulta");
    }
}
