package ec.edu.uteq.srei.serviciousuarios;

import java.util.UUID;

public record UsuarioResponse(
        UUID id,
        String correo,
        String rol
) {
}
