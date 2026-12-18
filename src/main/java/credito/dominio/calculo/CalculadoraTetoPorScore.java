package credito.dominio.calculo;

import credito.dominio.Perfil;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CalculadoraTetoPorScore implements CalculadoraTeto {

    private static final int SCORE_SUPERIOR = 750;
    private static final BigDecimal PERCENTUAL_BASE = new BigDecimal("0.50");
    private static final BigDecimal PERCENTUAL_SUPERIOR = new BigDecimal("0.80");

    @Override
    public BigDecimal calcular(Perfil perfil) {
        BigDecimal percentual = PERCENTUAL_BASE;

        if (perfil.score() >= SCORE_SUPERIOR) {
            percentual = PERCENTUAL_SUPERIOR;
        }

        return perfil.valorFatura().multiply(percentual).setScale(2, RoundingMode.DOWN);
    }
}
