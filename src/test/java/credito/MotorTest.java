package credito;

import static org.junit.jupiter.api.Assertions.*;

import credito.dominio.*;
import credito.dominio.Motor;
import credito.dominio.calculo.CalculadoraTetoPorScore;
import credito.dominio.regras.*;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

class MotorTest {

    final Motor motor = PoliticaCreditoV1.criar();

    Perfil perfil(int score, String fatura, String limite, int atrasos) {
        return new Perfil(
                score,
                new BigDecimal(fatura),
                new BigDecimal(limite),
                atrasos,
                List.of(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
    }

    @Test
    void faixasEArredondamento() {
        assertEquals(
                new BigDecimal("0.50"),
                motor.avaliar(perfil(600, "1.01", "5.00", 1)).valorAprovado());

        assertEquals(
                new BigDecimal("0.50"),
                motor.avaliar(perfil(749, "1.00", "5.00", 0)).valorAprovado());

        assertEquals(
                new BigDecimal("0.80"),
                motor.avaliar(perfil(750, "1.00", "5.00", 0)).valorAprovado());

        assertEquals(
                new BigDecimal("0.70"),
                motor.avaliar(perfil(750, "1.00", "0.70", 0)).valorAprovado());
        assertFalse(motor.avaliar(perfil(750, "0.01", "0.70", 0)).aprovada());
    }

    @Test
    void fronteiraDaMedia() {
        assertTrue(motor.avaliar(perfil(800, "2.00", "5.00", 0)).aprovada());

        assertEquals(
                List.of("GASTO_ATIPICO"), motor.avaliar(perfil(800, "2.01", "5.00", 0)).motivos());
    }

    @Test
    void acumulaMotivos() {
        Motor.Decisao d = motor.avaliar(perfil(599, "2.01", "5.00", 2));

        assertEquals(new BigDecimal("0.00"), d.valorAprovado());
        assertEquals(List.of("SCORE_BAIXO", "ATRASOS", "GASTO_ATIPICO"), d.motivos());
    }

    @Test
    void valoresZerados() {
        Perfil p =
                new Perfil(
                        750,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        0,
                        java.util.Collections.nCopies(3, BigDecimal.ZERO));

        assertEquals(
                List.of("SEM_FATURA", "SEM_LIMITE", "SEM_HISTORICO_POSITIVO"),
                motor.avaliar(p).motivos());
    }

    @Test
    void validaEntrada() {
        assertThrows(IllegalArgumentException.class, () -> perfil(1001, "1.00", "5.00", 0));
        assertThrows(IllegalArgumentException.class, () -> perfil(750, "1.00", "-0.01", 0));
    }

    @Test
    void permiteTrocarRegra() {
        Motor nova =
                new Motor("teste", List.of(new RegraAtrasoComScore()), motor.calculadoraTeto());
        Perfil cliente = perfil(650, "1.00", "5.00", 1);
        assertTrue(motor.avaliar(cliente).aprovada());

        assertEquals(List.of("ATRASO_COM_SCORE_INFERIOR_A_700"), nova.avaliar(cliente).motivos());
    }

    @Test
    void protegeMotivos() {
        List<String> motivos = new java.util.ArrayList<>(List.of("ATRASOS"));
        Motor.Decisao decisao = Motor.Decisao.rejeitada(motivos);
        motivos.clear();
        assertFalse(decisao.aprovada());
        assertThrows(UnsupportedOperationException.class, () -> decisao.motivos().clear());
    }

    @Test
    void impedeDecisoesInconsistentes() {
        assertThrows(IllegalArgumentException.class, () -> Motor.Decisao.aprovada(BigDecimal.ZERO));
        assertThrows(
                IllegalArgumentException.class,
                () -> Motor.Decisao.aprovada(BigDecimal.ONE.negate()));
        assertThrows(IllegalArgumentException.class, () -> Motor.Decisao.rejeitada(List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Motor.Decisao(BigDecimal.ONE, List.of("ATRASOS")));
        assertThrows(
                ArithmeticException.class, () -> Motor.Decisao.aprovada(new BigDecimal("0.001")));
    }

    @Test
    void testaRegrasIsoladas() {
        Perfil cliente = perfil(599, "2.01", "0.00", 2);
        assertTrue(new RegraScore().reprova(cliente));
        assertTrue(new RegraAtrasos().reprova(cliente));
        assertTrue(new RegraLimiteDisponivel().reprova(cliente));
        assertTrue(new RegraGastoAtipico().reprova(cliente));
        assertFalse(new RegraFatura().reprova(cliente));
        assertFalse(new RegraHistoricoGastos().reprova(cliente));
        assertFalse(new RegraAtrasoComScore().reprova(cliente));
    }

    @Test
    void testaCalculadoraIsolada() {
        CalculadoraTetoPorScore calculadora = new CalculadoraTetoPorScore();

        assertEquals(new BigDecimal("0.50"), calculadora.calcular(perfil(749, "1.01", "9.00", 0)));
        assertEquals(new BigDecimal("0.80"), calculadora.calcular(perfil(750, "1.01", "9.00", 0)));
    }
}
