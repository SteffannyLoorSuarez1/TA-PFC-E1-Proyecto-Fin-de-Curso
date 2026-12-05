package ec.edu.uteq.srei.gateway;

import java.net.ConnectException;
import java.net.URI;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestController
public class ControladorFallback {

    private static final URI TIPO_ABOUT_BLANK = URI.create("about:blank");

    @RequestMapping("/fallback/{servicio}")
    public Mono<ResponseEntity<ProblemDetail>> fallback(
            @PathVariable String servicio,
            ServerWebExchange exchange) {
        Throwable excepcion = exchange.getAttribute(ServerWebExchangeUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR);
        boolean esTimeoutRespuesta = esTimeoutDeLecturaORespuesta(excepcion);

        HttpStatus estado = esTimeoutRespuesta
                ? HttpStatus.GATEWAY_TIMEOUT
                : HttpStatus.SERVICE_UNAVAILABLE;

        String detalle = esTimeoutRespuesta
                ? "El servicio %s excedio el tiempo de espera.".formatted(servicio)
                : "El servicio %s no esta disponible temporalmente.".formatted(servicio);

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setType(TIPO_ABOUT_BLANK);
        problema.setTitle(estado.getReasonPhrase());
        problema.setInstance(URI.create(obtenerRutaOriginal(exchange)));

        return Mono.just(ResponseEntity.status(estado)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema));
    }

    private boolean esTimeoutDeLecturaORespuesta(Throwable raiz) {
        if (raiz == null) {
            return false;
        }
        Set<Throwable> visitados = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        boolean encontroTimeout = false;
        Throwable actual = raiz;

        while (actual != null && visitados.add(actual)) {
            if (actual instanceof ConnectException) {
                return false;
            }
            if (actual instanceof TimeoutException
                    || actual instanceof io.netty.handler.timeout.TimeoutException
                    || (actual instanceof ResponseStatusException rse && rse.getStatusCode().value() == 504)) {
                encontroTimeout = true;
            }
            actual = actual.getCause();
        }
        return encontroTimeout;
    }

    private String obtenerRutaOriginal(ServerWebExchange exchange) {
        Object atributo = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR);
        if (atributo instanceof Collection<?> urls && !urls.isEmpty()) {
            Object primero = urls.iterator().next();
            if (primero instanceof URI uri) {
                return extraerRuta(uri);
            }
        } else if (atributo instanceof URI uri) {
            return extraerRuta(uri);
        }
        return exchange.getRequest().getPath().value();
    }

    private String extraerRuta(URI uri) {
        String ruta = uri.getRawPath();
        return (ruta == null || ruta.isBlank()) ? "/" : ruta;
    }
}
