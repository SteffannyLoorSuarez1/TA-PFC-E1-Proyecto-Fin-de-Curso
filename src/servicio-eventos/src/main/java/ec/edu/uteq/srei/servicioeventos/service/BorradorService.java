package ec.edu.uteq.srei.servicioeventos.service;

import ec.edu.uteq.srei.servicioeventos.dto.*;
import ec.edu.uteq.srei.servicioeventos.error.*;
import ec.edu.uteq.srei.servicioeventos.model.*;
import ec.edu.uteq.srei.servicioeventos.repository.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BorradorService {
    private static final Pattern PATRON_UUID = Pattern.compile(
            "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final Pattern PATRON_CORREO = Pattern.compile(
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}$");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final BorradorRepository borradorRepository;
    private final TipoEventoRepository tipoEventoRepository;
    private final LugarRepository lugarRepository;

    public BorradorService(BorradorRepository borradorRepository,
            TipoEventoRepository tipoEventoRepository,
            LugarRepository lugarRepository) {
        this.borradorRepository = borradorRepository;
        this.tipoEventoRepository = tipoEventoRepository;
        this.lugarRepository = lugarRepository;
    }

    public record ResultadoCreacion(BorradorRespuesta borrador, boolean creado) {}

    public ResultadoCreacion crear(UUID propietarioId, String claveTexto, BorradorSolicitud solicitud) {
        if (propietarioId == null) {
            throw new ParametroInvalido("propietarioId", "Se requiere un usuario autenticado.");
        }
        UUID claveUuid = parsearUuid(claveTexto);

        if (solicitud == null) {
            throw new ParametroInvalido("solicitud", "Debe enviar los datos del borrador.");
        }
        String titulo = validarTexto(solicitud.titulo(), "titulo", 150);
        String descripcion = validarTexto(solicitud.descripcion(), "descripcion", 500);
        if (solicitud.tipoEventoId() == null || solicitud.tipoEventoId() < 1) {
            throw new ParametroInvalido("tipoEventoId", "Debe ser un entero mayor o igual que 1.");
        }
        if (solicitud.lugarId() == null || solicitud.lugarId() < 1) {
            throw new ParametroInvalido("lugarId", "Debe ser un entero mayor o igual que 1.");
        }
        LocalDate fecha = parsearFecha(solicitud.fecha());
        LocalTime horaInicio = parsearHora(solicitud.horaInicio(), "horaInicio");
        LocalTime horaFin = parsearHora(solicitud.horaFin(), "horaFin");
        if (!horaFin.isAfter(horaInicio)) {
            throw new ParametroInvalido("horaFin", "Debe ser posterior a horaInicio.");
        }
        if (solicitud.responsableCorreo() == null || solicitud.responsableCorreo().isBlank()
                || solicitud.responsableCorreo().length() > 254
                || !PATRON_CORREO.matcher(solicitud.responsableCorreo()).matches()) {
            throw new ParametroInvalido("responsableCorreo",
                    "Debe ser un correo electrónico válido de hasta 254 caracteres.");
        }
        if (solicitud.aforo() != null && solicitud.aforo() < 1) {
            throw new ParametroInvalido("aforo", "Debe ser un entero mayor o igual que 1.");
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

        String huella = huellaSha256(solicitud.toString());
        var existente = borradorRepository.findByPropietarioIdAndIdempotencyKey(propietarioId, claveUuid);
        if (existente.isPresent()) {
            Borrador borradorExistente = existente.get();
            if (borradorExistente.getSolicitudSha256().equals(huella)) {
                return new ResultadoCreacion(BorradorRespuesta.de(borradorExistente), false);
            }
            throw new ParametroInvalido("Idempotency-Key", "La clave ya se usó con un cuerpo distinto.");
        }

        Borrador nuevo = new Borrador(propietarioId, claveUuid, huella, titulo, descripcion,
                solicitud.tipoEventoId(), solicitud.lugarId(), fecha, horaInicio, horaFin,
                solicitud.aforo(), solicitud.responsableCorreo());
        Borrador guardado = borradorRepository.save(nuevo);
        return new ResultadoCreacion(BorradorRespuesta.de(guardado), true);
    }

    private UUID parsearUuid(String claveTexto) {
        if (claveTexto == null || claveTexto.isBlank()) {
            throw new ParametroInvalido("Idempotency-Key", "Debe enviar una clave UUID válida.");
        }
        String limpia = claveTexto.trim();
        if (!PATRON_UUID.matcher(limpia).matches()) {
            throw new ParametroInvalido("Idempotency-Key", "Debe ser un UUID válido.");
        }
        try {
            return UUID.fromString(limpia);
        } catch (IllegalArgumentException ex) {
            throw new ParametroInvalido("Idempotency-Key", "Debe ser un UUID válido.");
        }
    }

    private String validarTexto(String valor, String campo, int maxLongitud) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty() || limpio.length() > maxLongitud) {
            throw new ParametroInvalido(campo, "Debe tener entre 1 y " + maxLongitud + " caracteres.");
        }
        return limpio;
    }

    private LocalDate parsearFecha(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ParametroInvalido("fecha", "Use una fecha válida con formato yyyy-MM-dd.");
        }
        try {
            if (!valor.matches("\\d{4}-\\d{2}-\\d{2}")) {
                throw new DateTimeParseException("Formato yyyy-MM-dd requerido", valor, 0);
            }
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ex) {
            throw new ParametroInvalido("fecha", "Use una fecha válida con formato yyyy-MM-dd.");
        }
    }

    private LocalTime parsearHora(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ParametroInvalido(campo, "Use una hora válida con formato HH:mm.");
        }
        try {
            return LocalTime.parse(valor, FORMATO_HORA);
        } catch (DateTimeParseException ex) {
            throw new ParametroInvalido(campo, "Use una hora válida con formato HH:mm.");
        }
    }

    private String huellaSha256(String contenido) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(contenido.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible.", ex);
        }
    }
}
