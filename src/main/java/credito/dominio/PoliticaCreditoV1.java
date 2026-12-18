package credito.dominio;

import credito.dominio.calculo.CalculadoraTetoPorScore;
import credito.dominio.regras.*;

import java.util.List;

public final class PoliticaCreditoV1 {

    private PoliticaCreditoV1() {}

    public static Motor criar() {
        List<RegraCredito> regras =
                List.of(
                        new RegraScore(),
                        new RegraAtrasos(),
                        new RegraFatura(),
                        new RegraLimiteDisponivel(),
                        new RegraHistoricoGastos(),
                        new RegraGastoAtipico());

        return new Motor("sim-v1", regras, new CalculadoraTetoPorScore());
    }
}
