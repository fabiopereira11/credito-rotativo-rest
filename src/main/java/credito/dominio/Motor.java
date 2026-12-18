package credito.dominio;

import credito.dominio.calculo.CalculadoraTeto;
import credito.dominio.regras.RegraCredito;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record Motor(String versao, List<RegraCredito> regras, CalculadoraTeto calculadoraTeto) {

    public Motor {
        regras = List.copyOf(regras);
        Objects.requireNonNull(calculadoraTeto);
    }

    public Decisao avaliar(Perfil perfil) {

        List<String> motivos = identificarReprovacoes(perfil);

        if (!motivos.isEmpty()) {
            return Decisao.rejeitada(motivos);
        }

        BigDecimal valor = calcularValorAprovado(perfil);

        if (valor.signum() <= 0) {
            return Decisao.rejeitada(List.of("VALOR_INSUFICIENTE"));
        }

        return Decisao.aprovada(valor);
    }

    private List<String> identificarReprovacoes(Perfil perfil) {
        List<String> motivos = new ArrayList<>();

        for (RegraCredito regra : regras) {
            if (regra.reprova(perfil)) {
                motivos.add(regra.motivo());
            }
        }

        return motivos;
    }

    private BigDecimal calcularValorAprovado(Perfil perfil) {
        BigDecimal teto = calculadoraTeto.calcular(perfil);
        return perfil.valorFatura().min(perfil.limiteDisponivel()).min(teto);
    }

    public record Decisao(BigDecimal valorAprovado, List<String> motivos) {

        public Decisao {
            motivos = List.copyOf(motivos);
            valorAprovado = valorAprovado.setScale(2, RoundingMode.UNNECESSARY);

            if (motivos.isEmpty() && valorAprovado.signum() <= 0) {
                throw new IllegalArgumentException("A aprovação exige valor positivo.");
            }

            if (!motivos.isEmpty() && valorAprovado.signum() != 0) {
                throw new IllegalArgumentException("A recusa exige valor zero.");
            }

            for (String motivo : motivos) {
                if (motivo.isBlank()) {
                    throw new IllegalArgumentException("O motivo não pode estar em branco.");
                }
            }
        }

        public static Decisao aprovada(BigDecimal valor) {
            return new Decisao(valor, List.of());
        }

        public static Decisao rejeitada(List<String> motivos) {
            return new Decisao(BigDecimal.ZERO, motivos);
        }

        public boolean aprovada() {
            return motivos.isEmpty();
        }
    }
}
