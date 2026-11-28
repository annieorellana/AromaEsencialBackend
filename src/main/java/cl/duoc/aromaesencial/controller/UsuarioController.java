package cl.duoc.aromaesencial.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import cl.duoc.aromaesencial.config.ApiPaths;
import cl.duoc.aromaesencial.dto.UsuarioRequest;
import cl.duoc.aromaesencial.dto.UsuarioResponse;
import cl.duoc.aromaesencial.exception.ApiError;
import cl.duoc.aromaesencial.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/** CRUD de usuarios. Todos los endpoints requieren rol ADMINISTRADOR. */
@RestController
@RequestMapping(ApiPaths.USUARIOS)
@Validated
@PreAuthorize("hasRole('ADMINISTRADOR')")
@Tag(name = "Usuarios", description = "Administración de cuentas. Solo ADMINISTRADOR")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @Operation(summary = "Lista todos los usuarios", description = "Nunca devuelve contraseñas.")
    @ApiResponse(responseCode = "200", description = "Lista de usuarios")
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(usuarioService.listar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtiene un usuario por su id")
    @ApiResponse(responseCode = "200", description = "Usuario encontrado")
    @ApiResponse(responseCode = "400", description = "El id debe ser positivo",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "El usuario no existe",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<UsuarioResponse> buscarPorId(
            @PathVariable @Positive Long id) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id));
    }

    @PostMapping
    @Operation(
            summary = "Crea un usuario",
            description = "El RUN se valida con módulo 11, el correo debe ser @duoc.cl, "
                    + "@profesor.duoc.cl o @gmail.com y la contraseña de 8 a 72 caracteres."
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Datos del usuario nuevo",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = UsuarioRequest.class),
                    examples = @ExampleObject(
                            name = "Usuario vendedor",
                            value = """
                                    {
                                      "run": "17000000-5",
                                      "nombre": "Ana",
                                      "apellido": "Pérez",
                                      "correo": "ana@gmail.com",
                                      "password": "Vendedor123",
                                      "telefono": "912345678",
                                      "fechaNacimiento": "2000-01-01",
                                      "region": "Metropolitana",
                                      "comuna": "Santiago",
                                      "direccion": "Av. Principal 123",
                                      "rol": "VENDEDOR",
                                      "activo": true
                                    }
                                    """
                    )
            )
    )
    @ApiResponse(responseCode = "201", description = "Usuario creado")
    @ApiResponse(responseCode = "400", description = "Validación fallida",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Correo o RUN duplicados",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<UsuarioResponse> crear(
            @Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Actualiza un usuario",
            description = "Enviar password null o vacío conserva la contraseña anterior."
    )
    @ApiResponse(responseCode = "200", description = "Usuario actualizado")
    @ApiResponse(responseCode = "400", description = "Validación fallida",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "El usuario no existe",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Correo o RUN duplicados",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<UsuarioResponse> actualizar(
            @PathVariable @Positive Long id,
            @Valid @RequestBody UsuarioRequest request) {
        return ResponseEntity.ok(usuarioService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Elimina un usuario",
            description = "No se puede eliminar al único administrador activo."
    )
    @ApiResponse(responseCode = "204", description = "Usuario eliminado")
    @ApiResponse(responseCode = "400", description = "El id debe ser positivo",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "El usuario no existe",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Void> eliminar(@PathVariable @Positive Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
