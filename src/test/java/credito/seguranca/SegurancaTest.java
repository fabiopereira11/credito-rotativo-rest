package credito.seguranca;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.*;
import java.time.Instant;
import java.util.List;

@SpringBootTest
@org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class SegurancaTest {

    @Autowired MockMvc mvc;
    @Autowired JwtEncoder encoder;
    static final String API = "/api/v1/credit-evaluations";

    @Test
    void semTokenAntesDaValidacao() throws Exception {
        mvc.perform(post(API).contentType("application/json").content("{"))
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void tokenInvalido() throws Exception {
        mvc.perform(post(API).header("Authorization", "Bearer invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void individualNaoPermiteLote() throws Exception {
        String token = "Bearer " + TokensDemo.emitir(encoder, "credit.evaluate");

        mvc.perform(
                        post(API)
                                .header("Authorization", token)
                                .contentType("application/json")
                                .content(Files.readString(Path.of("exemplos", "Aprovado.json"))))
                .andExpect(status().isOk());

        mvc.perform(post(API + "/batch").header("Authorization", token))
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void loteAutorizado() throws Exception {
        mvc.perform(
                        post(API + "/batch")
                                .header(
                                        "Authorization",
                                        "Bearer " + TokensDemo.emitir(encoder, "credit.batch"))
                                .contentType("application/json")
                                .content(Files.readString(Path.of("exemplos", "Lote.json"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalCustomers").value(2));
    }

    @Test
    void swaggerExigeBearer() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.securitySchemes.jwt.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['" + API + "'].post.security[0].jwt").exists())
                .andExpect(jsonPath("$.paths['" + API + "/batch'].post.responses['403']").exists());
    }

    @Test
    void saudePublicaEMetricasRestritas() throws Exception {
        mvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Correlation-Id"));

        mvc.perform(
                        get("/actuator/metrics")
                                .header(
                                        "Authorization",
                                        "Bearer "
                                                + TokensDemo.emitir(
                                                        encoder, "credit.evaluate credit.batch")))
                .andExpect(status().isForbidden());
        String leitura = "Bearer " + TokensDemo.emitir(encoder, "metrics.read");

        mvc.perform(get("/actuator/prometheus").header("Authorization", leitura))
                .andExpect(status().isOk());

        mvc.perform(post(API).header("Authorization", leitura)).andExpect(status().isForbidden());
    }

    @Autowired io.micrometer.core.instrument.MeterRegistry registry;

    private long avaliacoes(String resultado) {
        return registry.find("credito.avaliacoes").tag("resultado", resultado).timers().stream()
                .mapToLong(io.micrometer.core.instrument.Timer::count)
                .sum();
    }

    @Test
    void loteContaClientesEIgnoraFalhaDeValidacao() throws Exception {
        long aprovados = avaliacoes("APPROVED");
        long recusados = avaliacoes("REJECTED");
        String acesso = "Bearer " + TokensDemo.emitir(encoder, "credit.evaluate credit.batch");
        MockHttpServletResponse resposta =
                mvc.perform(
                                post(API + "/batch")
                                        .header("Authorization", acesso)
                                        .contentType("application/json")
                                        .content(Files.readString(Path.of("exemplos", "Lote.json"))))
                        .andExpect(status().isOk())
                        .andExpect(header().exists("X-Correlation-Id"))
                        .andReturn()
                        .getResponse();

        mvc.perform(
                        post(API)
                                .header("Authorization", acesso)
                                .contentType("application/json")
                                .content(Files.readString(Path.of("exemplos", "Invalido.json"))))
                .andExpect(status().isBadRequest())
                .andExpect(
                        header().string(
                                        "X-Correlation-Id",
                                        org.hamcrest.Matchers.not(
                                                resposta.getHeader("X-Correlation-Id"))));
        org.junit.jupiter.api.Assertions.assertEquals(aprovados + 1, avaliacoes("APPROVED"));
        org.junit.jupiter.api.Assertions.assertEquals(recusados + 1, avaliacoes("REJECTED"));
    }

    private JwtClaimsSet.Builder claimsBase() {
        return JwtClaimsSet.builder()
                .issuer(TokensDemo.EMISSOR)
                .audience(List.of(TokensDemo.AUDIENCIA))
                .subject("cliente-teste")
                .issuedAt(Instant.now().minusSeconds(600))
                .claim("scope", "credit.evaluate");
    }

    private void verificarNaoAutorizado(JwtClaimsSet.Builder claims) throws Exception {
        String token = encoder.encode(JwtEncoderParameters.from(claims.build())).getTokenValue();
        verificarTokenRecusado(token);
    }

    private void verificarTokenRecusado(String token) throws Exception {
        mvc.perform(post(API).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void tokenExpirado() throws Exception {
        verificarNaoAutorizado(claimsBase().expiresAt(Instant.now().minusSeconds(300)));
    }

    @Test
    void tokenSemExpiracao() throws Exception {
        verificarNaoAutorizado(claimsBase());
    }

    @Test
    void emissorIncorreto() throws Exception {
        verificarNaoAutorizado(
                claimsBase()
                        .issuer("https://outro.invalid")
                        .expiresAt(Instant.now().plusSeconds(300)));
    }

    @Test
    void audienciaIncorreta() throws Exception {
        verificarNaoAutorizado(
                claimsBase()
                        .audience(List.of("outra-api"))
                        .expiresAt(Instant.now().plusSeconds(300)));
    }

    @Test
    void assinaturaDeOutraChave() throws Exception {
        TokensDemo demo = new TokensDemo();
        JwtEncoder outroEmissor = demo.emissorDemo(demo.chavesDemo());
        verificarTokenRecusado(TokensDemo.emitir(outroEmissor, "credit.evaluate"));
    }

    @Test
    void tokenDeMetricasNaoPermiteAvaliarCredito() throws Exception {
        String token = TokensDemo.emitir(encoder, "metrics.read");

        mvc.perform(post(API).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
