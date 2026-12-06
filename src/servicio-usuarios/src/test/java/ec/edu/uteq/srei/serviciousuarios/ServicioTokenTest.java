package ec.edu.uteq.srei.serviciousuarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ServicioTokenTest {

    private static final String SECRETO = "clave-secreta-pruebas-servicio-usuarios-32b";
    private final SecretKey clave = Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8));
    private final ServicioToken servicioToken = new ServicioToken(SECRETO);

    private Usuario crearUsuarioPrueba(UUID id, String rol) {
        Usuario usuario = new Usuario(
                "1234567890",
                "Ana",
                "Perez",
                "ana.perez@uteq.edu.ec",
                "$2a$10$hashDePrueba",
                rol
        );
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }

    @Test
    void tokenAccesoContieneSubRolYExpiracionDe15Minutos() {
        UUID idUsuario = UUID.randomUUID();
        Usuario usuario = crearUsuarioPrueba(idUsuario, "DOCENTE");
        Instant antes = Instant.now();

        String token = servicioToken.generarTokenAcceso(usuario);

        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals(idUsuario.toString(), claims.getSubject());
        assertEquals("DOCENTE", claims.get("rol", String.class));
        assertNotNull(claims.getExpiration());

        long segundosHastaExpiracion = Duration.between(antes, claims.getExpiration().toInstant()).toSeconds();
        assertTrue(segundosHastaExpiracion >= 890 && segundosHastaExpiracion <= 905);
    }

    @Test
    void tokenRefrescoContieneSubYTipoRefreshYSinClaimRol() {
        UUID idUsuario = UUID.randomUUID();
        Usuario usuario = crearUsuarioPrueba(idUsuario, "DOCENTE");

        String token = servicioToken.generarTokenRefresco(usuario);

        Claims claims = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals(idUsuario.toString(), claims.getSubject());
        assertEquals("refresh", claims.get("tipo", String.class));
        assertFalse(claims.containsKey("rol"));
        assertEquals(idUsuario, servicioToken.validarTokenRefresco(token));
    }

    @Test
    void tokenRefrescoVencidoOFirmadoConOtraClaveSeRechazan() {
        UUID idUsuario = UUID.randomUUID();
        Instant ahora = Instant.now();

        String tokenVencido = Jwts.builder()
                .subject(idUsuario.toString())
                .claim("tipo", "refresh")
                .issuedAt(Date.from(ahora.minus(Duration.ofDays(8))))
                .expiration(Date.from(ahora.minus(Duration.ofMinutes(5))))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();

        SecretKey otraClave = Keys.hmacShaKeyFor(
                "otra-clave-secreta-distinta-para-pruebas-32b".getBytes(StandardCharsets.UTF_8)
        );
        String tokenOtraClave = Jwts.builder()
                .subject(idUsuario.toString())
                .claim("tipo", "refresh")
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(Duration.ofDays(7))))
                .signWith(otraClave, Jwts.SIG.HS256)
                .compact();

        assertThrows(TokenInvalidoException.class, () -> servicioToken.validarTokenRefresco(tokenVencido));
        assertThrows(TokenInvalidoException.class, () -> servicioToken.validarTokenRefresco(tokenOtraClave));
    }

    @Test
    void tokenAccesoEnValidarTokenRefrescoSeRechaza() {
        UUID idUsuario = UUID.randomUUID();
        Usuario usuario = crearUsuarioPrueba(idUsuario, "COORDINADOR");
        String tokenAcceso = servicioToken.generarTokenAcceso(usuario);

        assertThrows(TokenInvalidoException.class, () -> servicioToken.validarTokenRefresco(tokenAcceso));
    }
}
