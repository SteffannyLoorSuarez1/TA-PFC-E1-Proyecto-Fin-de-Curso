package ec.edu.uteq.srei.serviciousuarios;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(
        @NotBlank String tokenRefresco
) {
}
