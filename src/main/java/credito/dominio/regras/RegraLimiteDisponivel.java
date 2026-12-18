package credito.dominio.regras;

import credito.dominio.Perfil;

public final class RegraLimiteDisponivel implements RegraCredito {

    @Override
    public boolean reprova(Perfil perfil) {
        return perfil.limiteDisponivel().signum() == 0;
    }

    @Override
    public String motivo() {
        return "SEM_LIMITE";
    }
}
