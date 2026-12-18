package credito;

import static org.junit.jupiter.api.Assertions.*;

import credito.dominio.Motor;
import credito.dominio.Perfil;
import credito.dominio.PoliticaCreditoV1;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

class PerfilTest {

    private Perfil criar(String fatura, List<BigDecimal> gastos) {
        return new Perfil(600, new BigDecimal(fatura), BigDecimal.TEN, 0, gastos);
    }

    @Test
    void preservaHistoricoDaCriacao() {
        List<BigDecimal> gastos = new ArrayList<>(Collections.nCopies(3, BigDecimal.ONE));
        Perfil perfil = criar("1", gastos);
        gastos.clear();

        assertEquals(Collections.nCopies(3, new BigDecimal("1.00")), perfil.historicoGastos());
        assertThrows(UnsupportedOperationException.class, () -> perfil.historicoGastos().clear());
    }

    @Test
    void rejeitaHistoricoAusenteOuIncompleto() {
        assertThrows(IllegalArgumentException.class, () -> criar("1", null));
        assertThrows(IllegalArgumentException.class, () -> criar("1", List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> criar("1", Arrays.asList(BigDecimal.ONE, null, BigDecimal.ONE)));
    }

    @Test
    void rejeitaFracaoDeCentavoNaEntrada() {
        IllegalArgumentException erro =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> criar("1.001", Collections.nCopies(3, BigDecimal.ONE)));
        assertTrue(erro.getMessage().contains("Fatura"));
    }

    @Test
    void arredondaSomenteOTetoParaBaixo() {
        Perfil perfil = criar("1.01", Collections.nCopies(3, BigDecimal.ONE));

        assertEquals(
                new BigDecimal("0.50"), PoliticaCreditoV1.criar().avaliar(perfil).valorAprovado());
    }

    @Test
    void comparaMediaPeriodicaSemArredondamento() {
        List<BigDecimal> gastos = List.of(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO);
        Motor motor = PoliticaCreditoV1.criar();
        assertTrue(motor.avaliar(criar("0.66", gastos)).aprovada());

        assertEquals(List.of("GASTO_ATIPICO"), motor.avaliar(criar("0.67", gastos)).motivos());
    }
}
