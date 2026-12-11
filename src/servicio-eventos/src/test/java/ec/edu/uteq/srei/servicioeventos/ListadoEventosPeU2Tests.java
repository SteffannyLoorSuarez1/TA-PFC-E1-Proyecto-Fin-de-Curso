package ec.edu.uteq.srei.servicioeventos;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="seguridad.jwt.secreto=clave-ficticia-exclusiva-de-pruebas-no-usar-en-despliegue")
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class ListadoEventosPeU2Tests {
    @Container static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18-alpine");
    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",postgres::getJdbcUrl);
        r.add("spring.datasource.username",postgres::getUsername);
        r.add("spring.datasource.password",postgres::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    long tipo, lugar;

    @BeforeEach void catalogos() {
        tipo=jdbc.queryForObject("SELECT min(id) FROM tipos_evento",Long.class);
        lugar=jdbc.queryForObject("SELECT min(id) FROM lugares WHERE tipo_espacio='CERRADO'",Long.class);
    }
    long publicar(String titulo, String inicio, String fin, String estado) {
        return jdbc.queryForObject("""
            INSERT INTO eventos(nombre,descripcion,fecha_inicio,fecha_fin,ubicacion,aforo,estado,dato_prueba,
                propuesta_id,tipo_evento_id,lugar_id,responsable_correo,fecha_publicacion)
            VALUES (?, 'Fixture sintético de integración', ?::timestamptz, ?::timestamptz, 'Lugar ficticio',20,?,true,
                77,?,?, 'fixture@example.com','2026-12-01T09:00:00-05:00') RETURNING id
            """,Long.class,titulo,inicio,fin,estado,tipo,lugar);
    }
    @Test void paginaUnoYDosConservanElOrdenYElEsquema() throws Exception {
        long primero=publicar("Primero","2026-12-15T09:00:00-05:00","2026-12-15T10:00:00-05:00","PUBLICADO");
        long segundo=publicar("Segundo","2026-12-15T09:00:00-05:00","2026-12-15T10:00:00-05:00","PUBLICADO");
        publicar("Oculto","2026-12-15T09:00:00-05:00","2026-12-15T10:00:00-05:00","CANCELADO");
        mvc.perform(get("/api/v1/eventos").param("pagina","1").param("tamano","1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.eventos",hasSize(1)))
            .andExpect(jsonPath("$.eventos[0].id").value(primero))
            .andExpect(jsonPath("$.eventos[0].propuestaId").value(77))
            .andExpect(jsonPath("$.eventos[0].titulo").value("Primero"))
            .andExpect(jsonPath("$.eventos[0].tipoEventoId").value(tipo))
            .andExpect(jsonPath("$.eventos[0].lugarId").value(lugar))
            .andExpect(jsonPath("$.eventos[0].fecha").value("2026-12-15"))
            .andExpect(jsonPath("$.eventos[0].horaInicio").value("09:00"))
            .andExpect(jsonPath("$.eventos[0].horaFin").value("10:00"))
            .andExpect(jsonPath("$.eventos[0].aforo").value(20))
            .andExpect(jsonPath("$.eventos[0].responsableCorreo").value("fixture@example.com"))
            .andExpect(jsonPath("$.eventos[0].estado").value("PUBLICADO"))
            .andExpect(jsonPath("$.eventos[0].fechaPublicacion").isString())
            .andExpect(jsonPath("$.eventos[0].fechaActualizacion").value(nullValue()))
            .andExpect(jsonPath("$.eventos[0].datoPrueba").doesNotExist())
            .andExpect(jsonPath("$.contenido").doesNotExist())
            .andExpect(jsonPath("$.pagina").value(1)).andExpect(jsonPath("$.tamano").value(1))
            .andExpect(jsonPath("$.totalElementos").value(2)).andExpect(jsonPath("$.totalPaginas").value(2));
        mvc.perform(get("/api/v1/eventos").param("pagina","2").param("tamano","1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.eventos[0].id").value(segundo));
    }
    @Test void fechaUsaElDiaDeEcuadorYNoElDiaUtc() throws Exception {
        long id=publicar("Límite local","2026-12-16T04:59:00Z","2026-12-16T05:30:00Z","PUBLICADO");
        publicar("Día siguiente","2026-12-16T05:00:00Z","2026-12-16T06:00:00Z","PUBLICADO");
        mvc.perform(get("/api/v1/eventos").param("fecha","2026-12-15"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.eventos",hasSize(1)))
            .andExpect(jsonPath("$.eventos[0].id").value(id))
            .andExpect(jsonPath("$.eventos[0].fecha").value("2026-12-15"));
    }
    @Test void baseVaciaDevuelve200ConValoresPorDefecto() throws Exception {
        mvc.perform(get("/api/v1/eventos")).andExpect(status().isOk())
            .andExpect(jsonPath("$.eventos",hasSize(0))).andExpect(jsonPath("$.pagina").value(1))
            .andExpect(jsonPath("$.tamano").value(10)).andExpect(jsonPath("$.totalElementos").value(0))
            .andExpect(jsonPath("$.totalPaginas").value(0));
    }
    @Test void paginaMuyGrandeNoDesbordaElOffset() throws Exception {
        publicar("Fixture","2026-12-15T09:00:00-05:00","2026-12-15T10:00:00-05:00","PUBLICADO");
        mvc.perform(get("/api/v1/eventos").param("pagina","2147483647").param("tamano","50"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.eventos",hasSize(0)))
            .andExpect(jsonPath("$.totalElementos").value(1));
    }
    @Test void paginaCeroDevuelveElErrorDelContrato() throws Exception {
        mvc.perform(get("/api/v1/eventos").param("pagina","0"))
            .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.type").value("https://srei.example/problemas/solicitud-invalida"))
            .andExpect(jsonPath("$.title").value("Solicitud inválida"))
            .andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.instance").value("/api/v1/eventos"))
            .andExpect(jsonPath("$.errores[0].campo").value("pagina"));
    }
}
