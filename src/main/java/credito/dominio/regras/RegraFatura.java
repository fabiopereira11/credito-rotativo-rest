package credito.dominio.regras;

import credito.dominio.Perfil;

public final class RegraFatura implements RegraCredito {

    @Override
    public boolean reprova(Perfil perfil) {
        return perfil.valorFatura().signum() == 0;
    }

    @Override
    public String motivo() {
        return "SEM_FATURA";
    }
}
