package credito.api;

import credito.aplicacao.AvaliarCredito;
import credito.aplicacao.AvaliarCredito.Relatorio;
import credito.aplicacao.AvaliarCredito.Resultado;
import credito.aplicacao.AvaliarCredito.Solicitacao;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/credit-evaluations")
public class AvaliacaoController implements ContratoCredito {

    private final AvaliarCredito casoDeUso;

    public AvaliacaoController(AvaliarCredito casoDeUso) {
        this.casoDeUso = casoDeUso;
    }

    @Override
    @PostMapping
    public Resultado avaliar(@Valid @RequestBody AvaliacaoRequest cliente) {
        return casoDeUso.avaliar(cliente.paraSolicitacao());
    }

    @Override
    @PostMapping("/batch")
    public Relatorio avaliarLote(@Valid @RequestBody AvaliacaoLoteRequest lote) {
        List<Solicitacao> solicitacoes = lote.customers().stream().map(AvaliacaoRequest::paraSolicitacao).toList();
        return casoDeUso.avaliarLote(solicitacoes);
    }
}
