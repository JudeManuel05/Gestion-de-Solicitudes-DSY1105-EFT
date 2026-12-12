package cl.duoc.msusuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.msusuarios.dto.LoginRequest;
import cl.duoc.msusuarios.dto.UsuarioResponse;
import cl.duoc.msusuarios.exception.ClaveActualIncorrectaException;
import cl.duoc.msusuarios.exception.CodigoInvalidoException;
import cl.duoc.msusuarios.exception.CredencialesInvalidasException;
import cl.duoc.msusuarios.service.UsuarioService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba la capa web (rutas, códigos HTTP y JSON) con MockMvc.
 * El servicio se mockea con @MockitoBean, así no se levanta la BD.
 */
@WebMvcTest(UsuarioController.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService service;

    @Test
    void loginCorrectoResponde200ConElUsuario() throws Exception {
        when(service.login(any(LoginRequest.class)))
                .thenReturn(new UsuarioResponse(1L, "Cliente Demo", "cliente@demo.cl", "CLIENTE"));

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cliente@demo.cl\",\"clave\":\"demo123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Cliente Demo"))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }

    @Test
    void loginIncorrectoResponde401() throws Exception {
        when(service.login(any(LoginRequest.class))).thenThrow(new CredencialesInvalidasException());

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cliente@demo.cl\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
    }

    @Test
    void listarTecnicosResponde200SoloConTecnicos() throws Exception {
        when(service.listar("TECNICO"))
                .thenReturn(List.of(new UsuarioResponse(3L, "Técnico Demo", "tecnico@demo.cl", "TECNICO")));

        mockMvc.perform(get("/api/usuarios").param("rol", "TECNICO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correo").value("tecnico@demo.cl"))
                .andExpect(jsonPath("$[0].rol").value("TECNICO"));
    }

    @Test
    void loginConCorreoInvalidoResponde400() throws Exception {
        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-es-correo\",\"clave\":\"demo123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void perfilConClaveActualIncorrectaResponde400() throws Exception {
        when(service.actualizarPerfil(eq(1L), any())).thenThrow(new ClaveActualIncorrectaException());

        mockMvc.perform(put("/api/usuarios/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"claveActual\":\"mala\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La contraseña actual no es correcta"));
    }

    @Test
    void recuperarResponde204() throws Exception {
        mockMvc.perform(post("/api/usuarios/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cliente@demo.cl\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void restablecerConCodigoInvalidoResponde400() throws Exception {
        doThrow(new CodigoInvalidoException()).when(service).restablecerClave(any());

        mockMvc.perform(post("/api/usuarios/restablecer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"cliente@demo.cl\",\"codigo\":\"000000\",\"claveNueva\":\"nueva123\"}"))
                .andExpect(status().isBadRequest());
    }
}
