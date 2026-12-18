package credito.observabilidade;

import credito.aplicacao.AvaliarCredito;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class MetricasCredito implements AvaliarCredito.RegistroMetricasAvaliacao {

    private static final org.slf4j.Logger LOG =
            org.slf4j.LoggerFactory.getLogger(MetricasCredito.class);
    private static final String METRICA_AVALIACOES = "credito.avaliacoes";
    private final MeterRegistry registry;

    public MetricasCredito(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void registrar(String politica, boolean aprovada, long duracaoNanos) {
        try {

            String resultado = aprovada ? "APPROVED" : "REJECTED";
            Timer timer = registry.timer(METRICA_AVALIACOES, "politica", politica, "resultado", resultado);
            timer.record(duracaoNanos, TimeUnit.NANOSECONDS);

        } catch (RuntimeException ex) {
            LOG.warn("Métrica de avaliação indisponível ({})", ex.getClass().getSimpleName());
        }
    }
}
