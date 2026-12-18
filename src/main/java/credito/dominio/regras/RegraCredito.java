package credito.dominio.regras;

import credito.dominio.Perfil;

public interface RegraCredito {

    boolean reprova(Perfil perfil);

    String motivo();
}
