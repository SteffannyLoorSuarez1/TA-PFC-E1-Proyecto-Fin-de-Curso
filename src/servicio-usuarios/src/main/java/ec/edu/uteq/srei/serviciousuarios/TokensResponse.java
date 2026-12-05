package ec.edu.uteq.srei.serviciousuarios;

public record TokensResponse(
        String tokenAcceso,
        String tokenRefresco,
        String tipo,
        int expiraEn
) {
}
