package credito.dominio.regras;

import credito.dominio.Perfil;

public final class RegraHistoricoGastos implements RegraCredito {

    @Override
    public boolean reprova(Perfil perfil) {
        return perfil.totalGastos().signum() == 0;
    }

    @Override
    public String motivo() {
        return "SEM_HISTORICO_POSITIVO";
    }
}
