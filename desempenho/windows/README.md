# Desempenho da avaliação individual

Com a aplicação aquecida, a API concluiu 10.000 avaliações em 60 segundos e, em outra rodada de 60 segundos, concluiu 20.000. O k6 registrou zero falhas HTTP, zero iterações descartadas e zero chamadas acima de um segundo em ambas as etapas principais. Todos os checks de status HTTP, decisão e valor passaram.

![Latência das etapas principais em milissegundos](comparativo.png)

| Avaliações | Req/s | Média | Mediana | P95 | P99 | Máximo |
|---:|---:|---:|---:|---:|---:|---:|
| 10.000 | 166,66 | 2,28 ms | 2 ms | 3 ms | 4 ms | 8 ms |
| 20.000 | 333,33 | 2,23 ms | 2 ms | 4 ms | 6 ms | 39 ms |

A mediana permaneceu em 2 ms. A diferença aparece nas chamadas mais lentas. O P99 passou de 4 para 6 ms. O máximo representa uma observação extrema e pode variar entre execuções.

## Inicialização

Cada rodada começou com reinício da API e 30 segundos a 50 chamadas/s. O k6 registrou o aquecimento separadamente com `--no-thresholds`.

| Antes da carga | Concluídas | Descartadas | Acima de 1 s | Máximo |
|---|---:|---:|---:|---:|
| 10.000/min | 1.486 | 14 | 9 | 1,14 s |
| 20.000/min | 1.489 | 11 | 2 | 1,02 s |

O limite de um segundo foi excedido durante a inicialização. As iterações descartadas representam chamadas que o k6 deixou de iniciar. Investigar a inicialização com dados de CPU, JVM e logs antes de atribuir uma causa.

## Reprodução e escopo

Windows com Docker Desktop, Amazon Corretto 21, API 2.6 no perfil demo e k6 1.0.0. O gerador compartilha a rede do serviço credito. O script desempenho/carga.js usa constant-arrival-rate e JWT no POST /api/v1/credit-evaluations. Alterna os exemplos de aprovação de R$ 900 e recusa com valor zero.

1. Na raiz do projeto com o complemento k6, configure o aquecimento em compose.k6.yaml com `--no-thresholds -e RATE=3000 -e DURATION=30s`.
2. Na etapa principal mantenha os thresholds ativos e use `-e RATE=10000 -e DURATION=60s`. Execute `.\\testar-k6.cmd` no PowerShell e preserve resultado-k6.txt com outro nome.
3. Repita com RATE=20000 apenas na etapa principal. Restaure RATE=10000 ao final.

Os [dados agregados](resultados.csv) foram transcritos dos relatórios do k6 exibidos no terminal. A latência usa tempo_total, medido pelo cliente ao redor da chamada HTTP. Os máximos do aquecimento foram convertidos dos segundos arredondados exibidos. Uma rodada por taxa, com dois perfis fictícios e sem TLS ou balanceador externo, não estabelece capacidade máxima, disponibilidade contínua ou desempenho em produção.
