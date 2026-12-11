package ec.edu.uteq.srei.servicioeventos.controller;

import ec.edu.uteq.srei.servicioeventos.dto.EventoRespuesta;
import ec.edu.uteq.srei.servicioeventos.dto.EventoSolicitud;
import ec.edu.uteq.srei.servicioeventos.service.EventoEdicionService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/eventos")
public class EventoEdicionController {
    private final EventoEdicionService service;

    public EventoEdicionController(EventoEdicionService service) {
        this.service = service;
    }

    @PutMapping("/{id}")
    public EventoRespuesta actualizar(
            @PathVariable Long id,
            @RequestBody(required = false) EventoSolicitud solicitud) {
        return service.actualizar(id, solicitud);
    }
}
