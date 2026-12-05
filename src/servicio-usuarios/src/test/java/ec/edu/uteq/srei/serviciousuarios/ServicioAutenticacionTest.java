package ec.edu.uteq.srei.serviciousuarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ServicioAutenticacionTest {

    private static final String SECRETO_PRUEBA = "clave-secreta-pruebas-autenticacion-usuarios-32b";

    @Mock
    private UsuarioRepository usuarioRepository;

    private PasswordEncoder passwordEncoder;
    private ServicioToken servicioToken;
    private ServicioAutenticacion servicioAutenticacion;

    @BeforeEach
    void configurar() {
        passwordEncoder = new BCryptPasswordEncoder();
        servicioToken = new ServicioToken(SECRETO_PRUEBA);
        servicioAutenticacion = new ServicioAutenticacion(usuarioRepository, passwordEncoder, servicioToken);
    }

    private Usuario crearUsuario(UUID id, String correo, String clavePlana, String rol, boolean activo) {
        Usuario usuario = new Usuario(
                "0912345678",
                "Carlos",
                "Mendoza",
                correo,
                passwordEncoder.encode(clavePlana),
                rol
        );
        ReflectionTestUtils.setField(usuario, "id", id);
        ReflectionTestUtils.setField(usuario, "activo", activo);
        return usuario;
    }

    @Test
    void registrarCorrecto() {
        UUID idGenerado = UUID.randomUUID();
        RegistroRequest request = new RegistroRequest(
                " 0912345678 ",
                " Carlos ",
                " Mendoza ",
                " Carlos.Mendoza@UTEQ.EDU.EC ",
                "ClaveSegura123"
        );
        when(usuarioRepository.existsByCedula("0912345678")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("carlos.mendoza@uteq.edu.ec")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            ReflectionTestUtils.setField(u, "id", idGenerado);
            return u;
        });

        UsuarioResponse respuesta = servicioAutenticacion.registrar(request);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertEquals("0912345678", guardado.getCedula());
        assertEquals("Carlos", guardado.getNombres());
        assertEquals("Mendoza", guardado.getApellidos());
        assertEquals("carlos.mendoza@uteq.edu.ec", guardado.getCorreo());
        assertEquals("ASISTENTE", guardado.getRol());
        assertNotEquals("ClaveSegura123", guardado.getClaveHash());
        assertTrue(passwordEncoder.matches("ClaveSegura123", guardado.getClaveHash()));

        assertEquals(idGenerado, respuesta.id());
        assertEquals("carlos.mendoza@uteq.edu.ec", respuesta.correo());
        assertEquals("ASISTENTE", respuesta.rol());
    }

    @Test
    void registrarDuplicado() {
        RegistroRequest request = new RegistroRequest(
                "0912345678",
                "Carlos",
                "Mendoza",
                "carlos@uteq.edu.ec",
                "ClaveSegura123"
        );
        when(usuarioRepository.existsByCedula("0912345678")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("carlos@uteq.edu.ec")).thenReturn(true);

        assertThrows(ConflictoUsuarioException.class, () -> servicioAutenticacion.registrar(request));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void loginCorrecto() {
        UUID idUsuario = UUID.randomUUID();
        Usuario usuario = crearUsuario(idUsuario, "carlos@uteq.edu.ec", "ClaveSegura123", "DOCENTE", true);
        when(usuarioRepository.findByCorreo("carlos@uteq.edu.ec")).thenReturn(Optional.of(usuario));

        TokensResponse respuesta = servicioAutenticacion.login(
                new LoginRequest(" Carlos@UTEQ.EDU.EC ", "ClaveSegura123")
        );

        assertNotNull(respuesta.tokenAcceso());
        assertFalse(respuesta.tokenAcceso().isBlank());
        assertNotNull(respuesta.tokenRefresco());
        assertFalse(respuesta.tokenRefresco().isBlank());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(900, respuesta.expiraEn());
    }

    @Test
    void loginClaveErronea() {
        Usuario usuario = crearUsuario(UUID.randomUUID(), "carlos@uteq.edu.ec", "ClaveSegura123", "ASISTENTE", true);
        when(usuarioRepository.findByCorreo("carlos@uteq.edu.ec")).thenReturn(Optional.of(usuario));

        assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAutenticacion.login(new LoginRequest("carlos@uteq.edu.ec", "ClaveIncorrecta"))
        );
    }

    @Test
    void loginUsuarioInexistente() {
        Usuario usuario = crearUsuario(UUID.randomUUID(), "carlos@uteq.edu.ec", "ClaveSegura123", "ASISTENTE", true);
        when(usuarioRepository.findByCorreo("carlos@uteq.edu.ec")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByCorreo("noexiste@uteq.edu.ec")).thenReturn(Optional.empty());

        CredencialesInvalidasException errorClave = assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAutenticacion.login(new LoginRequest("carlos@uteq.edu.ec", "ClaveIncorrecta"))
        );
        CredencialesInvalidasException errorInexistente = assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAutenticacion.login(new LoginRequest("noexiste@uteq.edu.ec", "ClaveIncorrecta"))
        );

        assertEquals(errorClave.getMessage(), errorInexistente.getMessage());
    }

    @Test
    void loginUsuarioInactivo() {
        Usuario usuarioInactivo = crearUsuario(
                UUID.randomUUID(),
                "inactivo@uteq.edu.ec",
                "ClaveSegura123",
                "ASISTENTE",
                false
        );
        when(usuarioRepository.findByCorreo("inactivo@uteq.edu.ec")).thenReturn(Optional.of(usuarioInactivo));

        CredencialesInvalidasException error = assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAutenticacion.login(new LoginRequest("inactivo@uteq.edu.ec", "ClaveSegura123"))
        );

        assertEquals("Correo o clave incorrectos.", error.getMessage());
    }

    @Test
    void refrescarCorrecto() {
        UUID idUsuario = UUID.randomUUID();
        Usuario usuario = crearUsuario(idUsuario, "carlos@uteq.edu.ec", "ClaveSegura123", "COORDINADOR", true);
        String tokenRefresco = servicioToken.generarTokenRefresco(usuario);
        when(usuarioRepository.findById(idUsuario)).thenReturn(Optional.of(usuario));

        TokensResponse respuesta = servicioAutenticacion.refrescar(new RefreshRequest(tokenRefresco));

        assertNotNull(respuesta.tokenAcceso());
        assertFalse(respuesta.tokenAcceso().isBlank());
        assertNull(respuesta.tokenRefresco());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(900, respuesta.expiraEn());
    }

    @Test
    void refrescarUsuarioInactivo() {
        UUID idUsuario = UUID.randomUUID();
        Usuario usuarioInactivo = crearUsuario(idUsuario, "carlos@uteq.edu.ec", "ClaveSegura123", "ASISTENTE", false);
        String tokenRefresco = servicioToken.generarTokenRefresco(usuarioInactivo);
        when(usuarioRepository.findById(idUsuario)).thenReturn(Optional.of(usuarioInactivo));

        assertThrows(
                TokenInvalidoException.class,
                () -> servicioAutenticacion.refrescar(new RefreshRequest(tokenRefresco))
        );
    }
}
