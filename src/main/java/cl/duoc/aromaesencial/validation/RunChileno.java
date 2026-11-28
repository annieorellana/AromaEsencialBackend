package cl.duoc.aromaesencial.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/** RUN chileno con dígito verificador calculado mediante módulo 11. */
@Documented
@Constraint(validatedBy = RunChilenoValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface RunChileno {

    String message() default "El RUN no es válido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
