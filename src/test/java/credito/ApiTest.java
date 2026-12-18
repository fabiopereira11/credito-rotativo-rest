package credito;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@org.springframework.test.context.ActiveProfiles("demo")
@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.security.test.context.support.WithMockUser(
        authorities = {"SCOPE_credit.evaluate", "SCOPE_credit.batch"})
class ApiTest {

    @Autowired MockMvc mvc;
    static final String ANA =
            """
            {"name":"Ana","cpf":"00000000001","creditScore":800,"currentInvoiceAmount":1200,
             "availableLimit":900,"latePayments":0,"spendingHistory":[800,900,1000]}
            """;

    ResultActions enviar(String caminho, String json) throws Exception {
        return mvc.perform(
                post("/api/v1/credit-evaluations" + caminho)
                        .contentType("application/json")
                        .content(json));
    }

    @Test
    void aprovaSemIdentificadoresPessoais() throws Exception {
        enviar("", ANA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedAmount").value(900))
                .andExpect(jsonPath("$.cpf").doesNotExist())
                .andExpect(jsonPath("$.name").doesNotExist());
    }

    @Test
    void relatorioEmOrdem() throws Exception {
        enviar("/batch", "{\"customers\":[" + ANA + "," + ANA.replace("800", "599") + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.approved").value(1))
                .andExpect(jsonPath("$.summary.rejected").value(1))
                .andExpect(jsonPath("$.summary.totalApprovedAmount").value(900))
                .andExpect(jsonPath("$.evaluations[1].status").value("REJECTED"))
                .andExpect(jsonPath("$.evaluations[1].reasons[0]").value("SCORE_BAIXO"));
    }

    @Test
    void validaLoteInteiro() throws Exception {
        enviar("/batch", "{\"customers\":[]}").andExpect(status().isBadRequest());
        enviar("/batch", "{\"customers\":[" + ANA + ",null]}").andExpect(status().isBadRequest());
        enviar("/batch", "{\"customers\":[" + ANA.replace("1200", "1.001") + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0]").value("customers[0].currentInvoiceAmount"));
    }

    @Test
    void rejeitaEntradaInvalida() throws Exception {
        for (String json :
                new String[] {
                    "{",
                    "{}",
                    ANA.replace("800", "1001"),
                    ANA.replace("800", "0.5"),
                    ANA.replace("00000000001", "123"),
                    ANA.replace(",1000", "")
                }) {
            enviar("", json).andExpect(status().isBadRequest());
        }
    }

    @Test
    void exigeObjetoComCustomers() throws Exception {
        enviar("/batch", "[" + ANA + "]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_JSON"));
    }

    @Test
    void aceitaCemMasRecusaCentoEUm() throws Exception {
        String cem = String.join(",", java.util.Collections.nCopies(100, ANA));
        enviar("/batch", "{\"customers\":[" + cem + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalCustomers").value(100));
        enviar("/batch", "{\"customers\":[" + cem + "," + ANA + "]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void indicaIndiceDoClienteInvalido() throws Exception {
        enviar("/batch", "{\"customers\":[" + ANA + "," + ANA.replace("800", "1001") + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0]").value("customers[1].creditScore"));
    }

    @Test
    void identificaDecisoesMesmoAoInverterOrdem() throws Exception {
        String a = ANA.replace("{", "{\"customerId\":\"CLI-001\",");
        String b = a.replace("CLI-001", "CLI-002").replace("800", "599");

        for (boolean invertido : new boolean[] {false, true}) {
            String itens = invertido ? b + "," + a : a + "," + b;
            String aprovado = "$.evaluations[" + (invertido ? 1 : 0) + "]";
            String recusado = "$.evaluations[" + (invertido ? 0 : 1) + "]";
            enviar("/batch", "{\"customers\":[" + itens + "]}")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(aprovado + ".customerId").value("CLI-001"))
                    .andExpect(jsonPath(aprovado + ".status").value("APPROVED"))
                    .andExpect(jsonPath(recusado + ".customerId").value("CLI-002"))
                    .andExpect(jsonPath(recusado + ".status").value("REJECTED"))
                    .andExpect(jsonPath(recusado + ".evaluationId").isNotEmpty())
                    .andExpect(jsonPath("$.summary.totalApprovedAmount").value(900))
                    .andExpect(jsonPath("$.evaluations[*].cpf").isEmpty())
                    .andExpect(jsonPath("$.evaluations[*].name").isEmpty());
        }
    }

    @Test
    void rejeitaReferenciaInvalidaSemEcoarValor() throws Exception {
        String invalido = ANA.replace("{", "{\"customerId\":\"00000000001\",");
        enviar("/batch", "{\"customers\":[" + ANA + "," + invalido + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0]").value("customers[1].customerId"))
                .andExpect(
                        content()
                                .string(
                                        org.hamcrest.Matchers.not(
                                                org.hamcrest.Matchers.containsString(
                                                        "00000000001"))));
    }

    @Test
    void preservaFormatoAnteriorQuandoIdAusente() throws Exception {
        enviar("/batch", "{\"customers\":[" + ANA + "]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluations[0].customerId").doesNotHaveJsonPath());
        enviar("", ANA).andExpect(jsonPath("$.customerId").doesNotHaveJsonPath());
    }

    @Test
    void aceitaAcimaDoAntigoTetoRespeitandoOsDigitosDoContrato() throws Exception {
        enviar("", ANA.replace("900", "1000000000.01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedAmount").value(960));
        enviar("", ANA.replace("900", "10000000000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0]").value("availableLimit"));
    }

    @Test
    void exigeTextoSemConversaoAutomatica() throws Exception {
        for (String valor : java.util.List.of("123", "1.5", "true")) {
            enviar("", ANA.replace("\"Ana\"", valor))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_JSON"));
        }

        String cpfNumerico = ANA.replace("\"00000000001\"", "12345678901");
        enviar("", cpfNumerico).andExpect(status().isBadRequest());
        enviar("/batch", "{\"customers\":[" + cpfNumerico + "]}")
                .andExpect(status().isBadRequest());
    }
}
