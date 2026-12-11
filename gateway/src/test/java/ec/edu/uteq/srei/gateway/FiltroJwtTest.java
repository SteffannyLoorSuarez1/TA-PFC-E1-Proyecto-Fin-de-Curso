package ec.edu.uteq.srei.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.JwtBuilder;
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
        JwtBuilder builder = Jwts.builder()
                .subject(sub)
                .claim("rol", rol)
                .issuedAt(Date.from(Instant.now()))
                .signWith(key);

        if (expiracion != null) {
            builder.expiration(Date.from(expiracion));
        }
        return builder.compact();
    }

    @Test
    void sinTokenResponde401ConProblemDetails() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/borradores").build()
        );

        filtro.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, exchange.getResponse().getHeaders().getContentType());
        assertEquals("Bearer", exchange.getResponse().getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE));
        String body = exchange.getResponse().getBodyAsString().block();
        assertTrue(body.contains("\"status\": 401"));
        assertTrue(body.contains("\"instance\": \"/api/v1/borradores\""));
    }

    @Test
    void listadoPublicoNoRequiereTokenYLimpiaCabeceras() {
        var exchange=MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/eventos")
                .header("X-Usuario-Id","suplantado").header("X-Usuario-Rol","COORDINADOR").build());
        var paso=new java.util.concurrent.atomic.AtomicBoolean();
        filtro.filter(exchange, ex -> {
            paso.set(true);
            assertNull(ex.getRequest().getHeaders().getFirst("X-Usuario-Id"));
            assertNull(ex.getRequest().getHeaders().getFirst("X-Usuario-Rol"));
            return Mono.empty();
        }).block();
        assertTrue(paso.get());
    }

    @Test
    void tokenConFirmaAlteradaResponde401() {
        String tokenOtroSecreto = generarToken(
                "usr-10", "ORGANIZADOR", Instant.now().plusSeconds(900),
                "otro-secreto-distinto-para-fallar-firma-32b"
        );
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos/101")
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
                MockServerHttpRequest.get("/api/v1/eventos/101")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVencido)
                        .build()
        );

        filtro.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void tokenSinExpiracionResponde401() {
        String tokenSinExp = generarToken("usr-10", "ORGANIZADOR", null, SECRETO);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos/101")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenSinExp)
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
    void rutaPublicaEliminaCabecerasUsuarioEntrantes() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/auth/login")
                        .header("X-Usuario-Id", "999")
                        .header("X-Usuario-Rol", "ADMIN")
                        .build()
        );
        AtomicReference<ServerWebExchange> exchangeReenviado = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            exchangeReenviado.set(ex);
            return Mono.empty();
        };

        filtro.filter(exchange, chain).block();

        assertNull(exchangeReenviado.get().getRequest().getHeaders().getFirst("X-Usuario-Id"));
        assertNull(exchangeReenviado.get().getRequest().getHeaders().getFirst("X-Usuario-Rol"));
    }

    @Test
    void tokenValidoAgregaCabecerasUsuarioYContinua() {
        String tokenValido = generarToken(
                "usr-42", "ORGANIZADOR", Instant.now().plusSeconds(900), SECRETO
        );
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/eventos/101")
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