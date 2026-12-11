package ec.edu.uteq.srei.servicioeventos;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "seguridad.jwt.secreto=clave-ficticia-exclusiva-de-pruebas-no-usar-en-despliegue")
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class EventoEdicionPeU2Tests {
    private static final String SECRETO = "clave-ficticia-exclusiva-de-pruebas-no-usar-en-despliegue";

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    long tipoId;
    long lugarCerradoId;
    long lugarAbiertoId;

    @BeforeEach
    void prepararCatalogos() {
        tipoId = jdbc.queryForObject("SELECT min(id) FROM tipos_evento", Long.class);
        lugarCerradoId = jdbc.queryForObject("SELECT min(id) FROM lugares WHERE tipo_espacio = 'CERRADO'", Long.class);
        lugarAbiertoId = jdbc.queryForObject("SELECT min(id) FROM lugares WHERE tipo_espacio = 'ABIERTO'", Long.class);
    }

    String token(String rol) {
        SecretKey key = Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("22222222-2222-4222-8222-222222222222")
                .claim("rol", rol)
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    long insertarEvento(String titulo, String inicio, String fin, Long lugar, Integer aforo, String estado) {
        return jdbc.queryForObject("""
                INSERT INTO eventos(nombre, descripcion, fecha_inicio, fecha_fin, ubicacion, aforo, estado, dato_prueba,
                    propuesta_id, tipo_evento_id, lugar_id, responsable_correo, fecha_publicacion)
                VALUES (?, 'Evento base de prueba', ?::timestamptz, ?::timestamptz, 'Lugar base', ?, ?, true,
                    8, ?, ?, 'docente@uteq.edu.ec', '2026-12-01T11:00:00-05:00') RETURNING id
                """, Long.class, titulo, inicio, fin, aforo, estado, tipoId, lugar);
    }

    String cuerpo(long tipo, long lugar, String fecha, String inicio, String fin, Integer aforo) {
        return """
                {"titulo":"Festival Intercultural","descripcion":"Jornada cultural actualizada",
                 "tipoEventoId":%d,"lugarId":%d,"fecha":"%s","horaInicio":"%s",
                 "horaFin":"%s","aforo":%s,"responsableCorreo":"coord@uteq.edu.ec"}
                """.formatted(tipo, lugar, fecha, inicio, fin, aforo == null ? "null" : aforo.toString());
    }

    @Test
    void actualizaEventoPublicadoYReflejaEnListado() throws Exception {
        long id = insertarEvento("Original", "2026-12-15T09:00:00-05:00", "2026-12-15T11:00:00-05:00",
                lugarCerradoId, 80, "PUBLICADO");

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", "Bearer " + token("COORDINADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarAbiertoId, "2026-12-20", "14:00", "17:00", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.titulo").value("Festival Intercultural"))
                .andExpect(jsonPath("$.lugarId").value(lugarAbiertoId))
                .andExpect(jsonPath("$.fecha").value("2026-12-20"))
                .andExpect(jsonPath("$.horaInicio").value("14:00"))
                .andExpect(jsonPath("$.horaFin").value("17:00"))
                .andExpect(jsonPath("$.aforo").value(nullValue()))
                .andExpect(jsonPath("$.estado").value("PUBLICADO"))
                .andExpect(jsonPath("$.fechaActualizacion").isString());

        mvc.perform(get("/api/v1/eventos").param("fecha", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventos[0].id").value(id))
                .andExpect(jsonPath("$.eventos[0].titulo").value("Festival Intercultural"));
    }

    @Test
    void rechazaSinTokenYConRolDistintoDeCoordinador() throws Exception {
        long id = insertarEvento("Evento", "2026-12-15T09:00:00-05:00", "2026-12-15T11:00:00-05:00",
                lugarCerradoId, 50, "PUBLICADO");
        String body = cuerpo(tipoId, lugarCerradoId, "2026-12-15", "10:00", "12:00", 60);

        mvc.perform(put("/api/v1/eventos/" + id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", "Bearer " + token("DOCENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void validaHorarioInvertidoYAforoSegunTipoDeEspacioCon400() throws Exception {
        long id = insertarEvento("Evento", "2026-12-15T09:00:00-05:00", "2026-12-15T11:00:00-05:00",
                lugarCerradoId, 50, "PUBLICADO");
        String auth = "Bearer " + token("COORDINADOR");

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarCerradoId, "2026-12-15", "14:00", "12:00", 50)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("horaFin"));

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarAbiertoId, "2026-12-15", "10:00", "12:00", 40)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("aforo"));

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarCerradoId, "2026-12-15", "10:00", "12:00", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("aforo"));
    }

    @Test
    void devuelve404CuandoNoExisteEventoTipoOLugar() throws Exception {
        long id = insertarEvento("Evento", "2026-12-15T09:00:00-05:00", "2026-12-15T11:00:00-05:00",
                lugarCerradoId, 50, "PUBLICADO");
        String auth = "Bearer " + token("COORDINADOR");

        mvc.perform(put("/api/v1/eventos/999999")
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarCerradoId, "2026-12-15", "10:00", "12:00", 50)))
                .andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(999999L, lugarCerradoId, "2026-12-15", "10:00", "12:00", 50)))
                .andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/eventos/" + id)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, 999999L, "2026-12-15", "10:00", "12:00", 50)))
                .andExpect(status().isNotFound());
    }

    @Test
    void devuelve409PorEstadoNoPublicadoOPorCruceDeHorario() throws Exception {
        long canceladoId = insertarEvento("Cancelado", "2026-12-15T09:00:00-05:00", "2026-12-15T11:00:00-05:00",
                lugarCerradoId, 50, "CANCELADO");
        long publicadoA = insertarEvento("Evento A", "2026-12-22T09:00:00-05:00", "2026-12-22T12:00:00-05:00",
                lugarCerradoId, 50, "PUBLICADO");
        long publicadoB = insertarEvento("Evento B", "2026-12-22T14:00:00-05:00", "2026-12-22T16:00:00-05:00",
                lugarCerradoId, 50, "PUBLICADO");
        String auth = "Bearer " + token("COORDINADOR");

        mvc.perform(put("/api/v1/eventos/" + canceladoId)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarCerradoId, "2026-12-15", "10:00", "12:00", 50)))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/v1/eventos/" + publicadoB)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarCerradoId, "2026-12-22", "11:00", "13:00", 50)))
                .andExpect(status().isConflict());

        // Actualizar el mismo evento sin chocar con otro si debe permitirse
        mvc.perform(put("/api/v1/eventos/" + publicadoA)
                        .header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(tipoId, lugarCerradoId, "2026-12-22", "09:30", "11:30", 60)))
                .andExpect(status().isOk());
    }

    @Test
    void exigeAforoPresenteAunqueElLugarAbiertoAdmitaNull() throws Exception {
        long id = insertarEvento("Evento", "2026-12-15T09:00:00-05:00", "2026-12-15T11:00:00-05:00",
                lugarAbiertoId, null, "PUBLICADO");
        String completo = cuerpo(tipoId, lugarAbiertoId, "2026-12-20", "14:00", "17:00", null);
        String sinAforo = completo.replace("\"aforo\":null,", "");
        org.assertj.core.api.Assertions.assertThat(sinAforo).doesNotContain("\"aforo\"");
        String auth = "Bearer " + token("COORDINADOR");

        mvc.perform(put("/api/v1/eventos/" + id).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(sinAforo))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(400));

        mvc.perform(put("/api/v1/eventos/" + id).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content(completo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.aforo").value(nullValue()));
    }
}
