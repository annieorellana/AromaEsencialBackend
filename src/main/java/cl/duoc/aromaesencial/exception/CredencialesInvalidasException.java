package cl.duoc.aromaesencial.exception;

/** Credenciales inválidas o sesión no renovable. El handler global responde 401. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
