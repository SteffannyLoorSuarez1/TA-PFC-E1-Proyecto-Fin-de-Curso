package ec.edu.uteq.srei.serviciousuarios;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String correo,
        @NotBlank String clave
) {
}
