package ec.edu.uteq.srei.servicioeventos;

import com.jayway.jsonpath.JsonPath;
import ec.edu.uteq.srei.servicioeventos.model.Borrador;
import ec.edu.uteq.srei.servicioeventos.repository.BorradorRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="seguridad.jwt.secreto=clave-ficticia-exclusiva-de-pruebas-no-usar-en-despliegue")
@AutoConfigureMockMvc
@Import(BasePeU2Tests.RecursoDePrueba.class)
@Testcontainers
class BasePeU2Tests {
    // Clave sintetica para fixtures, no es la clave del entorno local.
    static final String SECRETO="clave-ficticia-exclusiva-de-pruebas-no-usar-en-despliegue";
    @Container static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18-alpine");
    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",postgres::getJdbcUrl);
        r.add("spring.datasource.username",postgres::getUsername);
        r.add("spring.datasource.password",postgres::getPassword);
    }
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired BorradorRepository borradores;

    String token(String rol, Instant expira, String secreto, String tipo) {
        SecretKey key=Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        var b=Jwts.builder().subject("11111111-1111-4111-8111-111111111111")
            .claim("rol",rol).expiration(Date.from(expira));
        if(tipo!=null)b.claim("tipo",tipo);
        return b.signWith(key,Jwts.SIG.HS256).compact();
    }
    String acceso(String rol) {return token(rol,Instant.now().plusSeconds(300),SECRETO,null);}

    private String cuerpoBorrador(String titulo, long tipoEventoId, long lugarId, Integer aforo) {
        return """
                {"titulo":"%s","descripcion":"Jornada academica de prueba",
                 "tipoEventoId":%d,"lugarId":%d,"fecha":"2026-12-20","horaInicio":"09:00",
                 "horaFin":"11:00","aforo":%s,"responsableCorreo":"docente@uteq.edu.ec"}"""
                .formatted(titulo,tipoEventoId,lugarId,aforo==null?"null":aforo);
    }

    @Test void listadoPublicoYHealthNoNecesitanJwt() throws Exception {
        mvc.perform(get("/api/v1/eventos")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
    @Test void conservaDetallePublicoDeAprobadosParaConsultaInternaDeE2() throws Exception {
        long id=jdbc.queryForObject("INSERT INTO eventos(nombre,descripcion,fecha_inicio,fecha_fin,ubicacion,aforo,estado,dato_prueba) "
                +"VALUES ('Fixture E2','Lectura interna','2026-12-15T09:00:00-05:00','2026-12-15T10:00:00-05:00','Lugar ficticio',20,'APROBADO',true) RETURNING id",Long.class);
        mvc.perform(get("/api/v1/eventos/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Fixture E2"));
        mvc.perform(get("/api/v1/eventos/999999999")).andExpect(status().isNotFound());
    }
    @Test void cabecerasSuplantadasNoSustituyenToken() throws Exception {
        mvc.perform(post("/api/v1/propuestas").header("X-Usuario-Id","otro").header("X-Usuario-Rol","DOCENTE"))
          .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate","Bearer"))
          .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
          .andExpect(jsonPath("$.status").value(401)).andExpect(jsonPath("$.instance").value("/api/v1/propuestas"));
    }
    @Test void rechazaFirmaIncorrectaExpiracionYTokenDeRefresco() throws Exception {
        for(String t:List.of("invalido",token("DOCENTE",Instant.now().minusSeconds(60),SECRETO,null),
                token("DOCENTE",Instant.now().plusSeconds(300),"otra-clave-ficticia-de-pruebas-con-al-menos-32-bytes",null),
                token("DOCENTE",Instant.now().plusSeconds(300),SECRETO,"refresh"))) {
            mvc.perform(post("/api/v1/propuestas").header("Authorization","Bearer "+t)).andExpect(status().isUnauthorized());
        }
    }
    @Test void docenteTieneIdentidadFirmadaYAsistenteNoPuedeCrear() throws Exception {
        String claveIdempotencia=UUID.randomUUID().toString();
        String tokenDocente=acceso("DOCENTE");
        String cuerpo="""
                {"titulo":"Seminario intercultural","descripcion":"Jornada academica de prueba",
                 "tipoEventoId":1,"lugarId":1,"fecha":"2026-12-20","horaInicio":"09:00",
                 "horaFin":"11:00","aforo":null,"responsableCorreo":"docente@uteq.edu.ec"}""";
        var respuesta=mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .header("Idempotency-Key",claveIdempotencia)
                .header("X-Usuario-Id","suplantacion").header("X-Usuario-Rol","COORDINADOR")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
          .andExpect(status().isCreated())
          .andExpect(header().string("Location",org.hamcrest.Matchers.matchesPattern("/api/v1/borradores/\\d+")))
          .andExpect(jsonPath("$.id").isNumber())
          .andExpect(jsonPath("$.titulo").value("Seminario intercultural"))
          .andExpect(jsonPath("$.descripcion").value("Jornada academica de prueba"))
          .andExpect(jsonPath("$.tipoEventoId").value(1))
          .andExpect(jsonPath("$.lugarId").value(1))
          .andExpect(jsonPath("$.fecha").value("2026-12-20"))
          .andExpect(jsonPath("$.horaInicio").value("09:00"))
          .andExpect(jsonPath("$.horaFin").value("11:00"))
          .andExpect(jsonPath("$.aforo").value(org.hamcrest.Matchers.nullValue()))
          .andExpect(jsonPath("$.responsableCorreo").value("docente@uteq.edu.ec"))
          .andExpect(jsonPath("$.fechaCreacion").isString())
          .andReturn().getResponse();
        long creadoId=Long.parseLong(respuesta.getHeader("Location").replace("/api/v1/borradores/",""));
        assertThat(borradores.findByIdAndPropietarioId(creadoId,UUID.fromString("11111111-1111-4111-8111-111111111111"))).isPresent();
        String fechaCreacionInicial=JsonPath.read(respuesta.getContentAsString(),"$.fechaCreacion");
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .header("Idempotency-Key",claveIdempotencia)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
          .andExpect(status().isOk())
          .andExpect(header().doesNotExist("Location"))
          .andExpect(jsonPath("$.id").value(Math.toIntExact(creadoId)))
          .andExpect(jsonPath("$.fechaCreacion").value(fechaCreacionInicial));
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+acceso("ASISTENTE"))
                .header("Idempotency-Key",UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
          .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }
    @Test void rechazaTipoEventoInexistenteCon404() throws Exception {
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+acceso("DOCENTE"))
                .header("Idempotency-Key",UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Tipo inexistente",999999L,1L,null)))
          .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }
    @Test void rechazaLugarInexistenteCon404() throws Exception {
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+acceso("DOCENTE"))
                .header("Idempotency-Key",UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Lugar inexistente",1L,999999L,null)))
          .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }
    @Test void validaReglaDeAforoSegunTipoDeEspacioCon400() throws Exception {
        String tokenDocente=acceso("DOCENTE");
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .header("Idempotency-Key",UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Espacio abierto con aforo",1L,1L,50)))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
          .andExpect(jsonPath("$.errores[0].campo").value("aforo"));
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .header("Idempotency-Key",UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Espacio cerrado sin aforo",1L,3L,null)))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
          .andExpect(jsonPath("$.errores[0].campo").value("aforo"));
    }
    @Test void rechazaFaltaDeIdempotencyKeyYClaveRepetidaConDistintoCuerpoCon400() throws Exception {
        String tokenDocente=acceso("DOCENTE");
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Sin clave idempotencia",1L,1L,null)))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
          .andExpect(jsonPath("$.errores[0].campo").value("Idempotency-Key"));
        String claveRepetida=UUID.randomUUID().toString();
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .header("Idempotency-Key",claveRepetida)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Borrador original idempotencia",1L,1L,null)))
          .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/borradores")
                .header("Authorization","Bearer "+tokenDocente)
                .header("Idempotency-Key",claveRepetida)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpoBorrador("Borrador modificado idempotencia",1L,1L,null)))
          .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
          .andExpect(jsonPath("$.errores[0].campo").value("Idempotency-Key"));
    }

    @Test void identidadDePruebaProcedeDelJwtAunqueSeSuplantenCabeceras() throws Exception {
        mvc.perform(post("/api/v1/propuestas").header("Authorization","Bearer "+acceso("DOCENTE"))
                .header("X-Usuario-Id","suplantacion").header("X-Usuario-Rol","COORDINADOR"))
          .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("11111111-1111-4111-8111-111111111111"));
        mvc.perform(post("/api/v1/propuestas").header("Authorization","Bearer "+acceso("ASISTENTE")))
          .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }
    @Test void modificacionExigeCoordinador() throws Exception {
        long tipo=jdbc.queryForObject("SELECT min(id) FROM tipos_evento",Long.class);
        long lugar=jdbc.queryForObject("SELECT min(id) FROM lugares WHERE tipo_espacio='CERRADO'",Long.class);
        long eventoId=jdbc.queryForObject("INSERT INTO eventos(nombre,descripcion,fecha_inicio,fecha_fin,ubicacion,aforo,estado,dato_prueba,"
                +"propuesta_id,tipo_evento_id,lugar_id,responsable_correo,fecha_publicacion) "
                +"VALUES ('Evento inicial','Descripcion inicial','2026-12-18T09:00:00-05:00','2026-12-18T11:00:00-05:00','Sala',50,'PUBLICADO',true,"
                +"8,?,?,'docente@uteq.edu.ec','2026-12-01T11:00:00-05:00') RETURNING id",Long.class,tipo,lugar);
        String cuerpo="""
                {"titulo":"Evento actualizado","descripcion":"Nueva jornada intercultural",
                 "tipoEventoId":%d,"lugarId":%d,"fecha":"2026-12-19","horaInicio":"10:00",
                 "horaFin":"13:00","aforo":120,"responsableCorreo":"coordinador@uteq.edu.ec"}""".formatted(tipo,lugar);
        mvc.perform(put("/api/v1/eventos/"+eventoId).header("Authorization","Bearer "+acceso("DOCENTE"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
          .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/eventos/"+eventoId).header("Authorization","Bearer "+acceso("COORDINADOR"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.id").value(eventoId))
          .andExpect(jsonPath("$.titulo").value("Evento actualizado"))
          .andExpect(jsonPath("$.estado").value("PUBLICADO"))
          .andExpect(jsonPath("$.fechaActualizacion").isString());
    }
    @Test void repositorioConservaPropiedadYClaveIdempotente() {
        long tipo=jdbc.queryForObject("INSERT INTO tipos_evento(nombre) VALUES ('Fixture sintetico') RETURNING id",Long.class);
        long lugar=jdbc.queryForObject("INSERT INTO lugares(nombre,tipo_espacio) VALUES ('Lugar ficticio','CERRADO') RETURNING id",Long.class);
        UUID owner=UUID.randomUUID(),key=UUID.randomUUID();
        Borrador b=borradores.saveAndFlush(new Borrador(owner,key,"a".repeat(64),"Titulo ficticio","Descripcion fixture",tipo,lugar,
                LocalDate.of(2026,12,15),LocalTime.of(9,0),LocalTime.of(10,0),20,"fixture@example.com"));
        assertThat(b.getFechaCreacion()).isNotNull();
        assertThat(borradores.findByIdAndPropietarioId(b.getId(),UUID.randomUUID())).isEmpty();
        assertThat(borradores.findByIdAndPropietarioId(b.getId(),owner)).isPresent();
        assertThat(borradores.findByPropietarioIdAndIdempotencyKey(owner,key)).get().extracting(Borrador::getId).isEqualTo(b.getId());
        assertThatThrownBy(()->borradores.saveAndFlush(new Borrador(owner,key,"a".repeat(64),"Duplicado","Descripcion fixture",tipo,lugar,
                LocalDate.of(2026,12,15),LocalTime.of(9,0),LocalTime.of(10,0),20,"fixture@example.com")))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    // Controladores SOLO del contexto de prueba: no implementan endpoints de otros integrantes.
    @RestController static class RecursoDePrueba {
        @PostMapping("/api/v1/propuestas") Map<String,String> identidad(java.security.Principal p) {return Map.of("id",p.getName());}
    }
}
