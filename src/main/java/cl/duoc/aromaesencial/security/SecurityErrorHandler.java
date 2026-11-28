package cl.duoc.aromaesencial.security;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.duoc.aromaesencial.exception.ApiError;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Respuestas 401 y 403 con el mismo formato ApiError que el resto de la API.
 * Spring Security no pasa por @RestControllerAdvice, por eso se escribe
 * directamente el JSON en estos dos puntos de extensión.
 */
@Component
public class SecurityErrorHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final String NO_AUTENTICADO =
            "Debes iniciar sesión o tu sesión expiró.";

    private static final String SIN_PERMISOS =
            "No tienes permisos para realizar esta acción.";

    private final ObjectMapper objectMapper;

    public SecurityErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException, ServletException {

        escribir(response, request, HttpStatus.UNAUTHORIZED, NO_AUTENTICADO);
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception)
            throws IOException, ServletException {

        escribir(response, request, HttpStatus.FORBIDDEN, SIN_PERMISOS);
    }

    private void escribir(
            HttpServletResponse response,
            HttpServletRequest request,
            HttpStatus estado,
            String mensaje) throws IOException {

        ApiError cuerpo = new ApiError(
                LocalDateTime.now(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                request.getRequestURI(),
                List.of()
        );

        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}
