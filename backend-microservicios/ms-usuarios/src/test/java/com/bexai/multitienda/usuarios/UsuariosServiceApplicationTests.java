package com.bexai.multitienda.usuarios;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:usuarios_test_db;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class UsuariosServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listarUsuarios_retornaSemillaDeCuatroRoles() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(8))));
    }

    @Test
    void loginValido_retornaUsuarioAutenticado() throws Exception {
        String payload = """
                {
                  "email": "test1@bexai.cl",
                  "password": "1234"
                }
                """;

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Patricio Céspedes"))
                .andExpect(jsonPath("$.rol").value("Operador"));
    }

    @Test
    void loginPasswordIncorrecta_retornaUnauthorized() throws Exception {
        String payload = """
                {
                  "email": "test1@bexai.cl",
                  "password": "clave-erronea"
                }
                """;

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrarRecuperarYActualizarUsuario_flujoCompleto() throws Exception {
        String registroPayload = """
                {
                  "nombre": "Camila Rojas",
                  "email": "camila.rojas@bexai.cl",
                  "password": "abcd",
                  "rol": "Admin"
                }
                """;

        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("camila.rojas@bexai.cl"))
                .andExpect(jsonPath("$.puesto").value("Administrador"));

        // Intentar duplicado debe retornar 409 Conflict
        mockMvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroPayload))
                .andExpect(status().isConflict());

        // Recuperar contrasena
        String recuperarPayload = """
                {
                  "email": "camila.rojas@bexai.cl",
                  "nuevaPassword": "9999"
                }
                """;

        mockMvc.perform(put("/api/usuarios/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recuperarPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("camila.rojas@bexai.cl"));

        // Iniciar sesion con la nueva clave
        String loginNuevo = """
                {
                  "email": "camila.rojas@bexai.cl",
                  "password": "9999"
                }
                """;

        mockMvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginNuevo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("Admin"));
    }

    @Test
    void actualizarPerfilPorId_modificaNombreYRol() throws Exception {
        // Actualizamos la cuenta alias (ID 8 - admin@bexai.cl) para no interferir con test1@bexai.cl
        String actualizarPayload = """
                {
                  "nombre": "Sofia Morales Actualizada",
                  "rol": "Gerencial"
                }
                """;

        mockMvc.perform(put("/api/usuarios/8")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizarPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Sofia Morales Actualizada"))
                .andExpect(jsonPath("$.rol").value("Gerencial"))
                .andExpect(jsonPath("$.puesto").value("Gerencial"));
    }

    @Test
    void listarYActualizarTiendas_impideDesactivarUltimaTienda() throws Exception {
        mockMvc.perform(get("/api/tiendas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        String desactivar = """
                { "habilitada": false }
                """;
        String activar = """
                { "habilitada": true }
                """;

        mockMvc.perform(put("/api/tiendas/T-02").contentType(MediaType.APPLICATION_JSON).content(desactivar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.habilitada").value(false));
        mockMvc.perform(put("/api/tiendas/T-03").contentType(MediaType.APPLICATION_JSON).content(desactivar))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/tiendas/T-04").contentType(MediaType.APPLICATION_JSON).content(desactivar))
                .andExpect(status().isOk());

        // La ultima tienda activa (T-01) no puede desactivarse
        mockMvc.perform(put("/api/tiendas/T-01").contentType(MediaType.APPLICATION_JSON).content(desactivar))
                .andExpect(status().isBadRequest());

        // Reactivar T-02 para dejar estado limpio
        mockMvc.perform(put("/api/tiendas/T-02").contentType(MediaType.APPLICATION_JSON).content(activar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.habilitada").value(true));
    }

    @Test
    void proteccionRolPropioYSoftDeleteUsuario() throws Exception {
        // Un usuario no puede modificar su propio rol cuando envia encabezados de sesion
        String cambioRolPropio = """
                {
                  "nombre": "Patricio",
                  "rol": "Admin"
                }
                """;
        mockMvc.perform(put("/api/usuarios/1")
                        .header("X-User-Role", "Operador")
                        .header("X-User-Email", "test1@bexai.cl")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cambioRolPropio))
                .andExpect(status().isForbidden());

        // Endpoint seguro mi-perfil ignora rol y solo actualiza nombre
        String editarMiPerfil = """
                {
                  "nombre": "Patricio Actualizado",
                  "rol": "Admin"
                }
                """;
        mockMvc.perform(put("/api/usuarios/mi-perfil/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editarMiPerfil))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Patricio Actualizado"))
                .andExpect(jsonPath("$.rol").value("Operador"));
    }
}
