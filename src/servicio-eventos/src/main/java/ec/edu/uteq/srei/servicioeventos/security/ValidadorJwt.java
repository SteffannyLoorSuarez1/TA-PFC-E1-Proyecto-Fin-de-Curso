package ec.edu.uteq.srei.servicioeventos.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ValidadorJwt {
    private final SecretKey clave;

    public ValidadorJwt(@Value("${seguridad.jwt.secreto}") String secreto) {
        clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    public UsuarioAutenticado validar(String token) {
        var firmado = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token);
        Claims claims = firmado.getPayload();
        String rol = claims.get("rol", String.class);
        if (!"HS256".equals(firmado.getHeader().getAlgorithm())
                || claims.getExpiration() == null || claims.getSubject() == null
                || rol == null || rol.isBlank() || claims.containsKey("tipo")) {
            throw new JwtException("Se requiere un JWT de acceso valido.");
        }
        return new UsuarioAutenticado(UUID.fromString(claims.getSubject()), rol);
    }
}
