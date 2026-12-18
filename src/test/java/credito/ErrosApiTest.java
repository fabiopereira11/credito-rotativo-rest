package credito;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@org.springframework.test.context.ActiveProfiles("demo")
@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.security.test.context.support.WithMockUser(
        authorities = {"SCOPE_credit.evaluate", "SCOPE_credit.batch"})
class ErrosApiTest {

    @Autowired MockMvc mvc;
    private static final String URL = "/api/v1/credit-evaluations";

    @Test
    void scoreInvalidoNaoExpoeDados() throws Exception {
        MvcResult resposta =
                mvc.perform(
                                post(URL)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(ApiTest.ANA.replaceFirst("800", "1001")))
                        .andExpect(status().isBadRequest())
                        .andExpect(
                                content()
                                        .contentTypeCompatibleWith(
                                                MediaType.APPLICATION_PROBLEM_JSON))
                        .andExpect(jsonPath("$.type").value("urn:rotativo:problema:invalid-fields"))
                        .andExpect(jsonPath("$.instance").value(URL))
                        .andExpect(jsonPath("$.status").value(400))
                        .andExpect(jsonPath("$.errors[0].field").value("creditScore"))
                        .andExpect(
                                jsonPath("$.errors[0].message")
                                        .value("Informe um score entre 0 e 1000."))
                        .andExpect(content().string(not(containsString("00000000001"))))
                        .andReturn();
        jsonPath("$.errorId").value(resposta.getResponse().getHeader("X-Error-Id")).match(resposta);
    }

    @Test
    void loteIdentificaGastoInvalidoDoSegundoCliente() throws Exception {
        String segundo = ApiTest.ANA.replace("[800,900,1000]", "[800,-1,1000]");
        String lote =
                """
                {"customers":[%s,%s]}
                """
                        .formatted(ApiTest.ANA, segundo);

        mvc.perform(post(URL + "/batch").contentType(MediaType.APPLICATION_JSON).content(lote))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("customers[1].spendingHistory[1]"))
                .andExpect(
                        jsonPath("$.errors[0].message")
                                .value(
                                        "Informe um valor não negativo com até 10 dígitos inteiros"
                                            + " e 2 casas decimais."));
    }

    @Test
    void jsonQuebradoNaoVazaConteudo() throws Exception {
        mvc.perform(
                        post(URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"cpf\":\"privado\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_JSON"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(content().string(not(containsString("privado"))));
    }

    @Test
    void preservaMetodosPermitidos() throws Exception {
        mvc.perform(get(URL))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void recusaDeCreditoContinuaSendoDecisao() throws Exception {
        mvc.perform(
                        post(URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(ApiTest.ANA.replaceFirst("800", "599")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(header().doesNotExist("X-Error-Id"));
    }
}
