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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Verifica la matriz de roles definida en SecurityConfig y el formato 401/403. */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadRolesTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sinTokenNoPuedeListarUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.ruta").value("/api/v1/usuarios"));
    }

    @Test
    @WithMockUser(username = "admin@duoc.cl", roles = "ADMINISTRADOR")
    void administradorListaUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "cliente@duoc.cl", roles = "CLIENTE")
    void clienteNoPuedeListarUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.ruta").value("/api/v1/usuarios"));
    }

    @Test
    @WithMockUser(username = "vendedor@duoc.cl", roles = "VENDEDOR")
    void vendedorPuedeLeerCatalogoPeroNoModificarlo() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "cliente@duoc.cl", roles = "CLIENTE")
    void clienteNoPuedeVerStockCritico() throws Exception {
        mockMvc.perform(get("/api/v1/productos/stock-critico"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "admin@duoc.cl", roles = "ADMINISTRADOR")
    void administradorPuedeVerStockCritico() throws Exception {
        mockMvc.perform(get("/api/v1/productos/stock-critico"))
                .andExpect(status().isOk());
    }
}
