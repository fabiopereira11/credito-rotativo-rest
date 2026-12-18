package credito.observabilidade;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.slf4j.*;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
// Executa antes do Spring Security para correlacionar também as respostas 401 e 403.
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class CorrelacaoHttp extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(CorrelacaoHttp.class);

    private static final String HEADER_CORRELACAO = "X-Correlation-Id";
    private static final String HEADER_ERRO = "X-Error-Id";
    private static final String CHAVE_MDC = "correlationId";
    private static final String API = "/api/v1/credit-evaluations";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String correlationId = UUID.randomUUID().toString();
        response.setHeader(HEADER_CORRELACAO, correlationId);

        try (MDC.MDCCloseable contexto = MDC.putCloseable(CHAVE_MDC, correlationId)) {
            processarRequisicao(request, response, filterChain);
        }
    }

    private void processarRequisicao(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        long inicio = System.nanoTime();
        boolean falha = true;

        try {
            filterChain.doFilter(request, response);
            falha = false;
        } finally {
            String caminho = request.getRequestURI().substring(request.getContextPath().length());

            if (caminho.startsWith("/api/")) {
                registrarLog(caminho, response, inicio, falha);
            }
        }
    }

    private void registrarLog(String caminho, HttpServletResponse response, long inicio, boolean falha) {

        int status = falha ? 500 : response.getStatus();
        long duracaoMicros = TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - inicio);
        LoggingEventBuilder evento = status >= 500 ? LOG.atError() : LOG.atInfo();

        evento.addKeyValue("statusHttp", status);
        evento.addKeyValue("duracaoMicros", duracaoMicros);
        evento.addKeyValue("operacao", identificarOperacao(caminho));

        if (response.containsHeader(HEADER_ERRO)) {
            evento.addKeyValue("errorId", response.getHeader(HEADER_ERRO));
        }

        evento.log("Requisição de crédito");
    }

    private String identificarOperacao(String caminho) {
        return switch (caminho) {
            case API -> "individual";
            case API + "/batch" -> "lote";
            default -> "desconhecida";
        };
    }
}
