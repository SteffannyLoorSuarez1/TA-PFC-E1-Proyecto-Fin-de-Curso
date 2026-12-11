package ec.edu.uteq.srei.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class FiltroJwt implements GlobalFilter, Ordered {

    // Verificar en api/openapi.yaml que las rutas publicas de auth coincidan exactamente
    private static final Set<String> RUTAS_PUBLICAS = Set.of(
            "/actuator/health",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/registro"
    );

    private final SecretKey clave;

    public FiltroJwt(@Value("${seguridad.jwt.secreto}") String secreto) {
        // Exige al menos 32 bytes (256 bits) para HS256; falla al arrancar si es mas corto
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String ruta = exchange.getRequest().getPath().value();

        if (RUTAS_PUBLICAS.contains(ruta)
                || (exchange.getRequest().getMethod() == org.springframework.http.HttpMethod.GET
                    && ruta.equals("/api/v1/eventos"))) {
            ServerHttpRequest requestLimpia = exchange.getRequest()
                    .mutate()
                    .headers(headers -> {
                        headers.remove("X-Usuario-Id");
                        headers.remove("X-Usuario-Rol");
                    })
                    .build();
            return chain.filter(exchange.mutate().request(requestLimpia).build());
        }

        String cabeceraAuth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (cabeceraAuth == null || !cabeceraAuth.startsWith("Bearer ")) {
            return responderNoAutorizado(exchange);
        }

        String token = cabeceraAuth.substring(7).trim();
        if (token.isEmpty()) {
            return responderNoAutorizado(exchange);
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String usuarioId = claims.getSubject();
            String rol = claims.get("rol", String.class);

            if (claims.getExpiration() == null
                    || usuarioId == null || usuarioId.isBlank()
                    || rol == null || rol.isBlank()) {
                return responderNoAutorizado(exchange);
            }

            // Limpia cabeceras entrantes para evitar suplantacion y agrega las validadas
            ServerHttpRequest requestMutada = exchange.getRequest()
                    .mutate()
                    .headers(headers -> {
                        headers.remove("X-Usuario-Id");
                        headers.remove("X-Usuario-Rol");
                        headers.add("X-Usuario-Id", usuarioId);
                        headers.add("X-Usuario-Rol", rol);
                    })
                    .build();

            return chain.filter(exchange.mutate().request(requestMutada).build());
        } catch (JwtException | IllegalArgumentException ex) {
            return responderNoAutorizado(exchange);
        }
    }

    @Override
    public int getOrder() {
        // Corre antes de los filtros de enrutamiento
        return -100;
    }

    private Mono<Void> responderNoAutorizado(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

        String ruta = escaparJson(exchange.getRequest().getPath().value());
        String cuerpoJson = """
                {
                  "type": "about:blank",
                  "title": "Unauthorized",
                  "status": 401,
                  "detail": "Se requiere un token de acceso valido.",
                  "instance": "%s"
                }
                """.formatted(ruta);

        byte[] bytes = cuerpoJson.getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    private String escaparJson(String texto) {
        return texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}