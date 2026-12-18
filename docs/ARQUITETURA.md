# Crédito rotativo | Arquitetura da simulação

O fluxo principal é **uma decisão por requisição**. O consumidor envia um cliente a `POST /api/v1/credit-evaluations` e recebe o resultado na mesma chamada. Requisições independentes podem estar em andamento ao mesmo tempo. A API simula a concessão com dados fictícios, sem reservar limite, movimentar dinheiro ou persistir histórico.

[Execução e exemplos](../README.md) · [Requisitos e testes](REQUISITOS.md) · [Medições da versão 3.0](../desempenho/v3) · [Operação](../OPERACAO.md)

## Avaliação individual

![Da requisição de um cliente à decisão HTTP](fluxo.png)

1. **Correlação e acesso.** `CorrelacaoHttp` gera o identificador da requisição antes da autenticação. O Spring Security valida o JWT e exige o escopo `credit.evaluate`. A ausência de um token válido gera HTTP 401. Um token válido sem a permissão necessária gera HTTP 403.
2. **Validação.** O Spring MVC converte o JSON e valida `AvaliacaoRequest`. Um score de 1001 gera HTTP 400 antes de chamar o motor. Nome e CPF ficam fora de `Perfil`. Valores em reais usam `BigDecimal`, com até dez dígitos inteiros e duas casas decimais.
3. **Decisão.** [AvaliarCredito](../src/main/java/credito/aplicacao/AvaliarCredito.java) chama o [Motor](../src/main/java/credito/dominio/Motor.java) e mede o tempo de execução. O motor avalia todas as regras, reúne os motivos de recusa e calcula o valor para os elegíveis.
4. **Resposta.** A API retorna `evaluationId`, `status`, `approvedAmount`, `policyVersion` e `reasons`. Uma decisão concluída retorna HTTP 200, inclusive quando o crédito é recusado. A política determina a decisão. O status HTTP informa se foi possível processar o pedido.

| Requisição independente | Resposta com a política padrão |
|---|---|
| [Aprovado](../exemplos/Aprovado.json) | HTTP 200 · `APPROVED` · R$ 900 |
| [Reprovado](../exemplos/Reprovado.json) | HTTP 200 · `REJECTED` · R$ 0 · `SCORE_BAIXO` |
| [Inválido](../exemplos/Invalido.json) | HTTP 400 · `INVALID_FIELDS` em `creditScore` |

## Exemplo reproduzível da política sim-v1

Com score 800, zero atrasos, gastos de R$ 800, 900 e 1.000, a média é R$ 900. A fatura de R$ 1.200 fica abaixo de R$ 1.800. O teto de 80% resulta em R$ 960. Com R$ 900 disponíveis, o menor dos três valores é **R$ 900**.

| Condição de recusa | Hipótese usada na simulação |
|---|---|
| Score abaixo de 600 | Define um piso de risco para o exemplo |
| Dois ou mais atrasos em 12 meses | Sinaliza recorrência recente |
| Fatura ou limite disponível igual a zero | Não há saldo a financiar ou capacidade disponível |
| Soma dos três gastos igual a zero | Falta referência positiva para comparar a fatura |
| Fatura estritamente acima do dobro da média positiva | Sinaliza desvio de consumo. A igualdade é aceita |

Para elegíveis, o teto representa 50% da fatura entre 600 e 749 e 80% a partir de 750, permitindo maior exposição na segunda faixa. RoundingMode.DOWN descarta frações de centavo apenas no cálculo do teto. Para testar gasto atípico, compara-se três vezes a fatura ao dobro da soma, sem arredondar médias. O motor usa o mínimo entre fatura, limite e teto. Resultado zero gera VALOR_INSUFICIENTE. Os parâmetros são hipóteses didáticas sem calibração estatística ou validação bancária.

## Comparação de políticas

Com [Comparar.json](../exemplos/Comparar.json), o mesmo cliente tem score 699, um atraso e fatura de R$ 1.000. A política `sim-v1` aprova R$ 500. A `sim-v2` acrescenta uma regra para um atraso com score inferior a 700 e devolve `ATRASO_COM_SCORE_INFERIOR_A_700`. A configuração seleciona a política na inicialização.

## Relatório complementar em lote

`POST /api/v1/credit-evaluations/batch` exige `credit.batch`. A API valida de 1 a 100 itens antes de avaliar qualquer um deles. Um campo inválido rejeita todo o pedido com HTTP 400. Por exemplo, `customers[1].creditScore` identifica o score do segundo cliente.

