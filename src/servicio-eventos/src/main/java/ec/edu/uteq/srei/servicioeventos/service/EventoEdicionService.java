package ec.edu.uteq.srei.servicioeventos.service;

import ec.edu.uteq.srei.servicioeventos.dto.EventoRespuesta;
import ec.edu.uteq.srei.servicioeventos.dto.EventoSolicitud;
import ec.edu.uteq.srei.servicioeventos.error.ConflictoEvento;
import ec.edu.uteq.srei.servicioeventos.error.ParametroInvalido;
import ec.edu.uteq.srei.servicioeventos.error.RecursoNoEncontrado;
import ec.edu.uteq.srei.servicioeventos.model.Evento;
import ec.edu.uteq.srei.servicioeventos.model.Lugar;
import ec.edu.uteq.srei.servicioeventos.repository.EventoRepository;
import ec.edu.uteq.srei.servicioeventos.repository.LugarRepository;
import ec.edu.uteq.srei.servicioeventos.repository.TipoEventoRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EventoEdicionService {
    private static final ZoneId ZONA_ECUADOR = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern PATRON_HORA = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final Pattern PATRON_CORREO = Pattern.compile(
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$");

    private final EventoRepository eventoRepository;
    private final TipoEventoRepository tipoEventoRepository;
    private final LugarRepository lugarRepository;

    public EventoEdicionService(
            EventoRepository eventoRepository,
            TipoEventoRepository tipoEventoRepository,
            LugarRepository lugarRepository) {
        this.eventoRepository = eventoRepository;
        this.tipoEventoRepository = tipoEventoRepository;
        this.lugarRepository = lugarRepository;
    }

    public EventoRespuesta actualizar(Long id, EventoSolicitud solicitud) {
        if (id == null || id < 1) {
            throw new ParametroInvalido("id", "Debe ser un entero mayor o igual que 1.");
        }
        if (solicitud == null) {
            throw new ParametroInvalido("solicitud", "Debe enviar los datos del evento.");
        }

        String titulo = validarTexto(solicitud.titulo(), "titulo", 150);
        String descripcion = validarTexto(solicitud.descripcion(), "descripcion", 500);
        validarIdentificador(solicitud.tipoEventoId(), "tipoEventoId");
        validarIdentificador(solicitud.lugarId(), "lugarId");

        LocalDate fecha = parsearFecha(solicitud.fecha());
        LocalTime horaInicio = parsearHora(solicitud.horaInicio(), "horaInicio");
        LocalTime horaFin = parsearHora(solicitud.horaFin(), "horaFin");
        if (!horaFin.isAfter(horaInicio)) {
            throw new ParametroInvalido("horaFin", "La hora de fin debe ser posterior a la hora de inicio.");
        }

        String correo = validarCorreo(solicitud.responsableCorreo());
        if (solicitud.aforo() != null && solicitud.aforo() < 1) {
            throw new ParametroInvalido("aforo", "Debe ser un entero mayor o igual que 1.");
        }

        Evento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontrado("No existe un evento con el identificador " + id + "."));

        if (!"PUBLICADO".equals(evento.getEstado())) {
            throw new ConflictoEvento("El evento " + id + " no está en estado PUBLICADO y no admite actualizaciones.");
        }

        if (!tipoEventoRepository.existsById(solicitud.tipoEventoId())) {
            throw new RecursoNoEncontrado(
                    "No existe un tipo de evento con el identificador " + solicitud.tipoEventoId() + ".");
        }
        Lugar lugar = lugarRepository.findById(solicitud.lugarId())
                .orElseThrow(() -> new RecursoNoEncontrado(
                        "No existe un lugar con el identificador " + solicitud.lugarId() + "."));

        if (!lugar.isAbierto() && solicitud.aforo() == null) {
            throw new ParametroInvalido("aforo", "El aforo es obligatorio para lugares cerrados.");
        }
        if (lugar.isAbierto() && solicitud.aforo() != null) {
            throw new ParametroInvalido("aforo", "Los lugares abiertos no admiten aforo.");
        }

        OffsetDateTime fechaInicio = fecha.atTime(horaInicio).atZone(ZONA_ECUADOR).toOffsetDateTime();
        OffsetDateTime fechaFin = fecha.atTime(horaFin).atZone(ZONA_ECUADOR).toOffsetDateTime();
        if (eventoRepository.existsByLugarIdAndEstadoAndIdNotAndFechaInicioLessThanAndFechaFinGreaterThan(
                solicitud.lugarId(), "PUBLICADO", id, fechaFin, fechaInicio)) {
            throw new ConflictoEvento("Existe otro evento publicado en el mismo lugar y horario.");
        }

        OffsetDateTime ahora = OffsetDateTime.now(ZONA_ECUADOR).truncatedTo(ChronoUnit.MICROS);
        evento.actualizarPublicacion(
                titulo,
                descripcion,
                solicitud.tipoEventoId(),
                solicitud.lugarId(),
                lugar.getNombre(),
                fechaInicio,
                fechaFin,
                solicitud.aforo(),
                correo,
                ahora);

        Evento guardado = eventoRepository.save(evento);
        return EventoRespuesta.de(guardado);
    }

    private void validarIdentificador(Long valor, String campo) {
        if (valor == null || valor < 1) {
            throw new ParametroInvalido(campo, "Debe ser un entero mayor o igual que 1.");
        }
    }

    private String validarTexto(String valor, String campo, int maxLongitud) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty() || limpio.length() > maxLongitud) {
            throw new ParametroInvalido(campo, "Debe tener entre 1 y " + maxLongitud + " caracteres.");
        }
        return limpio;
    }

    private String validarCorreo(String correo) {
        String limpio = correo == null ? "" : correo.trim();
        if (limpio.isEmpty() || limpio.length() > 254 || !PATRON_CORREO.matcher(limpio).matches()) {
            throw new ParametroInvalido("responsableCorreo",
                    "Debe ser un correo electrónico válido de hasta 254 caracteres.");
        }
        return limpio;
    }

    private LocalDate parsearFecha(String valor) {
        if (valor == null || !valor.matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new ParametroInvalido("fecha", "Use una fecha válida con formato yyyy-MM-dd.");
        }
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ex) {
            throw new ParametroInvalido("fecha", "Use una fecha válida con formato yyyy-MM-dd.");
        }
    }

    private LocalTime parsearHora(String valor, String campo) {
        if (valor == null || !PATRON_HORA.matcher(valor).matches()) {
            throw new ParametroInvalido(campo, "Use una hora válida con formato HH:mm.");
        }
        try {
            return LocalTime.parse(valor, FORMATO_HORA);
        } catch (DateTimeParseException ex) {
            throw new ParametroInvalido(campo, "Use una hora válida con formato HH:mm.");
        }
    }
}
