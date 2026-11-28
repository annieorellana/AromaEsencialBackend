package cl.duoc.aromaesencial.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas de acceso público y de respuestas 401/403 con ApiError. */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadBasicaTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void estadoEsPublicoSinToken() throws Exception {
        mockMvc.perform(get("/api/v1/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("OK"))
                .andExpect(jsonPath("$.servicio").value("AromaEsencial API"));
    }

    @Test
    void sinTokenDevuelve401ConApiError() throws Exception {
        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.mensaje")
                        .value("Debes iniciar sesión o tu sesión expiró."))
                .andExpect(jsonPath("$.ruta").value("/api/v1/productos"))
                .andExpect(jsonPath("$.detalles").isArray());
    }
}
