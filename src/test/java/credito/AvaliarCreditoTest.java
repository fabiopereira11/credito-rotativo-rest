package credito;

import static org.junit.jupiter.api.Assertions.*;

import credito.aplicacao.AvaliarCredito;
import credito.aplicacao.AvaliarCredito.*;
import credito.dominio.Perfil;
import credito.dominio.PoliticaCreditoV1;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

class AvaliarCreditoTest {

    @Test
    void preservaListasDoRelatorio() {
        List<String> motivos = new ArrayList<>(List.of("SCORE_BAIXO"));
        Resultado resultado =
                new Resultado(
                        "A",
                        UUID.randomUUID(),
                        StatusAvaliacao.REJECTED,
                        BigDecimal.ZERO,
                        "sim-v1",
                        motivos);
        List<Resultado> resultados = new ArrayList<>(List.of(resultado));
        Relatorio relatorio = new Relatorio(new Resumo(1, 0, 1, BigDecimal.ZERO), resultados);
        motivos.clear();
        resultados.clear();

        assertEquals(List.of("SCORE_BAIXO"), relatorio.evaluations().getFirst().reasons());
        assertThrows(UnsupportedOperationException.class, () -> resultado.reasons().clear());
        assertThrows(UnsupportedOperationException.class, () -> relatorio.evaluations().clear());
    }

    @Test
    void somaCentavosEAvaliaUmaVezPorCliente() {
        List<Boolean> registros = new ArrayList<>();
        AvaliarCredito caso =
                new AvaliarCredito(
                        PoliticaCreditoV1.criar(),
                        (politica, aprovada, duracao) -> registros.add(aprovada));
        Relatorio relatorio =
                caso.avaliarLote(List.of(cliente("A", 600), cliente("B", 599), cliente("C", 750)));

        assertEquals(new Resumo(3, 2, 1, new BigDecimal("1.43")), relatorio.summary());
        assertEquals(List.of(true, false, true), registros);
    }

    private Solicitacao cliente(String id, int score) {
        return new Solicitacao(
                id,
                new Perfil(
                        score,
                        new BigDecimal("1.10"),
                        BigDecimal.TEN,
                        0,
                        List.of(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE)));
    }
}
