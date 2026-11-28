package cl.duoc.aromaesencial.validation;

import java.util.List;
import java.util.Locale;

/** Utilidades compartidas por las anotaciones de validación y por los servicios. */
public final class ValidadorChileno {

    private static final List<String> DOMINIOS_PERMITIDOS =
            List.of("@duoc.cl", "@profesor.duoc.cl", "@gmail.com");

    private ValidadorChileno() {
    }

    /** Acepta solo los dominios declarados en el formulario de registro. */
    public static boolean correoPermitido(String correo) {
        if (correo == null) {
            return false;
        }

        String normalizado = correo.trim().toLowerCase(Locale.ROOT);

        return DOMINIOS_PERMITIDOS.stream().anyMatch(normalizado::endsWith);
    }

    /** Normaliza un RUN quitando puntos, guion y espacios. */
    public static String normalizarRun(String run) {
        if (run == null) {
            return "";
        }

        return run.trim()
                .replaceAll("[.\\-\\s]", "")
                .toUpperCase(Locale.ROOT);
    }

    /** Valida formato (7 u 8 dígitos + dígito verificador) y módulo 11. */
    public static boolean runValido(String run) {

        String normalizado = normalizarRun(run);

        if (!normalizado.matches("\\d{7,8}[0-9K]")) {
            return false;
        }

        String cuerpo = normalizado.substring(0, normalizado.length() - 1);
        char verificador = normalizado.charAt(normalizado.length() - 1);

        int suma = 0;
        int multiplicador = 2;

        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i))
                    * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }

        int resto = 11 - (suma % 11);

        char esperado;

        if (resto == 11) {
            esperado = '0';
        } else if (resto == 10) {
            esperado = 'K';
        } else {
            esperado = Character.forDigit(resto, 10);
        }

        return esperado == verificador;
    }
}
