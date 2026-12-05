package ec.edu.uteq.srei.servicioeventos.dto;

import java.util.List;

public record PaginaEventos(List<EventoResponse> contenido, int pagina, int tamanio,
                           long totalElementos, int totalPaginas) { }
