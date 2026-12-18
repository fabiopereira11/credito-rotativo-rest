package credito.api;

import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestControllerAdvice
public class ErrosApi extends ResponseEntityExceptionHandler {

    public record Violacao(String field, String message) {}

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        List<Violacao> erros =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(
                                erro ->
                                        new Violacao(
                                                erro.getField(),
                                                Objects.requireNonNullElse(
                                                        erro.getDefaultMessage(),
                                                        "Campo inválido.")))
                        .distinct()
                        .toList();
        ProblemDetail problema =
                criarProblema(
                        status,
                        "invalid-fields",
                        "Dados inválidos",
                        "Corrija os campos indicados e envie a solicitação novamente.",
                        "INVALID_FIELDS",
                        erros);

        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        ProblemDetail problema =
                criarProblema(
                        status,
                        "invalid-json",
                        "Corpo da requisição inválido",
                        "Verifique a sintaxe do JSON, os nomes e os tipos dos campos.",
                        "INVALID_JSON",
                        List.of());

        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    @ExceptionHandler(RuntimeException.class)
    protected ResponseEntity<Object> falhaInesperada(RuntimeException ex, WebRequest request) {
        // O filtro registra os IDs de correlação e erro. A mensagem original pode conter dados
        // pessoais.
        logger.error(
                "Falha no processamento da requisição (" + ex.getClass().getSimpleName() + ")");
        ProblemDetail erro =
                criarProblema(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "internal-error",
                        "Erro interno",
                        "Não foi possível concluir a solicitação.",
                        "INTERNAL_ERROR",
                        List.of());

        return handleExceptionInternal(
                ex, erro, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    private ProblemDetail criarProblema(
            HttpStatusCode status,
            String tipo,
            String titulo,
            String detalhe,
            String codigo,
            List<Violacao> erros) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setType(URI.create("urn:rotativo:problema:" + tipo));
        problema.setTitle(titulo);
        problema.setProperty("code", codigo);
        problema.setProperty(
                "fields", erros.stream().map(Violacao::field).distinct().sorted().toList());
        problema.setProperty("errors", erros);

        return problema;
    }

    // Os cabeçalhos do Spring podem ser somente leitura, como em respostas 405.
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        HttpHeaders headersResposta = new HttpHeaders();
        headersResposta.putAll(headers);
        String errorId = UUID.randomUUID().toString();
        headersResposta.set("X-Error-Id", errorId);

        if (body instanceof ProblemDetail problema) {
            problema.setProperty("errorId", errorId);
        }

        return super.createResponseEntity(body, headersResposta, status, request);
    }
}
