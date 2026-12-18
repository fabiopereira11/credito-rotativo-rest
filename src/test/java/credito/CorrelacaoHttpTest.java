package credito;

import static org.junit.jupiter.api.Assertions.*;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import credito.observabilidade.CorrelacaoHttp;

import org.junit.jupiter.api.*;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

class CorrelacaoHttpTest {

    private final CorrelacaoHttp filtro = new CorrelacaoHttp();
    private final MockHttpServletRequest request =
            new MockHttpServletRequest("POST", "/api/v1/credit-evaluations");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final Logger logger = (Logger) LoggerFactory.getLogger(CorrelacaoHttp.class);
    private final ListAppender<ILoggingEvent> eventos = new ListAppender<>();

    @BeforeEach
    void capturarEventos() {
        eventos.start();
        logger.addAppender(eventos);
    }

    @AfterEach
    void encerrarCaptura() {
        logger.detachAppender(eventos);
        eventos.stop();
    }

    @Test
    void limpaMdcAposSucesso() throws Exception {
        filtro.doFilter(
                request,
                response,
                (req, res) -> {
                    assertNotNull(MDC.get("correlationId"));

                    assertEquals(response.getHeader("X-Correlation-Id"), MDC.get("correlationId"));
                });
        assertNull(MDC.get("correlationId"));
    }

    @Test
    void limpaMdcMesmoQuandoPropagaExcecao() {
        assertThrows(
                IOException.class,
                () ->
                        filtro.doFilter(
                                request,
                                response,
                                (req, res) -> {
                                    assertNotNull(MDC.get("correlationId"));
                                    throw new IOException("falha simulada");
                                }));
        assertNull(MDC.get("correlationId"));
    }

    @Test
    void naoRegistraCpfNemToken() throws Exception {
        request.addHeader("Authorization", "Bearer token-ficticio");
        request.setContent("{\"cpf\":\"00000000001\"}".getBytes(StandardCharsets.UTF_8));
        filtro.doFilter(request, response, (req, res) -> {});

        assertEquals(1, eventos.list.size());
        ILoggingEvent evento = eventos.list.getFirst();
        String registro =
                evento.getFormattedMessage()
                        + evento.getKeyValuePairs()
                        + evento.getMDCPropertyMap();
        assertFalse(registro.contains("00000000001"));
        assertFalse(registro.contains("token-ficticio"));
    }

    @Test
    void outraRotaTerminadaEmBatchNaoContaComoLote() throws Exception {
        request.setRequestURI("/api/outra/batch");
        filtro.doFilter(request, response, (req, res) -> {});
        assertTrue(
                eventos.list.getFirst().getKeyValuePairs().stream()
                        .anyMatch(
                                par ->
                                        par.key.equals("operacao")
                                                && par.value.equals("desconhecida")));
    }
}
