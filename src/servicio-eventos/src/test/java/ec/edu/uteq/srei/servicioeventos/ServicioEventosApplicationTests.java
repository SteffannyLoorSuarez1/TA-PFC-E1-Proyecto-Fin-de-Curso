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
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success", Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM eventos WHERE dato_prueba", Integer.class)).isEqualTo(4);
    }

    @Test
    void paginaConTotalYDesempateSinExponerDatosInternos() throws Exception {
        mvc.perform(get("/api/v1/eventos").param("page", "1").param("size", "1").param("sort", "nombre,asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.contenido", hasSize(1)))
            .andExpect(jsonPath("$.contenido[0].id").value(102))
            .andExpect(jsonPath("$.contenido[0].estado").value("APROBADO"))
            .andExpect(jsonPath("$.contenido[0].datoPrueba").doesNotExist())
            .andExpect(jsonPath("$.pagina").value(1))
            .andExpect(jsonPath("$.tamanio").value(1))
            .andExpect(jsonPath("$.totalElementos").value(3))
            .andExpect(jsonPath("$.totalPaginas").value(3));
    }

    @Test
    void fechasComparadasComoInstantesConLimiteSuperiorExclusivo() throws Exception {
        mvc.perform(get("/api/v1/eventos")
                .param("desde", "2026-12-10T14:00:00Z").param("hasta", "2026-12-10T15:00:00Z"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.contenido", hasSize(1)))
            .andExpect(jsonPath("$.contenido[0].id").value(101))
            .andExpect(jsonPath("$.totalElementos").value(1));
    }

    @Test
    void paginaFueraDelTotalYFechaSinCoincidenciasDevuelven200() throws Exception {
        mvc.perform(get("/api/v1/eventos").param("page", "2147483647").param("size", "50"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.contenido", hasSize(0)))
            .andExpect(jsonPath("$.totalElementos").value(3));
        mvc.perform(get("/api/v1/eventos").param("desde", "2030-01-01T00:00:00Z"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.contenido", hasSize(0)))
            .andExpect(jsonPath("$.totalElementos").value(0))
            .andExpect(jsonPath("$.totalPaginas").value(0));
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
    @ValueSource(strings = {"?page=-1", "?page=abc", "?size=0", "?size=51", "?size=1.5",
            "?sort=estado,asc", "?sort=nombre,ASC", "?desde=2026-12-10T09:00:00",
            "?desde=no-es-fecha", "?desde=2026-12-10T14:00Z",
            "?desde=2026-12-10T15:00:00Z&hasta=2026-12-10T14:00:00Z",
            "?desde=2026-12-10T14:00:00Z&hasta=2026-12-10T14:00:00Z"})
    void parametrosInvalidosTienenProblemDetailsConErrores(String query) throws Exception {
        mvc.perform(get("/api/v1/eventos" + query))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.title").value("Bad Request"))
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
