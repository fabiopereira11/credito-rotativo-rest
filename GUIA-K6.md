# Teste local de crédito rotativo 3.0

Extraia os arquivos ao lado de compose.yaml. Feche a API do IntelliJ se estiver utilizando a porta 8080. Com Docker Desktop ativo, abra o PowerShell nessa pasta e execute ` .\testar-k6.cmd `.

O script reconstrói a imagem quando necessário e recria o serviço credito para gerar novos tokens demo e zerar as métricas em memória. Reautorize o Swagger depois. O JWT individual passa pela entrada padrão para o contêiner temporário. O k6 compartilha a rede do serviço credito e acessa a API por loopback. A medição inclui HTTP e autenticação local, sem TLS ou balanceador externo.

O arquivo resultado-k6.txt é substituído a cada execução. Guarde uma cópia com outro nome para comparar rodadas. Se houver erro, consulte também docker compose logs --tail 30 credito. O primeiro download do k6 requer internet.

## Leitura

O aquecimento de 30 s a 50 chamadas/s precede o teste de 60 s a 10.000 chamadas/min. Os limites são avaliados na etapa principal. Use o segundo relatório para a avaliação. A carga é aberta, com chegadas agendadas independentemente da velocidade de resposta. Cada chamada avalia um cliente. Os exemplos alternam aprovação de 900 e recusa com valor zero. O lote fica fora deste teste.

- Confira http_reqs e a duração para verificar o volume efetivo.
- dropped_iterations indica iterações agendadas que o gerador deixou de iniciar. Investigue recursos e usuários virtuais disponíveis.
- checks exige 100% de acertos de HTTP 200, decisão e valor. http_req_failed deve ser zero.
- tempo_total mede do início da chamada até o retorno ao script. p(95) e p(99) resumem a distribuição. Confira também max e acima_de_1s. Uma resposta acima de 1.000 ms reprova o critério.
- Registre CPU, memória alocada ao Docker, versão da JVM e data. Repita três vezes e apresente todas as rodadas. Testes locais curtos não demonstram disponibilidade contínua.
