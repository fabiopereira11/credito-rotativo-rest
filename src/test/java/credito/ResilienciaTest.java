package credito;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import credito.api.ErrosApi;
import credito.aplicacao.AvaliarCredito;
import credito.dominio.Perfil;
import credito.dominio.PoliticaCreditoV1;
import credito.observabilidade.MetricasCredito;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

class ResilienciaTest {

    @RestController
    static class FalhaSimulada {

        @GetMapping("/falha")
        public String falha() {
            throw new IllegalStateException("dado-confidencial");
        }
    }

    @Test
    void falhaInesperadaTemIdentificadorSemDetalhesInternos() throws Exception {
        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(new FalhaSimulada())
                        .setControllerAdvice(new ErrosApi())
                        .build();
        MockHttpServletResponse resposta =
                mvc.perform(get("/falha"))
                        .andExpect(status().isInternalServerError())
                        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                        .andExpect(header().exists("X-Error-Id"))
                        .andReturn()
                        .getResponse();
        assertTrue(resposta.getContentAsString().contains(resposta.getHeader("X-Error-Id")));
        assertFalse(resposta.getContentAsString().contains("dado-confidencial"));
    }

    @Test
    void conflitoDeTipoNaMetricaNaoInterrompeAvaliacao() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        try {
            registry.counter("credito.avaliacoes", "politica", "sim-v1", "resultado", "APPROVED");
            MetricasCredito metricas = new MetricasCredito(registry);
            AvaliarCredito caso = new AvaliarCredito(PoliticaCreditoV1.criar(), metricas);
            Perfil perfil =
                    new Perfil(
                            800,
                            new BigDecimal("1200"),
                            new BigDecimal("900"),
                            0,
                            List.of(
                                    new BigDecimal("800"),
                                    new BigDecimal("900"),
                                    new BigDecimal("1000")));
            AvaliarCredito.Resultado resultado =
                    caso.avaliar(new AvaliarCredito.Solicitacao("A", perfil));

            assertEquals(AvaliarCredito.StatusAvaliacao.APPROVED, resultado.status());
            assertEquals(new BigDecimal("900.00"), resultado.approvedAmount());
        } finally {
            registry.close();
        }
    }
}
