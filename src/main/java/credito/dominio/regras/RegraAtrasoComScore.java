package credito.dominio.regras;

import credito.dominio.Perfil;

public final class RegraAtrasoComScore implements RegraCredito {

    private static final int SCORE_MINIMO_COM_ATRASO = 700;

    @Override
    public boolean reprova(Perfil perfil) {
        return perfil.quantidadeAtrasos() == 1 && perfil.score() < SCORE_MINIMO_COM_ATRASO;
    }

    @Override
    public String motivo() {
        return "ATRASO_COM_SCORE_INFERIOR_A_700";
    }
}
