package com.bexai.multitienda.movimientos;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
        "spring.datasource.url=jdbc:h2:mem:movimientos_test_db;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class MovimientosServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listarMovimientos_retornaHistorialInicial() throws Exception {
        mockMvc.perform(get("/api/movimientos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    void listarMovimientosPorCodigo_filtraPorEanCorrectamente() throws Exception {
        mockMvc.perform(get("/api/movimientos/codigo/7801234567890"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoBarras").value("7801234567890"));
    }

    @Test
    void listarAlertasQuiebres_retornaProductosBajoStockMinimo() throws Exception {
        mockMvc.perform(get("/api/alertas/quiebres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[0].nivelCriticidad").value("AGOTADO"));
    }

    @Test
    void registrarMovimientoReposicion_creaRegistroYActualizaStock() throws Exception {
        String payload = """
                {
                  "codigoBarras": "7804443332221",
                  "tipo": "Entrada / Reposición",
                  "cantidad": 30,
                  "motivo": "Reposicion urgente EFT",
                  "tienda": "Bodega Pudahuel (Central)"
                }
                """;

        mockMvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoBarras").value("7804443332221"))
                .andExpect(jsonPath("$.cantidad").value(30));
    }

    @Test
    void registrarMovimientoInvalido_retornaBadRequest() throws Exception {
        String payloadInvalido = """
                {
                  "codigoBarras": "",
                  "tipo": "Entrada",
                  "cantidad": 0
                }
                """;

        mockMvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrarSolicitudPendienteYAcreditarConModificacion() throws Exception {
        String payloadPendiente = """
                {
                  "codigoBarras": "7804443332221",
                  "tipo": "Entrada / Reposición",
                  "cantidad": 10,
                  "motivo": "Solicitud desde terreno",
                  "tienda": "Bodega Pudahuel (Central)",
                  "estado": "PENDIENTE",
                  "solicitante": "Patricio Céspedes"
                }
                """;

        String respuestaCreacion = mockMvc.perform(post("/api/movimientos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadPendiente))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.solicitante").value("Patricio Céspedes"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String idStr = respuestaCreacion.replaceAll(".*\"id\":(\\d+).*", "$1");

        String payloadAcreditar = """
                {
                  "estado": "ACREDITADO",
                  "cantidad": 12,
                  "motivo": "Acreditado y ajustado por Bodega",
                  "aprobadoPor": "Daniel Aedo"
                }
                """;

        mockMvc.perform(patch("/api/movimientos/" + idStr + "/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadAcreditar))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACREDITADO"))
                .andExpect(jsonPath("$.cantidad").value(12))
                .andExpect(jsonPath("$.aprobadoPor").value("Daniel Aedo"));
    }
}

