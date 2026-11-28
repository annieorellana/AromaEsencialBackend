package cl.duoc.aromaesencial.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas de integración de login, registro, renovación y cierre de sesión. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    private static final String ORIGEN = "http://localhost:3000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MvcResult login(String correo, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("correo", correo, "password", password))))
                .andReturn();
    }

    @Test
    void loginEntregaJwtRolYCookieHttpOnly() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("correo", "admin@duoc.cl", "password", "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(result -> assertTrue(result.getResponse()
                        .getHeader(HttpHeaders.SET_COOKIE).contains("HttpOnly")));
    }

    @Test
    void loginConClaveIncorrectaDevuelve401ApiError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("correo", "admin@duoc.cl", "password", "incorrecta"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje")
                        .value("Correo o contraseña incorrectos"))
                .andExpect(jsonPath("$.ruta").value("/api/v1/auth/login"));
    }

    @Test
    void registroCreaClienteYAplicaValidaciones() throws Exception {
        Map<String, Object> datos = new java.util.LinkedHashMap<>();
        datos.put("run", "17000000-5");
        datos.put("nombre", "Ana");
        datos.put("apellido", "Pérez");
        datos.put("correo", "ana.prueba@gmail.com");
        datos.put("password", "Cliente123");
        datos.put("telefono", "912345678");
        datos.put("fechaNacimiento", "2000-01-01");
        datos.put("region", "Metropolitana");
        datos.put("comuna", "Santiago");
        datos.put("direccion", "Av. Principal 123");

        mockMvc.perform(post("/api/v1/auth/registro")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(datos)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.correo").value("ana.prueba@gmail.com"))
                .andExpect(jsonPath("$.password").doesNotExist());

        datos.put("correo", "ana@otra.cl");
        mockMvc.perform(post("/api/v1/auth/registro")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(datos)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[?(@ =~ /.*correo.*/)]")
                        .exists());

        datos.put("correo", "ana.prueba@gmail.com");
        datos.put("run", "17000000-0");
        mockMvc.perform(post("/api/v1/auth/registro")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(datos)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[?(@ =~ /.*RUN.*/)]")
                        .exists());

        datos.put("run", "17000000-5");
        datos.put("correo", "ana.prueba@gmail.com");
        datos.put("password", "corto");
        mockMvc.perform(post("/api/v1/auth/registro")
                        .header("Origin", ORIGEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(datos)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshRotaLaCookieYLaReutilizacionFalla() throws Exception {
        MvcResult resultado = login("cliente@duoc.cl", "cliente123");

        String cabecera = resultado.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(cabecera);
        assertTrue(cabecera.contains("Path=/api/v1/auth"));

        String refresh = cabecera.substring(
                "refreshToken=".length(), cabecera.indexOf(';'));

        MvcResult renovado = mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Origin", ORIGEN)
                        .cookie(new Cookie("refreshToken", refresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andReturn();

        String nuevaCabecera = renovado.getResponse()
                .getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(nuevaCabecera);
        assertFalse(nuevaCabecera.contains(refresh));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Origin", ORIGEN)
                        .cookie(new Cookie("refreshToken", refresh)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private String refreshDe(String correo, String password) throws Exception {
        String cabecera = login(correo, password).getResponse()
                .getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(cabecera);
        return cabecera.substring(
                "refreshToken=".length(), cabecera.indexOf(';'));
    }

    @Test
    void corsBloqueaOrigenExternoAntesDelControlador() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Origin", "https://sitio-externo.cl")
                        .cookie(new Cookie("refreshToken",
                                refreshDe("cliente@duoc.cl", "cliente123"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void refreshConRefererExternoDevuelve403ApiError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Referer", "https://sitio-externo.cl/pagina")
                        .cookie(new Cookie("refreshToken",
                                refreshDe("cliente@duoc.cl", "cliente123"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }
}
