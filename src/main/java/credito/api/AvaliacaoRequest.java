package credito.api;

import credito.aplicacao.AvaliarCredito.Solicitacao;
import credito.dominio.Perfil;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

public record AvaliacaoRequest(
        @Schema(description = "Referência externa opcional. Use um código sem dados pessoais.", example = "CLI-001")
        @Pattern(regexp = "[A-Za-z][A-Za-z0-9_-]{0,63}",
                message = "Comece com uma letra e use até 64 letras ASCII, dígitos, hífens ou sublinhados.")
        String customerId,

        @Schema(description = "Nome fictício, com pelo menos um caractere não branco.", example = "Ana")
        @NotBlank(message = "Preenchimento obrigatório.")
        @Size(min = 1, max = 150, message = "Use até {max} caracteres.")
        String name,

        @NotNull(message = "Preenchimento obrigatório.")
        @Pattern(regexp = "[0-9]{11}", message = "Informe 11 dígitos.")
        @Schema(description = "CPF fictício com 11 dígitos, sem pontuação.")
        String cpf,

        @NotNull(message = "Preenchimento obrigatório.")
        @Min(value = 0, message = "Informe um score entre {value} e 1000.")
        @Max(value = 1000, message = "Informe um score entre 0 e {value}.")
        @Schema(description = "Score inteiro de 0 a 1000.")
        Integer creditScore,

        @NotNull(message = "Preenchimento obrigatório.")
        @PositiveOrZero(message = AvaliacaoRequest.VALOR_INVALIDO)
        @Digits(integer = 10, fraction = 2, message = AvaliacaoRequest.VALOR_INVALIDO)
        @Schema(description = "Fatura atual em reais, com até duas casas decimais.",
                minimum = "0", maximum = "9999999999.99", multipleOf = 0.01)
        BigDecimal currentInvoiceAmount,

        @NotNull(message = "Preenchimento obrigatório.")
        @PositiveOrZero(message = AvaliacaoRequest.VALOR_INVALIDO)
        @Digits(integer = 10, fraction = 2, message = AvaliacaoRequest.VALOR_INVALIDO)
        @Schema(description = "Limite disponível em reais, com até duas casas decimais.",
                minimum = "0", maximum = "9999999999.99", multipleOf = 0.01)
        BigDecimal availableLimit,

        @NotNull(message = "Preenchimento obrigatório.")
        @PositiveOrZero(message = "Informe um inteiro não negativo.")
        @Schema(description = "Quantidade de atrasos nos últimos 12 meses.", minimum = "0")
        Integer latePayments,

        @NotNull(message = "Preenchimento obrigatório.")
        @Size(min = 3, max = 3, message = "Informe os três gastos mensais.")
        @ArraySchema(arraySchema = @Schema(description = "Gastos em reais dos três meses anteriores, do mais antigo ao recente."),
                schema = @Schema(type = "number", minimum = "0", maximum = "9999999999.99", multipleOf = 0.01),
                minItems = 3, maxItems = 3)
        List<@NotNull(message = "Preenchimento obrigatório.")
             @PositiveOrZero(message = AvaliacaoRequest.VALOR_INVALIDO)
             @Digits(integer = 10, fraction = 2, message = AvaliacaoRequest.VALOR_INVALIDO)
             BigDecimal> spendingHistory) {

    private static final String VALOR_INVALIDO = "Informe um valor não negativo com até 10 dígitos inteiros e 2 casas decimais.";

    Solicitacao paraSolicitacao() {
        return new Solicitacao(customerId, paraPerfil());
    }

    private Perfil paraPerfil() {
        return new Perfil(creditScore, currentInvoiceAmount, availableLimit, latePayments, spendingHistory);
    }
}
