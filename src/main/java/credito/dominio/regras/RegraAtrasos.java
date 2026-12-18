package credito.dominio.regras;

import credito.dominio.Perfil;

public final class RegraAtrasos implements RegraCredito {

    private static final int PRIMEIRO_ATRASO_REPROVADO = 2;

    @Override
    public boolean reprova(Perfil perfil) {
        return perfil.quantidadeAtrasos() >= PRIMEIRO_ATRASO_REPROVADO;
    }

    @Override
    public String motivo() {
        return "ATRASOS";
    }
}
