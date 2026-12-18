package credito;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class DocumentacaoTest {

    @Autowired MockMvc mvc;

    @Test
    void publicaSwaggerEContratos() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());

        for (String rota : new String[] {"", "/batch"}) {
            String base = "$.paths['/api/v1/credit-evaluations" + rota + "'].post";

            mvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(
                            jsonPath(base + ".requestBody.content['application/json'].examples")
                                    .isNotEmpty())
                    .andExpect(
                            jsonPath(base + ".responses['200'].content['application/json']")
                                    .exists())
                    .andExpect(
                            jsonPath(base + ".responses['400'].content['application/problem+json']")
                                    .exists());
        }
    }

    @Test
    void documentaLimitesFinanceiros() throws Exception {
        String base = "$.components.schemas.AvaliacaoRequest.properties.";
        ResultActions docs = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());

        for (String campo :
                new String[] {"currentInvoiceAmount", "availableLimit", "spendingHistory.items"}) {
            docs.andExpect(jsonPath(base + campo + ".minimum").value(0))
                    .andExpect(jsonPath(base + campo + ".maximum").value(9999999999.99))
                    .andExpect(jsonPath(base + campo + ".multipleOf").value(0.01));
        }
        docs.andExpect(jsonPath(base + "latePayments.minimum").value(0))
                .andExpect(jsonPath(base + "name.minLength").value(1))
                .andExpect(jsonPath(base + "spendingHistory.minItems").value(3))
                .andExpect(
                        jsonPath(
                                        "$.components.schemas.AvaliacaoLoteRequest.properties.customers.maxItems")
                                .value(100));
    }
}
