package cl.duoc.aromaesencial.dto;

import java.time.LocalDate;

import cl.duoc.aromaesencial.validation.CorreoPermitido;
import cl.duoc.aromaesencial.validation.RunChileno;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del formulario público de registro. */
public record RegistroRequest(

    @NotBlank(message = "El RUN es obligatorio")
    @RunChileno
    String run,

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 60)
    String nombre,

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 60)
    String apellido,

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    @CorreoPermitido
    @Size(max = 120)
    String correo,

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "Entre 8 y 72 caracteres")
    String password,

    @Size(max = 20)
    String telefono,

    LocalDate fechaNacimiento,

    @Size(max = 80)
    String region,

    @Size(max = 80)
    String comuna,

    @Size(max = 200)
    String direccion
) {
}
