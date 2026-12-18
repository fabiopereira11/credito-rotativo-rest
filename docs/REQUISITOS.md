# Matriz de atendimento e estratégia de testes

Referência do case de crédito rotativo, páginas 3 a 6. A análise usa o código e os testes de carga da versão 3.0 em Linux e Windows, além das duas rodadas históricas da versão 2.6 no Windows.

| Requisito funcional | Evidência | Avaliação |
|---|---|---|
| 1. Receber perfis | AvaliacaoRequest, Perfil, AvaliacaoLoteRequest e ApiTest | Implementado. CPF fictício com 11 dígitos, sem validação de dígito verificador |
| 2. Aplicar critérios | PoliticaCreditoV1 e MotorTest | Implementado. Vários motivos por decisão |
| 3. Calcular máximo | Motor.avaliar e MotorTest | Implementado com BigDecimal em reais, limitado por fatura, disponível e teto |
| 4. Incluir regras | PoliticaCreditoV2 e PoliticaCreditoV2Test | Implementado. Demonstrar sim-v2 sem modificar o motor |
| 5. Relatório por cliente | AvaliarCredito.avaliarLote e ApiTest | Identificação por customerId quando enviado. Compatibilidade por posição |
| 6. Justificar critérios | [Política e exemplo](ARQUITETURA.md) | Documentado com hipóteses explícitas |

| Requisito de qualidade | Evidência e limite |
|---|---|
| Decisão em até 1 s | Na fase nominal da versão 3.0, máximo de 112 ms no [Windows](../desempenho/v3/windows-docker.txt) e 45 ms no [Linux](../desempenho/v3/nominal.txt). No aquecimento, 30 e 3 chamadas excederam o limite, respectivamente. |
| Precisão e consistência | Testes do motor e checks de decisão e valor sob carga em dois perfis. A adequação estatística da política não foi avaliada |
| Escala | Em 60 s, 10.000 chamadas individuais no Windows e 10.001 no Linux. O [ensaio com 20 mil](../desempenho/windows/README.md) usou a versão 2.6. Lotes, longa duração e múltiplas réplicas não foram medidos. |
| Extensibilidade | Seleção por switch e política versionada. Requer implantação para novas regras |
| Segurança e LGPD | JWT, escopos e minimização. HTTP local sem TLS. Controles produtivos propostos, conformidade não certificada |
| Observabilidade | CorrelacaoHttp, MetricasCredito e [operação](../OPERACAO.md). Alertas e coleta centralizada propostos |
| Resiliência | Simulação sem banco. Recuperação, transações e idempotência para uma concessão futura descritas na arquitetura |

## Verificação antes da entrega

1. Com JDK 21 e Maven, executar `mvn clean verify`. Conferir target/surefire-reports. A execução de referência da 3.0 contém 59 testes distribuídos entre CorrelacaoHttpTest, ResilienciaTest, AvaliarCreditoTest, PerfilTest, MotorTest, PoliticaCreditoV2Test, ApiTest, ErrosApiTest, DocumentacaoTest e SegurancaTest.
2. Executar `docker compose up --build -d` e consultar /actuator/health. Conferir execução a partir de uma cópia limpa.
3. No perfil demo, conferir aprovação, recusa e entrada inválida em chamadas individuais. Comparar as políticas com `exemplos/Comparar.json`. Depois, verificar ordem, valores e contagens de `exemplos/Lote.json`. Conferir também HTTP 401 sem token e HTTP 403 com escopo insuficiente.
4. Reproduzir a carga individual conforme o guia Windows. Preservar os relatórios sem credenciais. Para novas medições, repetir rodadas e registrar CPU e memória disponíveis.
5. Antes de distribuir, conferir se a política padrão é sim-v1, se o README corresponde ao Dockerfile e se não há tokens, chaves privadas ou dados pessoais no pacote.

## Uso de IA no desenvolvimento

O ChatGPT/Codex auxiliou na interpretação do enunciado, discussão de REST e mensageria, elaboração do código Java, regras, testes automatizados, documentação OpenAPI, segurança, observabilidade, configuração Docker e scripts k6. Também apoiou o diagnóstico de erros, a leitura dos resultados e a preparação dos diagramas e desta documentação. O candidato comparou políticas no IntelliJ, depurou validações e correlação, testou os endpoints, ajustou a imagem para Amazon Corretto 21 e executou os ensaios locais de carga. Os dados dos gráficos Windows vieram das capturas dessas execuções.
