package ec.edu.uteq.srei.servicioeventos.dto;

import java.util.List;

public record EventosPaginadosRespuesta(List<EventoListado> eventos, int pagina, int tamano,
        long totalElementos, int totalPaginas) { }
