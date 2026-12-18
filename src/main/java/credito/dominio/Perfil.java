package credito.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record Perfil(
        int score,
        BigDecimal valorFatura,
        BigDecimal limiteDisponivel,
        int quantidadeAtrasos,
        List<BigDecimal> historicoGastos) {
    public static final int MESES_HISTORICO = 3;

    public Perfil {
        if (score < 0 || score > 1000) {
            throw new IllegalArgumentException("O score deve estar entre 0 e 1000.");
        }

        if (quantidadeAtrasos < 0) {
            throw new IllegalArgumentException("A quantidade de atrasos não pode ser negativa.");
        }

        if (historicoGastos == null || historicoGastos.size() != MESES_HISTORICO) {
            throw new IllegalArgumentException("Informe os três gastos mensais.");
        }

        valorFatura = validarValor(valorFatura, "Fatura");
        limiteDisponivel = validarValor(limiteDisponivel, "Limite disponível");
        historicoGastos =
                historicoGastos.stream().map(valor -> validarValor(valor, "Gasto mensal")).toList();
    }

    private static BigDecimal validarValor(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0) {
            throw new IllegalArgumentException(campo + " deve ser informado e não negativo.");
        }

        try {
            return valor.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(campo + " deve ser representável em centavos.", ex);
        }
    }

    public BigDecimal totalGastos() {
        BigDecimal total = BigDecimal.ZERO;

        for (BigDecimal gasto : historicoGastos) {
            total = total.add(gasto);
        }

        return total;
    }
}
