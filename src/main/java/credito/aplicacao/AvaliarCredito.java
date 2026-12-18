package credito.aplicacao;

import com.fasterxml.jackson.annotation.JsonInclude;

import credito.aplicacao.AvaliarCredito.Solicitacao;
import credito.dominio.Motor;
import credito.dominio.Perfil;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class AvaliarCredito {

    private final Motor motor;
    private final RegistroMetricasAvaliacao registroMetricas;

    @FunctionalInterface
    public interface RegistroMetricasAvaliacao {
        void registrar(String politica, boolean aprovada, long duracaoNanos);
    }

    public AvaliarCredito(Motor motor, RegistroMetricasAvaliacao registroMetricas) {
        this.registroMetricas = registroMetricas;
        this.motor = motor;
    }

    public record Solicitacao(String customerId, Perfil perfil) {}

    public enum StatusAvaliacao {
        APPROVED,
        REJECTED
    }

    public record Resultado(
            @JsonInclude(JsonInclude.Include.NON_NULL) String customerId,
            UUID evaluationId,
            StatusAvaliacao status,
            BigDecimal approvedAmount,
            String policyVersion,
            List<String> reasons) {
        public Resultado {
            reasons = List.copyOf(reasons);
        }
    }

    public record Resumo(
            int totalCustomers,
            int approved,
            int rejected,
            BigDecimal totalApprovedAmount) 
    {}

    public record Relatorio(Resumo summary, List<Resultado> evaluations) {

        public Relatorio {
            evaluations = List.copyOf(evaluations);
        }
    }

    public Resultado avaliar(Solicitacao solicitacao) {

        long inicio = System.nanoTime();

        Motor.Decisao decisao = motor.avaliar(solicitacao.perfil());

        long duracaoNanos = System.nanoTime() - inicio;

        registroMetricas.registrar(motor.versao(), decisao.aprovada(), duracaoNanos);

        StatusAvaliacao status = decisao.aprovada() ? StatusAvaliacao.APPROVED : StatusAvaliacao.REJECTED;

        return new Resultado(
                solicitacao.customerId(),
                UUID.randomUUID(),
                status,
                decisao.valorAprovado(),
                motor.versao(),
                decisao.motivos());
    }

    public Relatorio avaliarLote(List<Solicitacao> solicitacoes) {

        List<Resultado> resultados = solicitacoes.stream().map(this::avaliar).toList();

        int aprovados = (int) resultados.stream()
            .filter(resultado -> resultado.status() == StatusAvaliacao.APPROVED)
            .count();

        BigDecimal totalAprovado = resultados.stream()
            .map(Resultado::approvedAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalClientes = resultados.size();

        Resumo resumo = new Resumo(totalClientes, aprovados, totalClientes - aprovados, totalAprovado);

        return new Relatorio(resumo, resultados);
    }
}
