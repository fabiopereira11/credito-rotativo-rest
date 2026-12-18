# Crédito rotativo em cartão de crédito

API REST em Java 21 e Spring Boot que simula a concessão de crédito rotativo com dados fictícios. A resposta informa o valor aprovado em reais, a versão da política e todos os motivos de recusa. Uma requisição pode avaliar um cliente ou um lote de até 100.

[Arquitetura e decisões](docs/ARQUITETURA.md) · [Requisitos e testes](docs/REQUISITOS.md) · [Apresentação em PDF](docs/apresentacao/Credito-Rotativo.pdf)

## Primeira avaliação com Docker

Use Docker Desktop com contêineres Linux ou Docker Engine com Compose v2. A primeira execução requer internet. O Docker compila o código com Maven, executa os testes e copia o JAR para uma imagem Amazon Corretto 21. Você pode executar a demonstração sem instalar Java ou Maven na máquina.

### 1. Inicie a API

Na pasta que contém [compose.yaml](compose.yaml), execute o comando abaixo.

```sh
docker compose up --build -d
```

Aguarde o [endpoint de saúde](http://127.0.0.1:8080/actuator/health) retornar `"status": "UP"`. Se a API demorar a responder, consulte `docker compose logs credito`.

Se a porta 8080 estiver ocupada, defina `$env:PORTA=8081` no PowerShell ou `export PORTA=8081` no Linux ou macOS antes de executar o comando. Nesse caso, substitua 8080 por 8081 nos endereços locais.

### 2. Obtenha um token para avaliações individuais e em lote

**Windows com PowerShell** — copie o JWT para a área de transferência.

```powershell
docker compose exec -T credito sh -c 'cat /tmp/rotativo-demo-*/completo.txt' | Set-Clipboard
```

**Linux ou macOS** — copie a saída do comando.

```sh
docker compose exec -T credito sh -c 'cat /tmp/rotativo-demo-*/completo.txt'
```

### 3. Avalie um cliente por requisição

1. Abra o [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html). Em **Authorize**, cole apenas o JWT. O Swagger acrescenta o prefixo `Bearer`.
2. Selecione `POST /api/v1/credit-evaluations`, clique em **Try it out**, cole [Aprovado.json](exemplos/Aprovado.json) e clique em **Execute**.
3. Confira HTTP 200, `status` igual a `APPROVED`, `approvedAmount` de R$ 900 e a lista `reasons` vazia.
4. Na mesma operação, faça uma segunda chamada com [Reprovado.json](exemplos/Reprovado.json). A API retorna HTTP 200, `REJECTED`, valor zero e o motivo `SCORE_BAIXO`. Cada chamada gera um novo `evaluationId`.

**Por que R$ 900?** Com score 800, o teto é 80% da fatura de R$ 1.200, ou R$ 960. O limite disponível é R$ 900. O motor escolhe o menor valor entre fatura, teto e limite.

Os tokens de demonstração valem 30 minutos. Para gerar novos tokens, execute `docker compose restart credito`, aguarde a inicialização e repita a autorização. Cada reinício invalida os tokens anteriores. Para encerrar a demonstração, execute `docker compose down`.

## Como a política decide

A política padrão `sim-v1` exige score de pelo menos 600, no máximo um atraso nos últimos 12 meses, fatura e limite positivos e soma positiva dos gastos dos três meses anteriores. A fatura pode chegar ao dobro da média mensal desse histórico.

O [motor](src/main/java/credito/dominio/Motor.java) percorre todas as [regras](src/main/java/credito/dominio/regras) e reúne os motivos de recusa. Para quem atende aos critérios, o teto é 50% da fatura com score de 600 a 749 e 80% a partir de 750. O cálculo usa `BigDecimal` e arredonda o teto para baixo em centavos. Se o valor final for zero, o motor recusa a solicitação.

### Exemplos individuais

Envie um dos arquivos abaixo a `POST /api/v1/credit-evaluations` com o mesmo token. Também é possível importar a [coleção do Postman](exemplos/Credito.postman_collection.json), definir a variável local `token` e consultar o [contrato OpenAPI](http://127.0.0.1:8080/v3/api-docs).

| Exemplo | Resultado esperado |
|---|---|
| [Aprovado](exemplos/Aprovado.json) | HTTP 200 · `APPROVED` · R$ 900 |
| [Reprovado](exemplos/Reprovado.json) | HTTP 200 · `REJECTED` · `SCORE_BAIXO` |
| [Inválido](exemplos/Invalido.json) | HTTP 400 · `INVALID_FIELDS` no campo `creditScore` |
| [Comparar políticas](exemplos/Comparar.json) | Score 699 e um atraso. A `sim-v1` aprova R$ 500. A `sim-v2` recusa porque exige score mínimo de 700 quando há um atraso. |

Uma recusa de crédito é uma decisão válida e retorna HTTP 200. Dados inválidos retornam HTTP 400. No lote, um item inválido impede a avaliação de todo o conjunto. A resposta identifica o campo, por exemplo `customers[1].creditScore`.

## Relatório de um lote

Para avaliar de 1 a 100 clientes juntos, envie [Lote.json](exemplos/Lote.json) a `POST /api/v1/credit-evaluations/batch` com o token `completo.txt`. O relatório reúne apenas os clientes enviados nesse lote. As chamadas individuais anteriores não entram na soma.

O resultado esperado é **HTTP 200**. Em `evaluations`, o cliente `CLI-001` recebe R$ 900 e o cliente `CLI-002` recebe `REJECTED` com o motivo `SCORE_BAIXO`. Confira o resumo em `summary`.

```json
{
  "totalCustomers": 2,
  "approved": 1,
  "rejected": 1,
  "totalApprovedAmount": 900
}
```

## Execução local e comparação de políticas

Com JDK 21 e Maven 3.9, execute na raiz do projeto, com a porta 8080 livre.

```sh
mvn clean verify
java -jar target/rotativo-3.0.jar --spring.profiles.active=demo
```

No IntelliJ, abra o [pom.xml](pom.xml) como projeto Maven e execute `credito.Aplicacao` com o perfil `demo`. Em ambos os casos, procure “Tokens demo” no console e abra `completo.txt` na pasta indicada.

Para comparar as políticas, encerre a primeira instância, execute o comando a seguir e use o novo token para reenviar [Comparar.json](exemplos/Comparar.json).

```sh
java -jar target/rotativo-3.0.jar --spring.profiles.active=demo --credito.politica=sim-v2
```

## Segurança e observabilidade

| Token de demonstração | Permissões |
|---|---|
| `individual.txt` | Avaliação individual |
| `completo.txt` | Avaliação individual e lote |
| `metricas.txt` | Métricas do Actuator e Prometheus |

Sem token válido, os endpoints protegidos retornam HTTP 401. Com token válido e permissão insuficiente, retornam HTTP 403. Mantenha os tokens fora do repositório.

Use o cabeçalho `X-Correlation-Id` para localizar a requisição nos logs. No exemplo do lote, `http.server.requests` contabiliza uma chamada HTTP e `credito.avaliacoes` registra duas decisões. O [roteiro de operação](OPERACAO.md) mostra como consultar essas métricas.

## Testes e desempenho da versão 3.0

Os 59 testes automatizados passaram. Na versão 3.0, o k6 1.0.0 alternou os exemplos de aprovação e recusa no endpoint individual com JWT. O [script de carga](desempenho/carga.js) agenda requisições independentes, uma por cliente, e permite chamadas simultâneas. Cada linha resume o tempo total medido pelo cliente. A primeira execução usou o JAR no Linux e a segunda usou Docker no Windows.

| Ambiente e fase | Chamadas | Média | P95 | P99 | Máximo | Acima de 1 s | Iterações descartadas |
|---|---:|---:|---:|---:|---:|---:|---:|
| [Windows, aquecimento de 30 s](desempenho/v3/windows-docker.txt) | 1.475 | 40,63 ms | 21 ms | 1,28 s | 1,6 s | 30 | 25 |
| [Windows, carga nominal de 60 s](desempenho/v3/windows-docker.txt) | 10.000 | 2,62 ms | 4 ms | 6 ms | 112 ms | 0 | 0 |
| [Linux, aquecimento de 30 s](desempenho/v3/aquecimento.txt) | 1.487 | 22,5 ms | 13 ms | 775,26 ms | 1,05 s | 3 | 13 |
| [Linux, carga nominal de 60 s](desempenho/v3/nominal.txt) | 10.001 | 2,18 ms | 5 ms | 10 ms | 45 ms | 0 | 0 |

Nas duas execuções, todas as requisições realizadas passaram nas verificações de status HTTP, decisão e valor. Após o aquecimento, a API atingiu a meta de 10 mil avaliações por minuto e respondeu em até um segundo. Durante a partida houve respostas acima do limite e iterações que o k6 não conseguiu iniciar. O ensaio não mede a disponibilidade contínua nem o desempenho em lote.

Para reproduzir no Windows, execute `.\testar-k6.cmd` no PowerShell com o Docker ativo. O script recria o serviço, invalida os tokens anteriores e grava `resultado-k6.txt`. Consulte o [guia do k6](GUIA-K6.md) para interpretar os dois relatórios.

## Limites e evolução

Esta simulação não movimenta dinheiro nem mantém saldos persistentes. O perfil `demo` gera chaves temporárias por instância. Uma implantação real exigiria um emissor de identidade confiável, validação da política de crédito, auditoria durável e testes de desempenho durante a entrada de novas instâncias.

## Documentação complementar

- [Arquitetura, decisões e alternativas](docs/ARQUITETURA.md) e [diagrama da solução](docs/fluxo.png)
- [Requisitos, estratégia de testes e uso de IA](docs/REQUISITOS.md)
- [Apresentação em PowerPoint](docs/apresentacao/Credito-Rotativo.pptx), [PDF](docs/apresentacao/Credito-Rotativo.pdf)

ChatGPT e Codex me apoiaram na discussão de arquitetura, na implementação de segurança e algumas regras do motor, revisão e testes e na documentação.
