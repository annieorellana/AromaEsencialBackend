package cl.duoc.aromaesencial.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.duoc.aromaesencial.dto.BoletaResponse;
import cl.duoc.aromaesencial.dto.CrearBoletaRequest;
import cl.duoc.aromaesencial.dto.ItemBoletaRequest;
import cl.duoc.aromaesencial.model.Rol;
import cl.duoc.aromaesencial.model.Usuario;
import cl.duoc.aromaesencial.repository.ProductoRepository;
import cl.duoc.aromaesencial.repository.UsuarioRepository;
import cl.duoc.aromaesencial.service.BoletaService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas de propiedad de boletas y de permisos por rol sobre los endpoints REST. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BoletaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private BoletaService boletaService;

    private Long idDe(Rol rol) {
        return usuarioRepository.findByRol(rol).get(0).getId();
    }

    private String boletaJson(Long usuarioId) throws Exception {
        Long productoId = productoRepository.findAll().get(0).getId();

        return objectMapper.writeValueAsString(new CrearBoletaRequest(
                usuarioId,
                List.of(new ItemBoletaRequest(productoId, 1)),
                null,
                "Tarjeta",
                "retiro",
                null,
                null,
                null,
                "912345678"
        ));
    }

    @Test
    @WithMockUser(username = "cliente@duoc.cl", roles = "CLIENTE")
    void clientePuedeCrearBoletaASuNombre() throws Exception {
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(boletaJson(idDe(Rol.CLIENTE))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("CONFIRMADA"))
                .andExpect(jsonPath("$.usuarioId").value(idDe(Rol.CLIENTE)))
                .andExpect(jsonPath("$.total").isNumber());
    }

    @Test
    @WithMockUser(username = "cliente@duoc.cl", roles = "CLIENTE")
    void clienteNoPuedeCrearBoletaParaOtroUsuario() throws Exception {
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(boletaJson(idDe(Rol.ADMINISTRADOR))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "vendedor@duoc.cl", roles = "VENDEDOR")
    void vendedorNoPuedeCrearBoletas() throws Exception {
        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(boletaJson(idDe(Rol.VENDEDOR))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "admin@duoc.cl", roles = "ADMINISTRADOR")
    void administradorPuedeListarTodasLasBoletas() throws Exception {
        mockMvc.perform(get("/api/v1/boletas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "cliente@duoc.cl", roles = "CLIENTE")
    void clienteDebeIndicarSuUsuarioParaListar() throws Exception {
        mockMvc.perform(get("/api/v1/boletas"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/boletas")
                        .param("usuarioId", idDe(Rol.ADMINISTRADOR).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "cliente@duoc.cl", roles = "CLIENTE")
    void clienteNoPuedeCambiarElEstado() throws Exception {
        mockMvc.perform(patch("/api/v1/boletas/1/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("estado", "CANCELADA"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = "admin@duoc.cl", roles = "ADMINISTRADOR")
    void administradorPuedeCambiarElEstado() throws Exception {
        Usuario cliente = usuarioRepository.findByRol(Rol.CLIENTE).get(0);
        Long productoId = productoRepository.findAll().get(0).getId();

        BoletaResponse creada = boletaService.crear(new CrearBoletaRequest(
                cliente.getId(),
                List.of(new ItemBoletaRequest(productoId, 1)),
                null,
                "Tarjeta",
                "retiro",
                null,
                null,
                null,
                "912345678"
        ));

        mockMvc.perform(patch("/api/v1/boletas/" + creada.id() + "/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("estado", "EN_PREPARACION"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PREPARACION"));
    }
}
