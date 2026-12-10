package ec.edu.uteq.srei.servicioeventos.security;

import java.security.Principal;
import java.util.UUID;

public record UsuarioAutenticado(UUID id, String rol) implements Principal {
    @Override public String getName() { return id.toString(); }
}
