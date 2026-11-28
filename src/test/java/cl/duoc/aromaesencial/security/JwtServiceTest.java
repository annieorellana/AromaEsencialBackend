package cl.duoc.aromaesencial.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import cl.duoc.aromaesencial.model.Rol;
import cl.duoc.aromaesencial.model.Usuario;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Pruebas unitarias de emisión, lectura y rechazo de tokens JWT. */
class JwtServiceTest {

    private static final String SECRETO =
            "secreto-de-prueba-para-jwt-aromaesencial-2026-1234567890";

    private JwtService jwtService;

    @BeforeEach
    void preparar() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secreto", SECRETO);
        ReflectionTestUtils.setField(jwtService, "expiracionMinutos", 60L);
    }

    private Usuario usuario(String correo, Rol rol) {
        return Usuario.builder()
                .correo(correo)
                .rol(rol)
                .activo(true)
                .build();
    }

    @Test
    void elTokenContieneCorreoRolYVencimiento() {
        Usuario usuario = usuario("cliente@duoc.cl", Rol.CLIENTE);

        String token = jwtService.generarToken(usuario);
        var claims = jwtService.obtenerClaims(token);

        assertEquals("cliente@duoc.cl", claims.getSubject());
        assertEquals("CLIENTE", claims.get("rol"));
        assertTrue(claims.getExpiration().after(new Date()));
        assertTrue(jwtService.validarToken(token, usuario));
    }

    @Test
    void elTokenNoEsValidoParaOtroCorreoNiParaUsuarioInactivo() {
        String token = jwtService.generarToken(
                usuario("cliente@duoc.cl", Rol.CLIENTE));

        assertFalse(jwtService.validarToken(
                token, usuario("otro@duoc.cl", Rol.CLIENTE)));

        Usuario inactivo = usuario("cliente@duoc.cl", Rol.CLIENTE);
        inactivo.setActivo(false);
        assertFalse(jwtService.validarToken(token, inactivo));
    }

    @Test
    void rechazaTokenModificadoYTokenVencido() {
        Usuario usuario = usuario("cliente@duoc.cl", Rol.CLIENTE);
        String token = jwtService.generarToken(usuario);

        String otroSecreto = "otro-secreto-diferente-para-jwt-aromaesencial-2026-9876543210";
        String firmadoDistinto = Jwts.builder()
                .subject("cliente@duoc.cl")
                .claim("rol", "CLIENTE")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(
                        otroSecreto.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertFalse(jwtService.validarToken(firmadoDistinto, usuario));

        SecretKey clave = Keys.hmacShaKeyFor(
                SECRETO.getBytes(StandardCharsets.UTF_8));
        Date ahora = new Date();

        String vencido = Jwts.builder()
                .subject("cliente@duoc.cl")
                .claim("rol", "CLIENTE")
                .issuedAt(new Date(ahora.getTime() - 120_000))
                .expiration(new Date(ahora.getTime() - 60_000))
                .signWith(clave)
                .compact();

        assertFalse(jwtService.validarToken(vencido, usuario));
    }
}
