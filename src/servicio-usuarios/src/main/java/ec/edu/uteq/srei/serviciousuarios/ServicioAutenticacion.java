package ec.edu.uteq.srei.serviciousuarios;

import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class ServicioAutenticacion {

    private static final String ROL_POR_DEFECTO = "ASISTENTE";
    private static final String TIPO_TOKEN = "Bearer";
    private static final int EXPIRA_EN_SEGUNDOS = 900;
    private static final String MENSAJE_CREDENCIALES_INVALIDAS = "Correo o clave incorrectos.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ServicioToken servicioToken;

    public ServicioAutenticacion(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            ServicioToken servicioToken) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.servicioToken = servicioToken;
    }

    public UsuarioResponse registrar(RegistroRequest request) {
        String cedula = request.cedula().trim();
        String nombres = request.nombres().trim();
        String apellidos = request.apellidos().trim();
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByCedula(cedula) || usuarioRepository.existsByCorreo(correo)) {
            throw new ConflictoUsuarioException();
        }

        String claveHash = passwordEncoder.encode(request.clave());
        Usuario nuevo = new Usuario(cedula, nombres, apellidos, correo, claveHash, ROL_POR_DEFECTO);

        try {
            Usuario guardado = usuarioRepository.save(nuevo);
            return new UsuarioResponse(guardado.getId(), guardado.getCorreo(), guardado.getRol());
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictoUsuarioException(ConflictoUsuarioException.MENSAJE_POR_DEFECTO, ex);
        }
    }

    public TokensResponse login(LoginRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS));

        if (!usuario.isActivo() || !passwordEncoder.matches(request.clave(), usuario.getClaveHash())) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        String tokenAcceso = servicioToken.generarTokenAcceso(usuario);
        String tokenRefresco = servicioToken.generarTokenRefresco(usuario);
        return new TokensResponse(tokenAcceso, tokenRefresco, TIPO_TOKEN, EXPIRA_EN_SEGUNDOS);
    }

    public TokensResponse refrescar(RefreshRequest request) {
        UUID idUsuario = servicioToken.validarTokenRefresco(request.tokenRefresco());
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new TokenInvalidoException("Token de refresco invalido o usuario inactivo."));

        String nuevoAcceso = servicioToken.generarTokenAcceso(usuario);
        return new TokensResponse(nuevoAcceso, null, TIPO_TOKEN, EXPIRA_EN_SEGUNDOS);
    }
}
