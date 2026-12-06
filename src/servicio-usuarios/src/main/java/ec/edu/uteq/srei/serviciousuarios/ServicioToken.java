package ec.edu.uteq.srei.serviciousuarios;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ServicioToken {

    private static final Duration DURACION_ACCESO = Duration.ofMinutes(15);
    private static final Duration DURACION_REFRESCO = Duration.ofDays(7);
    private static final String TIPO_REFRESH = "refresh";
    private static final String MENSAJE_TOKEN_INVALIDO = "Token de refresco invalido.";

    private final SecretKey clave;

    public ServicioToken(@Value("${seguridad.jwt.secreto}") String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    public String generarTokenAcceso(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getId().toString())
                .claim("rol", usuario.getRol())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(DURACION_ACCESO)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public String generarTokenRefresco(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getId().toString())
                .claim("tipo", TIPO_REFRESH)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(DURACION_REFRESCO)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public UUID validarTokenRefresco(String token) {
        if (token == null || token.isBlank()) {
            throw new TokenInvalidoException(MENSAJE_TOKEN_INVALIDO);
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String tipo = claims.get("tipo", String.class);
            String subject = claims.getSubject();

            if (!TIPO_REFRESH.equals(tipo)
                    || claims.getExpiration() == null
                    || subject == null || subject.isBlank()) {
                throw new TokenInvalidoException(MENSAJE_TOKEN_INVALIDO);
            }

            return UUID.fromString(subject);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new TokenInvalidoException(MENSAJE_TOKEN_INVALIDO, ex);
        }
    }
}
