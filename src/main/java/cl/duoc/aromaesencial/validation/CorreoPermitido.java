package cl.duoc.aromaesencial.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/** Correos permitidos: @duoc.cl, @profesor.duoc.cl y @gmail.com. */
@Documented
@Constraint(validatedBy = CorreoPermitidoValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface CorreoPermitido {

    String message() default "El correo debe ser @duoc.cl, @profesor.duoc.cl o @gmail.com";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
