package cl.duoc.aromaesencial.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RunChilenoValidator
        implements ConstraintValidator<RunChileno, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || valor.isBlank()) {
            return true; // @NotBlank se encarga de los valores vacíos.
        }

        return ValidadorChileno.runValido(valor);
    }
}
