package ec.edu.uteq.srei.servicioeventos.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.Principal;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class FiltroJwtServicio extends OncePerRequestFilter {
    private final ValidadorJwt validador;
    private final ObjectMapper json;

    public FiltroJwtServicio(ValidadorJwt validador, ObjectMapper json) {
        this.validador = validador;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        // FORM-TL-03 publica la coleccion. El detalle de aprobados conserva la lectura interna de E2.
        return ruta.equals("/actuator/health") || ruta.startsWith("/actuator/health/")
                || (request.getMethod().equals("GET") && (ruta.equals("/api/v1/eventos")
                        || ruta.matches("/api/v1/eventos/[^/]+") || ruta.equals("/api/eventos/prueba")))
                || !ruta.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String auth = request.getHeader("Authorization");
        UsuarioAutenticado usuario;
        try {
            if (auth == null || !auth.startsWith("Bearer ") || auth.substring(7).isBlank()) {
                throw new JwtException("Token ausente.");
            }
            usuario = validador.validar(auth.substring(7).trim());
        } catch (JwtException | IllegalArgumentException ex) {
            response.setHeader("WWW-Authenticate", "Bearer");
            error(response, request, 401, "no-autenticado", "No autenticado", "Se requiere un token de acceso valido.");
            return;
        }
        String requerido = rolRequerido(request);
        if (requerido != null && !requerido.equals(usuario.rol())) {
            error(response, request, 403, "sin-permiso", "Sin permiso", "No tiene el rol requerido para esta operacion.");
            return;
        }
        // La identidad procede exclusivamente de la firma JWT, nunca de X-Usuario-*.
        chain.doFilter(new HttpServletRequestWrapper(request) {
            @Override public Principal getUserPrincipal() { return usuario; }
            @Override public String getRemoteUser() { return usuario.getName(); }
            @Override public boolean isUserInRole(String rol) { return usuario.rol().equals(rol); }
        }, response);
    }

    private String rolRequerido(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        String metodo = request.getMethod();
        if (ruta.equals("/api/v1/borradores") && metodo.equals("POST")) return "DOCENTE";
        if (ruta.startsWith("/api/v1/borradores/") && metodo.equals("GET")) return "DOCENTE";
        if (ruta.equals("/api/v1/propuestas") && metodo.equals("POST")) return "DOCENTE";
        if (ruta.startsWith("/api/v1/propuestas/") && metodo.equals("PATCH")) return "COORDINADOR";
        if (ruta.startsWith("/api/v1/eventos/") && metodo.equals("PUT")) return "COORDINADOR";
        return null;
    }

    private void error(HttpServletResponse response, HttpServletRequest request, int status,
            String tipo, String titulo, String detalle) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(json.writeValueAsString(Map.of(
                "type", "https://srei.example/problemas/" + tipo, "title", titulo,
                "status", status, "detail", detalle, "instance", request.getRequestURI())));
    }
}
