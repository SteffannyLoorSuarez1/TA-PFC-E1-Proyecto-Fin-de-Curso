package ec.edu.uteq.srei.servicioeventos.controller;

import ec.edu.uteq.srei.servicioeventos.dto.*;
import ec.edu.uteq.srei.servicioeventos.service.EventoService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/eventos")
public class EventoV1Controller {
    private final EventoService service;
    public EventoV1Controller(EventoService service) { this.service = service; }

    @GetMapping
    public EventosPaginadosRespuesta listar(@RequestParam(defaultValue = "1") int pagina,
            @RequestParam(defaultValue = "10") int tamano,
            @RequestParam(required = false) String fecha) {
        return service.listarPublicados(pagina, tamano, fecha);
    }

    @GetMapping("/{id}")
    public EventoResponse obtener(@PathVariable long id) { return service.obtener(id); }
}
