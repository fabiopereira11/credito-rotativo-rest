package credito.dominio.calculo;

import credito.dominio.Perfil;

import java.math.BigDecimal;

public interface CalculadoraTeto {

    BigDecimal calcular(Perfil perfil);
}
