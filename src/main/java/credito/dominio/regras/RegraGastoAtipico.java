package credito.dominio.regras;

import credito.dominio.Perfil;

import java.math.BigDecimal;

public final class RegraGastoAtipico implements RegraCredito {

    @Override
    public boolean reprova(Perfil perfil) {
        BigDecimal total = perfil.totalGastos();

        if (total.signum() == 0) {
            return false;
        }

        // Fatura > dobro da média, sem arredondar a divisão por três.
        BigDecimal faturaMultiplicada =
                perfil.valorFatura().multiply(BigDecimal.valueOf(Perfil.MESES_HISTORICO));
        BigDecimal dobroDosGastos = total.multiply(BigDecimal.valueOf(2));

        return faturaMultiplicada.compareTo(dobroDosGastos) > 0;
    }

    @Override
    public String motivo() {
        return "GASTO_ATIPICO";
    }
}
