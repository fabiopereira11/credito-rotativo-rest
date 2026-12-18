package credito.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AvaliacaoLoteRequest(
        @NotNull(message = "Preenchimento obrigatório.")
        @Size(min = 1, max = 100, message = "Envie de {min} a {max} clientes.")
        List<@NotNull(message = "Preenchimento obrigatório.") @Valid AvaliacaoRequest>
        customers)
{}
