package credito;

import static org.junit.jupiter.api.Assertions.*;

import credito.dominio.Motor;
import credito.dominio.Perfil;
import credito.dominio.PoliticaCreditoV1;
import credito.dominio.PoliticaCreditoV2;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

class PoliticaCreditoV2Test {

    private final Motor v1 = PoliticaCreditoV1.criar();
    private final Motor v2 = PoliticaCreditoV2.criar();

    private Perfil perfil(int score, int atrasos) {
        return new Perfil(
                score,
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(900),
                atrasos,
                List.of(
                        BigDecimal.valueOf(800),
                        BigDecimal.valueOf(900),
                        BigDecimal.valueOf(1000)));
    }

    @Test
    void extensaoPreservaVersaoAnterior() {
        Perfil cliente = perfil(699, 1);

        assertEquals(new BigDecimal("500.00"), v1.avaliar(cliente).valorAprovado());
        Motor.Decisao resultado = v2.avaliar(cliente);

        assertEquals(new BigDecimal("0.00"), resultado.valorAprovado());
        assertEquals(List.of("ATRASO_COM_SCORE_INFERIOR_A_700"), resultado.motivos());
    }

    @Test
    void fronteiras() {
        assertTrue(v2.avaliar(perfil(700, 1)).aprovada());
        assertTrue(v2.avaliar(perfil(699, 0)).aprovada());

        assertEquals(List.of("ATRASOS"), v2.avaliar(perfil(699, 2)).motivos());
    }

    @Test
    void agregaMotivosNaOrdemDeRegistro() {
        assertEquals(
                List.of("SCORE_BAIXO", "ATRASO_COM_SCORE_INFERIOR_A_700"),
                v2.avaliar(perfil(599, 1)).motivos());
    }

    @Test
    void versaoInexistenteFalhaSemFallback() {
        assertThrows(
                IllegalArgumentException.class, () -> new ConfiguracaoPoliticas().motor("erro"));
    }
}
