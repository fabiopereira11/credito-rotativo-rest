# Operação local e roteiro de demonstração

## Experimento de cinco minutos

1. Inicie a aplicação com o perfil demo. Abra http://127.0.0.1:8080/actuator/health e verifique UP. O endpoint de saúde é público e omite detalhes. Liveness indica se a aplicação está viva e readiness indica se está pronta para receber tráfego. Os caminhos são /actuator/health/liveness e /actuator/health/readiness.
2. Em uma instância nova, autorize o Swagger com `completo.txt`. Envie [Aprovado](exemplos/Aprovado.json) e [Reprovado](exemplos/Reprovado.json) em duas chamadas a `POST /api/v1/credit-evaluations`. Confira HTTP 200 em ambas. Procure cada `X-Correlation-Id` nos logs e confira a operação `individual`.
3. Envie [Invalido](exemplos/Invalido.json). O score 1001 gera HTTP 400 com `errorId` e não aciona o motor.
4. Consulte `GET /actuator/metrics/credito.avaliacoes`. Sem token, espere 401. Com `completo.txt`, espere 403. Com `metricas.txt`, espere 200 e COUNT igual a 2. Os filtros `?tag=resultado:APPROVED` e `?tag=resultado:REJECTED` devem retornar 1 cada.
5. No Swagger, envie [Lote](exemplos/Lote.json) a `POST /api/v1/credit-evaluations/batch` com `completo.txt`. Confira duas decisões e R$ 900 aprovados. O COUNT de avaliações passa de 2 para 4. Com o token de métricas, consulte `/actuator/metrics/http.server.requests?tag=uri:/api/v1/credit-evaluations/batch` e confira uma única chamada ao lote.

## Interpretação

Actuator fornece os endpoints. Micrometer registra as medições. O Timer credito.avaliacoes mede apenas o motor por cliente e gera contagem, tempo total e máximo. As etiquetas são resultado e politica. O tempo HTTP inclui também etapas web. O k6 mede a experiência do cliente local. Um cronômetro do motor sozinho não demonstra o requisito de um segundo. O contador reinicia com a JVM. Use janelas de tempo e agregue réplicas com um coletor externo. Não há servidor Prometheus nem Grafana neste pacote.

Consultas sugeridas para Prometheus após configurar coleta autenticada em rede privada com TLS e credencial de monitoramento renovável

```promql
sum(rate(credito_avaliacoes_seconds_count[5m]))
100 * sum(rate(credito_avaliacoes_seconds_count{resultado="APPROVED"}[5m])) / sum(rate(credito_avaliacoes_seconds_count[5m]))
```

A taxa de aprovação só tem significado quando há decisões. Monitorar separadamente recusas, 400, 401, 403 e 5xx. Alertas propostos incluem qualquer violação de 1 s, falta de instâncias prontas e 5xx acima de 1% por 5 minutos com volume suficiente. Validar os limites com o negócio. Não registrar corpo, CPF, token ou nome. Controlar acesso e retenção dos logs. A correlação atual é local, sem rastreamento distribuído.

## Docker Compose

Execute na raiz do projeto com Docker Desktop ou Docker Engine e Compose v2. O Dockerfile compila o projeto, executa os testes e copia o JAR para a segunda etapa. Após editar Java, repita o comando com --build.

```sh
docker compose up -d --build
docker compose logs credito
```

A porta é publicada apenas em 127.0.0.1. Para trocar a porta externa defina PORTA antes de iniciar. Localize a pasta /tmp/rotativo-demo-... nos logs e substitua PASTA abaixo pelo caminho completo. Copie os arquivos para uma pasta privada fora do repositório.

```sh
docker compose cp credito:PASTA/individual.txt ../individual.txt
docker compose cp credito:PASTA/completo.txt ../completo.txt
docker compose cp credito:PASTA/metricas.txt ../metricas.txt
docker compose down
```

Execute down somente ao finalizar os testes. Apague os arquivos temporários depois. O perfil demo não deve ser publicado.
