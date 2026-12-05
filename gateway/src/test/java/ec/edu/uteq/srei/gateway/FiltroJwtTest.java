package ec.edu.uteq.srei.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class FiltroJwtTest {

    private static final String SECRETO = "clave-secreta-pruebas-gateway-srei-32b";
    private final FiltroJwt filtro = new FiltroJwt(SECRETO);

    private String generarToken(String sub, String rol, Instant expiracion, String secretoFirma) {
        SecretKey key = Keys.hmacShaKeyFor(secretoFirma.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(sub)
                .claim("rol", rol)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(expiracion))
                .signWith(key)
                .compact();
    }

    @Test
    void sinTokenResponde401ConProblemDetails() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos").build()
        );

        filtro.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, exchange.getResponse().getHeaders().getContentType());
        assertEquals("Bearer", exchange.getResponse().getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE));
        String body = exchange.getResponse().getBodyAsString().block();
        assertTrue(body.contains("\"status\": 401"));
        assertTrue(body.contains("\"instance\": \"/api/v1/eventos\""));
    }

    @Test
    void tokenConFirmaAlteradaResponde401() {
        String tokenOtroSecreto = generarToken(
                "usr-10", "ORGANIZADOR", Instant.now().plusSeconds(900),
                "otro-secreto-distinto-para-fallar-firma-32b"
        );
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOtroSecreto)
                        .build()
        );

        filtro.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void tokenVencidoResponde401() {
        String tokenVencido = generarToken(
                "usr-10", "ORGANIZADOR", Instant.now().minusSeconds(60), SECRETO
        );
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVencido)
                        .build()
        );

        filtro.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void rutaPublicaPasaSinToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/actuator/health").build()
        );
        AtomicReference<Boolean> continuo = new AtomicReference<>(false);
        GatewayFilterChain chain = ex -> {
            continuo.set(true);
            return Mono.empty();
        };

        filtro.filter(exchange, chain).block();

        assertTrue(continuo.get());
    }

    @Test
    void tokenValidoAgregaCabecerasUsuarioYContinua() {
        String tokenValido = generarToken(
                "usr-42", "ORGANIZADOR", Instant.now().plusSeconds(900), SECRETO
        );
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenValido)
                        .build()
        );
        AtomicReference<ServerWebExchange> exchangeReenviado = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            exchangeReenviado.set(ex);
            return Mono.empty();
        };

        filtro.filter(exchange, chain).block();

        assertEquals("usr-42", exchangeReenviado.get().getRequest().getHeaders().getFirst("X-Usuario-Id"));
        assertEquals("ORGANIZADOR", exchangeReenviado.get().getRequest().getHeaders().getFirst("X-Usuario-Rol"));
    }
}