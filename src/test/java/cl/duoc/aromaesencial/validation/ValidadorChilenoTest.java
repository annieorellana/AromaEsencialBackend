package cl.duoc.aromaesencial.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Pruebas de las reglas de RUN y dominios de correo del formulario. */
class ValidadorChilenoTest {

    @Test
    void aceptaRunsConDigitoVerificadorCorrecto() {
        assertTrue(ValidadorChileno.runValido("12345678-5"));
        assertTrue(ValidadorChileno.runValido("12.345.678-5"));
        assertTrue(ValidadorChileno.runValido("9876543-3"));
        assertTrue(ValidadorChileno.runValido("11111111-1"));
    }

    @Test
    void rechazaRunsConDigitoIncorrectoOFormatoInvalido() {
        assertFalse(ValidadorChileno.runValido("12345678-9"));
        assertFalse(ValidadorChileno.runValido("12345678"));
        assertFalse(ValidadorChileno.runValido("abc45678-5"));
        assertFalse(ValidadorChileno.runValido(null));
    }

    @Test
    void aceptaSoloDominiosDeclarados() {
        assertTrue(ValidadorChileno.correoPermitido("ana@duoc.cl"));
        assertTrue(ValidadorChileno.correoPermitido("ANA@DUOC.CL"));
        assertTrue(ValidadorChileno.correoPermitido("docente@profesor.duoc.cl"));
        assertTrue(ValidadorChileno.correoPermitido("cliente@gmail.com"));

        assertFalse(ValidadorChileno.correoPermitido("ana@otra.cl"));
        assertFalse(ValidadorChileno.correoPermitido("ana@gmail.com.ar"));
        assertFalse(ValidadorChileno.correoPermitido(null));
    }
}
