package ec.edu.uteq.srei.servicioeventos.controller;

import ec.edu.uteq.srei.servicioeventos.dto.*;
import ec.edu.uteq.srei.servicioeventos.security.UsuarioAutenticado;
import ec.edu.uteq.srei.servicioeventos.service.BorradorService;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/borradores")
public class BorradorController {
    private final BorradorService service;

    public BorradorController(BorradorService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<BorradorRespuesta> crear(
            UsuarioAutenticado usuario,
            @RequestHeader(value = "Idempotency-Key", required = false) String clave,
            @RequestBody(required = false) BorradorSolicitud solicitud) {
        var resultado = service.crear(usuario == null ? null : usuario.id(), clave, solicitud);
        if (resultado.creado()) {
            return ResponseEntity.created(URI.create("/api/v1/borradores/" + resultado.borrador().id()))
                    .body(resultado.borrador());
        }
        return ResponseEntity.ok(resultado.borrador());
    }
}
