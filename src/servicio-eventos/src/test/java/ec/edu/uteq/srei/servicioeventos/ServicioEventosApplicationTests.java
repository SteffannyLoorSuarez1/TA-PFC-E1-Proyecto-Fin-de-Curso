package ec.edu.uteq.srei.servicioeventos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="seguridad.jwt.secreto=clave-ficticia-exclusiva-de-pruebas-no-usar-en-despliegue")
@AutoConfigureMockMvc(addFilters=false)
@ActiveProfiles("poc")
@Testcontainers
class ServicioEventosApplicationTests {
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

    @Test
    void flywayCreaLaTablaYMarcaLosDatosFicticios() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success", Integer.class)).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos WHERE dato_prueba", Integer.class)).isEqualTo(5);
    }




    @Test
    void detalleAprobado() throws Exception {
        mvc.perform(get("/api/v1/eventos/101"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(101))
            .andExpect(jsonPath("$.aforo").value(120))
            .andExpect(jsonPath("$.fechaInicio").isString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"103", "999"})
    void noRevelaBorradoresNiEventosInexistentes(String id) throws Exception {
        mvc.perform(get("/api/v1/eventos/" + id))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.type").value("about:blank"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.instance").value("/api/v1/eventos/" + id))
            .andExpect(jsonPath("$.detail").isString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"?pagina=0", "?pagina=-1", "?pagina=abc", "?pagina=2147483648",
            "?tamano=0", "?tamano=51", "?tamano=1.5", "?fecha=2026-02-30", "?fecha=texto",
            "?fecha=2026-12-10T00:00:00Z", "?fecha="})
    void parametrosInvalidosTienenProblemDetailsConErrores(String query) throws Exception {
        mvc.perform(get("/api/v1/eventos" + query))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.title").value("Solicitud inválida"))
            .andExpect(jsonPath("$.instance").value("/api/v1/eventos"))
            .andExpect(jsonPath("$.errores", not(empty())))
            .andExpect(jsonPath("$.errores[0].campo").isString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "texto", "999999999999999999999"})
    void idInvalidoNoSeConvierteEn500(String id) throws Exception {
        mvc.perform(get("/api/v1/eventos/" + id))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores[0].campo").value("id"));
    }

    @Test
    void healthIncluyeLaBase() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void conservaLaRutaDePruebaE1ParaElConsumidorExistente() throws Exception {
        mvc.perform(get("/api/eventos/prueba")).andExpect(status().isOk())
            .andExpect(jsonPath("$.datoPrueba").value(true));
    }
}
