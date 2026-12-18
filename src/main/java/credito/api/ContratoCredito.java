package credito.api;

import credito.aplicacao.AvaliarCredito.Relatorio;
import credito.aplicacao.AvaliarCredito.Resultado;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "jwt")
@ApiResponse(
        responseCode = "401",
        description = "Token ausente, inválido ou expirado",
        content = @Content(mediaType = "application/problem+json"))
@ApiResponse(
        responseCode = "403",
        description = "Escopo insuficiente",
        content = @Content(mediaType = "application/problem+json"))
@ApiResponse(responseCode = "500",
            description = "Falha interna. Informe o X-Error-Id ao suporte.",
            content = @Content( mediaType = "application/problem+json",
                schema = @Schema(implementation = DocumentacaoApi.Problema.class)))
@Tag(name = "Crédito rotativo")
@ApiResponse(responseCode = "400", description = "JSON incompatível ou campos inválidos. X-Error-Id identifica a ocorrência.",
        content = @Content(mediaType = "application/problem+json",
                        schema = @Schema(implementation = DocumentacaoApi.Problema.class),
                        examples = @ExampleObject(value = Exemplos.ERRO)))
public interface ContratoCredito {

    @Operation(
            summary = "Avaliar um cliente",
            description = "Exige credit.evaluate. Uma recusa de crédito é uma decisão válida e retorna" + " HTTP 200.",
            requestBody =
                    @RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            mediaType = "application/json",
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    AvaliacaoRequest.class),
                                            examples = {
                                                @ExampleObject(
                                                        name = "Aprovado",
                                                        value = Exemplos.APROVADO),
                                                @ExampleObject(
                                                        name = "Reprovado",
                                                        value = Exemplos.REPROVADO),
                                                @ExampleObject(
                                                        name = "Score inválido",
                                                        value = Exemplos.INVALIDO),
                                                @ExampleObject(
                                                        name = "Comparar políticas",
                                                        value = Exemplos.COMPARAR)
                                            })))
    @ApiResponse(
            responseCode = "200",
            description = "Decisão com valor em reais e motivos de recusa",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Resultado.class)))
    Resultado avaliar(AvaliacaoRequest cliente);

    @Operation(
            summary = "Avaliar um lote de clientes",
            description =
                    "Exige credit.batch. De 1 a 100 clientes. A ordem é preservada. Cada decisão"
                        + " devolve o customerId quando informado. Um item inválido impede a"
                        + " avaliação do lote.",
            requestBody =
                    @RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            mediaType = "application/json",
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    AvaliacaoLoteRequest.class),
                                            examples = {
                                                @ExampleObject(
                                                        name = "Duas decisões",
                                                        value = Exemplos.LOTE),
                                                @ExampleObject(
                                                        name = "Segundo cliente inválido",
                                                        value = Exemplos.LOTE_INVALIDO)
                                            })))
    @ApiResponse(
            responseCode = "200",
            description = "Resumo e decisões individuais na ordem de entrada",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Relatorio.class)))
    Relatorio avaliarLote(AvaliacaoLoteRequest lote);
}
