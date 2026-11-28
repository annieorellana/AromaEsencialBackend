package cl.duoc.aromaesencial.controller;

import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

import cl.duoc.aromaesencial.dto.AuthResponse;
import cl.duoc.aromaesencial.dto.LoginRequest;
import cl.duoc.aromaesencial.dto.RefreshResponse;
import cl.duoc.aromaesencial.dto.RegistroRequest;
import cl.duoc.aromaesencial.exception.CredencialesInvalidasException;
import cl.duoc.aromaesencial.exception.ApiError;
import cl.duoc.aromaesencial.model.Usuario;
import cl.duoc.aromaesencial.service.AuthService;
import cl.duoc.aromaesencial.service.RefreshTokenService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos de autenticación. La lógica vive en AuthService;
 * aquí solo se construyen las respuestas HTTP y la cookie HttpOnly.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Login, registro, renovación y cierre de sesión")
public class AuthController {

    private final AuthService authService;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.cors.allowed-origins}")
    private String origenesPermitidos;

    @Value("${app.auth.swagger-origin:http://localhost:8080}")
    private String origenSwagger;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(
            summary = "Inicia sesión y entrega un JWT",
            description = "Verifica correo y contraseña con BCrypt. Entrega el JWT en el cuerpo "
                    + "y un refresh token en cookie HttpOnly. Credenciales inválidas: 401."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Correo y contraseña de la cuenta",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = LoginRequest.class),
                    examples = @ExampleObject(
                            name = "Login de cliente",
                            value = """
                                    {
                                      "correo": "cliente@duoc.cl",
                                      "password": "Cliente123"
                                    }
                                    """
                    )
            )
    )
    @ApiResponse(responseCode = "200", description = "Sesión iniciada; token Bearer y cookie refreshToken")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos, o cuenta inactiva",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Acceso denegado por la configuración de seguridad",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest datos) {

        Usuario usuario = authService.login(datos);

        AuthResponse respuesta = new AuthResponse(
                authService.generarToken(usuario),
                "Bearer",
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol().name()
        );

        String refreshToken = authService.crearRefreshToken(usuario);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        crearCookieRefresh(refreshToken).toString())
                .body(respuesta);
    }

    @PostMapping("/registro")
    @Operation(
            summary = "Registra un nuevo cliente",
            description = "Alta pública de clientes con RUN, correo permitido y contraseña de 8 a 72 caracteres."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Datos del nuevo cliente",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = RegistroRequest.class),
                    examples = @ExampleObject(
                            name = "Registro de cliente",
                            value = """
                                    {
                                      "run": "17000000-5",
                                      "nombre": "Ana",
                                      "apellido": "Pérez",
                                      "correo": "ana@gmail.com",
                                      "password": "Cliente123",
                                      "telefono": "912345678",
                                      "fechaNacimiento": "2000-01-01",
                                      "region": "Metropolitana",
                                      "comuna": "Santiago",
                                      "direccion": "Av. Principal 123"
                                    }
                                    """
                    )
            )
    )
    @ApiResponse(responseCode = "201", description = "Cliente registrado")
    @ApiResponse(responseCode = "400", description = "Validación fallida (RUN, correo, contraseña)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "No autenticado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Acceso denegado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Correo o RUN ya registrados",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Map<String, Object>> registro(
            @Valid @RequestBody RegistroRequest datos) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.registro(datos));
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "Renueva la sesión",
            description = "Rota el refresh token de la cookie HttpOnly y entrega un nuevo JWT. "
                    + "La cookie anterior queda revocada y no puede reutilizarse."
    )
    @ApiResponse(responseCode = "200", description = "JWT renovado y cookie rotada")
    @ApiResponse(responseCode = "401", description = "Cookie ausente, expirada o ya utilizada",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Origen de la petición no permitido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<?> refresh(
            @CookieValue(name = "refreshToken", required = false) String tokenActual,
            HttpServletRequest request) {

        validarOrigen(request);

        if (tokenActual == null || tokenActual.isBlank()) {
            throw new CredencialesInvalidasException(
                    "No existe una sesión renovable.");
        }

        RefreshTokenService.ResultadoRotacion resultado =
                authService.rotar(tokenActual);

        RefreshResponse respuesta = new RefreshResponse(
                authService.generarToken(resultado.usuario()),
                "Bearer"
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        crearCookieRefresh(resultado.nuevoRefreshToken()).toString())
                .body(respuesta);
    }

    @PostMapping("/logout")
    @Operation(
            summary = "Cierra la sesión",
            description = "Revoca el refresh token y elimina la cookie HttpOnly del navegador."
    )
    @ApiResponse(responseCode = "204", description = "Sesión cerrada; cookie eliminada")
    @ApiResponse(responseCode = "401", description = "No autenticado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Origen de la petición no permitido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refreshToken", required = false) String tokenActual,
            HttpServletRequest request) {

        validarOrigen(request);

        authService.revocar(tokenActual);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE,
                        eliminarCookieRefresh().toString())
                .build();
    }

    /** El origen no permitido es una respuesta 403, no 401. */
    private void validarOrigen(HttpServletRequest request) {
        if (!origenPermitido(request)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Origen de solicitud no autorizado.");
        }
    }

    private boolean origenPermitido(HttpServletRequest request) {

        String origen = request.getHeader("Origin");

        if (origen == null || origen.isBlank()) {

            String referer = request.getHeader("Referer");

            if (referer == null || referer.isBlank()) {
                return false;
            }

            try {
                URI uri = URI.create(referer);

                if (uri.getScheme() == null || uri.getHost() == null) {
                    return false;
                }

                origen = uri.getScheme() + "://" + uri.getHost();

                if (uri.getPort() != -1) {
                    origen += ":" + uri.getPort();
                }

            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        final String origenSolicitud = origen;

        if (origenSwagger.equals(origenSolicitud)) {
            return true;
        }

        return Arrays.stream(origenesPermitidos.split(","))
                .map(String::trim)
                .filter(valor -> !valor.isEmpty())
                .anyMatch(origenSolicitud::equals);
    }

    private ResponseCookie crearCookieRefresh(String token) {
        return ResponseCookie
                .from("refreshToken", token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(7))
                .build();
    }

    private ResponseCookie eliminarCookieRefresh() {
        return ResponseCookie
                .from("refreshToken", "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}
