package credito.dominio;

import credito.dominio.regras.RegraAtrasoComScore;
import credito.dominio.regras.RegraCredito;

import java.util.ArrayList;

public final class PoliticaCreditoV2 {

    private PoliticaCreditoV2() {}

    public static Motor criar() {
        Motor base = PoliticaCreditoV1.criar();
        ArrayList<RegraCredito> regras = new ArrayList<>(base.regras());
        regras.add(new RegraAtrasoComScore());

        return new Motor("sim-v2", regras, base.calculadoraTeto());
    }
}
