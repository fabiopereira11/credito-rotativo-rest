package credito.dominio.regras;

import credito.dominio.Perfil;

public final class RegraScore implements RegraCredito {

    private static final int SCORE_MINIMO = 600;

    @Override
    public boolean reprova(Perfil perfil) {
        return perfil.score() < SCORE_MINIMO;
    }

    @Override
    public String motivo() {
        return "SCORE_BAIXO";
    }
}
