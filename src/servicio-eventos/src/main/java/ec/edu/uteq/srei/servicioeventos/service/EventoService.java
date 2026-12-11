package ec.edu.uteq.srei.servicioeventos.service;

import ec.edu.uteq.srei.servicioeventos.dto.*;
import ec.edu.uteq.srei.servicioeventos.error.*;
import ec.edu.uteq.srei.servicioeventos.model.Evento;
import ec.edu.uteq.srei.servicioeventos.repository.EventoRepository;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

@Service
@Transactional(readOnly = true)
public class EventoService {
    private final EventoRepository repository;

    public EventoService(EventoRepository repository) { this.repository = repository; }

    public EventosPaginadosRespuesta listarPublicados(int pagina, int tamano, String fecha) {
        if (pagina < 1) throw new ParametroInvalido("pagina", "Debe ser mayor o igual que 1.");
        if (tamano < 1 || tamano > 50) throw new ParametroInvalido("tamano", "Debe estar entre 1 y 50.");
        java.time.LocalDate dia = null;
        if (fecha != null) {
            try {
                if (!fecha.matches("\\d{4}-\\d{2}-\\d{2}")) throw new java.time.DateTimeException("Formato invalido");
                dia = java.time.LocalDate.parse(fecha);
            } catch (java.time.DateTimeException ex) {
                throw new ParametroInvalido("fecha", "Use una fecha valida AAAA-MM-DD.");
            }
        }
        var zona = java.time.ZoneId.of("America/Guayaquil");
        final var desde = dia == null ? null : dia.atStartOfDay(zona).toOffsetDateTime();
        final var hasta = dia == null ? null : dia.plusDays(1).atStartOfDay(zona).toOffsetDateTime();
        Specification<Evento> filtro = (raiz, consulta, cb) -> {
            var condicion = cb.equal(raiz.get("estado"), "PUBLICADO");
            if (desde != null) {
                condicion = cb.and(condicion, cb.greaterThanOrEqualTo(raiz.get("fechaInicio"), desde),
                        cb.lessThan(raiz.get("fechaInicio"), hasta));
            }
            return condicion;
        };
        if ((long) (pagina - 1) * tamano > Integer.MAX_VALUE) {
            long total = repository.count(filtro);
            return new EventosPaginadosRespuesta(java.util.List.of(), pagina, tamano, total,
                    (int) ((total + tamano - 1) / tamano));
        }
        var resultado = repository.findAll(filtro, PageRequest.of(pagina - 1, tamano,
                Sort.by("fechaInicio").ascending().and(Sort.by("id").ascending())));
        return new EventosPaginadosRespuesta(resultado.map(EventoListado::de).getContent(), pagina, tamano,
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    public PaginaEventos listar(int page, int size, String sort, String desde, String hasta) {
        if (page < 0) throw new ParametroInvalido("page", "Debe ser mayor o igual que 0.");
        if (size < 1 || size > 50) throw new ParametroInvalido("size", "Debe estar entre 1 y 50.");
        String[] orden = sort.split(",", -1);
        if (orden.length != 2 || !(orden[0].equals("id") || orden[0].equals("nombre"))
                || !(orden[1].equals("asc") || orden[1].equals("desc"))) {
            throw new ParametroInvalido("sort", "Use id,asc|desc o nombre,asc|desc.");
        }
        OffsetDateTime inicio = fecha(desde, "desde");
        OffsetDateTime fin = fecha(hasta, "hasta");
        if (inicio != null && fin != null && !fin.isAfter(inicio)) {
            throw new ParametroInvalido("hasta", "Debe ser posterior a desde.");
        }
        Sort ordenamiento = Sort.by(Sort.Direction.fromString(orden[1]), orden[0]);
        if (orden[0].equals("nombre")) ordenamiento = ordenamiento.and(Sort.by("id"));
        Specification<Evento> filtro = (raiz, consulta, cb) -> {
            var condicion = cb.equal(raiz.get("estado"), "APROBADO");
            if (inicio != null) condicion = cb.and(condicion, cb.greaterThanOrEqualTo(raiz.get("fechaInicio"), inicio));
            if (fin != null) condicion = cb.and(condicion, cb.lessThan(raiz.get("fechaInicio"), fin));
            return condicion;
        };
        // Hibernate/JPA representa el offset con int; evitar un 500 por desbordamiento.
        if ((long) page * size > Integer.MAX_VALUE) {
            long total = repository.count(filtro);
            return new PaginaEventos(java.util.List.of(), page, size, total, (int) ((total + size - 1) / size));
        }
        var resultado = repository.findAll(filtro, PageRequest.of(page, size, ordenamiento));
        return new PaginaEventos(resultado.map(EventoResponse::de).getContent(), page, size,
                resultado.getTotalElements(), resultado.getTotalPages());
    }

    public EventoResponse obtener(long id) {
        if (id < 1) throw new ParametroInvalido("id", "Debe ser un entero mayor o igual que 1.");
        return repository.findByIdAndEstado(id, "APROBADO")
                .map(EventoResponse::de).orElseThrow(EventoNoEncontrado::new);
    }

    private OffsetDateTime fecha(String valor, String campo) {
        if (valor == null) return null;
        try {
            if (!valor.matches("(?i)\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:\\d{2})")) {
                throw new DateTimeParseException("Formato RFC 3339 requerido", valor, 0);
            }
            return OffsetDateTime.parse(valor);
        } catch (DateTimeParseException ex) {
            throw new ParametroInvalido(campo, "Use una fecha RFC 3339 con zona horaria.");
        }
    }
}