O caso de uso aplica a mesma avaliação individual sequencialmente a cada item. Em [Lote.json](../exemplos/Lote.json), CLI-001 recebe R$ 900 e CLI-002 é recusado. O relatório preserva a ordem e soma R$ 900. Ele abrange somente os itens desse pedido. Um relatório histórico de chamadas independentes exigiria persistência.

## Decisões e custos

- **REST síncrono.** O consumidor recebe a decisão na mesma conexão. O prazo da chamada inclui toda dependência futura. Kafka poderia distribuir eventos posteriores. Usá-lo para pedido e resposta exigiria correlação, controle de prazos e entrega da resposta ao consumidor correto.
- **Regras e cálculo.** Cada RegraCredito encapsula uma condição e seu motivo, seguindo a ideia de Specification. Um laço avalia todas as regras para explicar recusas múltiplas. A estratégia CalculadoraTeto é substituível e só é chamada após a aprovação nas regras. Classes separadas facilitam breakpoints e testes isolados ao custo de mais arquivos.
- **Versão selecionada ao iniciar.** PoliticaCreditoV2 copia as regras da v1 e acrescenta a recusa por um atraso e score inferior a 700. Para uma nova versão, criar a composição, adicionar um case em ConfiguracaoPoliticas e testar os limites. Motor e controller permanecem estáveis. Alterar a base também afeta as versões que a reutilizam. Para auditoria histórica, congelar a composição de cada versão.
- **Lote sequencial.** Simplifica a correspondência por posição e o controle de recursos. O custo cresce com clientes × regras. Para históricos maiores, pré-calcular agregados. O customerId opcional acompanha a decisão mesmo após reordenação. Sem ele, vale a ordem original.
- **Sem estado de negócio persistente.** Uma falha exige reenvio. Com a mesma política, os mesmos dados geram a mesma decisão, mas um novo ID. O UUID não garante idempotência.

## Operação atual e evolução proposta

O caso de uso depende da interface `RegistroMetricasAvaliacao`. O adaptador `MetricasCredito` registra o tempo do motor no Micrometer e preserva a decisão se o registro falhar. Duas chamadas individuais geram dois identificadores de correlação. Um lote de dois clientes gera um único identificador de correlação. Nos dois casos há dois identificadores de avaliação e duas medições do motor.

O [teste k6](../desempenho/carga.js) agenda chamadas individuais com chegadas independentes. No [Windows com Docker](../desempenho/v3/windows-docker.txt), a fase nominal completou 10.000 chamadas em 60 segundos, com P99 de 6 ms e máximo de 112 ms. No aquecimento, 30 chamadas excederam um segundo e 25 iterações ficaram sem iniciar. Isso limita a conclusão de desempenho à fase aquecida.

O perfil demo usa chaves RSA temporárias locais. Reiniciar invalida os tokens. O JWT assinado protege a integridade das credenciais. O HTTP local continua sem criptografia. Usar somente dados fictícios. O escopo metrics.read restringe as métricas. Evitar CPF, nome, JWT e identificadores únicos em etiquetas. Consultar o roteiro de operação para alertas e consultas.

### Possível implantação AWS, sem provisionamento neste projeto

```mermaid
flowchart LR
  C[Consumidor] -->|Obtém token| I[Cognito]
  C -->|HTTPS e JWT| L[Application Load Balancer]
  L -->|HTTPS| A[API em zona A]
  L -->|HTTPS| B[API em zona B]
  A -.->|Chaves públicas em cache| I
  B -.->|Chaves públicas em cache| I
  A --> M[Métricas e logs]
  B --> M
```

Distribuir réplicas com a mesma política entre zonas da mesma região. Validar emissor, tipo de token, cliente ou audiência aplicável e escopos. Com o emissor indisponível, tokens válidos podem continuar funcionando enquanto a chave necessária estiver disponível. Falhar de forma segura quando não for possível verificar a assinatura. Proteger tráfego com TLS e dados persistidos com criptografia, acesso mínimo, auditoria e retenção definida.

Usar readiness e entrada gradual de tráfego. Medir P99, violações de 1 s, erros 5xx e saturação antes de dimensionar réplicas. Uma instância pronta pode ainda ter latência elevada nas primeiras chamadas.

Se a simulação evoluir para concessão real, persistir chave de idempotência e hash do pedido com restrição única, versão, decisão e reserva de limite na mesma transação. Proteger o saldo contra concorrência. Em indisponibilidade do banco, suspender a concessão e sinalizar falha temporária. Após timeout de resultado incerto, consultar a chave antes de repetir. Se houver eventos, gravar outbox na transação e deduplicar no consumidor.
