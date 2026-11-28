package cl.duoc.aromaesencial.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import cl.duoc.aromaesencial.dto.LoginRequest;
import cl.duoc.aromaesencial.dto.RegistroRequest;
import cl.duoc.aromaesencial.exception.CredencialesInvalidasException;
import cl.duoc.aromaesencial.exception.ReglaNegocioException;
import cl.duoc.aromaesencial.model.Rol;
import cl.duoc.aromaesencial.model.Usuario;
import cl.duoc.aromaesencial.repository.UsuarioRepository;
import cl.duoc.aromaesencial.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de autenticación y registro. El controlador solo delega y gestiona
 * la cookie HttpOnly; todos los errores se traducen a excepciones que
 * GlobalExceptionHandler convierte en ApiError.
 */
@Service
public class AuthService {

    /** Mensaje único: no revela si el correo existe. */
    private static final String CREDENCIALES_INCORRECTAS =
            "Correo o contraseña incorrectos";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService) {

        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    /** Verifica credenciales y estado de la cuenta. */
    @Transactional(readOnly = true)
    public Usuario login(LoginRequest datos) {

        Optional<Usuario> encontrado =
                usuarioRepository.findByCorreoIgnoreCase(datos.correo());

        if (encontrado.isEmpty()) {
            throw new CredencialesInvalidasException(
                    CREDENCIALES_INCORRECTAS);
        }

        Usuario usuario = encontrado.get();

        if (!Boolean.TRUE.equals(usuario.getActivo())
                || !passwordEncoder.matches(
                        datos.password(), usuario.getPassword())) {

            throw new CredencialesInvalidasException(
                    CREDENCIALES_INCORRECTAS);
        }

        return usuario;
    }

    /** Registro público: siempre crea un CLIENTE activo. */
    @Transactional
    public Map<String, Object> registro(RegistroRequest datos) {

        String correo = datos.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        String run = datos.run()
                .replace(".", "")
                .replace("-", "")
                .trim()
                .toUpperCase(Locale.ROOT);

        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException(
                    "El correo ya está registrado.", true);
        }

        if (usuarioRepository.existsByRun(run)) {
            throw new ReglaNegocioException(
                    "El RUN ya está registrado.", true);
        }

        int bytes = datos.password()
                .getBytes(StandardCharsets.UTF_8).length;

        if (bytes > 72) {
            throw new ReglaNegocioException(
                    "La contraseña supera los 72 bytes permitidos.");
        }

        Usuario usuario = new Usuario();

        usuario.setRun(run);
        usuario.setNombre(datos.nombre().trim());
        usuario.setApellido(datos.apellido().trim());
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(datos.password()));
        usuario.setTelefono(datos.telefono());
        usuario.setFechaNacimiento(datos.fechaNacimiento());
        usuario.setRegion(datos.region());
        usuario.setComuna(datos.comuna());
        usuario.setDireccion(datos.direccion());
        usuario.setRol(Rol.CLIENTE);
        usuario.setActivo(true);

        Usuario guardado = usuarioRepository.save(usuario);

        return Map.of(
                "mensaje", "Usuario registrado correctamente.",
                "id", guardado.getId(),
                "correo", guardado.getCorreo(),
                "rol", guardado.getRol().name()
        );
    }

    public String generarToken(Usuario usuario) {
        return jwtService.generarToken(usuario);
    }

    @Transactional
    public String crearRefreshToken(Usuario usuario) {
        return refreshTokenService.crearToken(usuario);
    }

    /** Rota la cookie de renovación. Una cookie reutilizada deja de ser válida. */
    @Transactional
    public RefreshTokenService.ResultadoRotacion rotar(String tokenActual) {
        try {
            return refreshTokenService.rotarToken(tokenActual);
        } catch (IllegalArgumentException ex) {
            throw new CredencialesInvalidasException(
                    "La sesión no se puede renovar.");
        }
    }

    public void revocar(String tokenActual) {
        if (tokenActual != null && !tokenActual.isBlank()) {
            refreshTokenService.revocarToken(tokenActual);
        }
    }
}
