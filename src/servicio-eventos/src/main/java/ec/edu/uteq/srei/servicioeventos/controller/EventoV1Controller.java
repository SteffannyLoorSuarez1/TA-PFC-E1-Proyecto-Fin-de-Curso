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
    public PaginaEventos listar(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id,asc") String sort,
            @RequestParam(required = false) String desde, @RequestParam(required = false) String hasta) {
        return service.listar(page, size, sort, desde, hasta);
    }

    @GetMapping("/{id}")
    public EventoResponse obtener(@PathVariable long id) { return service.obtener(id); }
}
