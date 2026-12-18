@echo off
setlocal
cd /d "%~dp0"
if not exist desempenho\carga.js (
  echo Extraia os arquivos na pasta que contem compose.yaml e desempenho.
  exit /b 1
)
docker compose up --build --force-recreate -d credito || exit /b 1
echo Aguardando a API e os novos tokens de demonstracao...
for /L %%i in (1,1,60) do (
  docker compose exec -T credito sh -c "test -s /tmp/rotativo-demo-*/individual.txt" >nul 2>&1 && goto pronto
  timeout /t 1 /nobreak >nul
)
echo Confira docker compose logs credito
exit /b 1
:pronto
echo Executando o k6. A primeira execucao baixa a imagem. Aguarde os dois relatorios.
docker compose exec -T credito sh -c "cat /tmp/rotativo-demo-*/individual.txt" | docker compose -f compose.yaml -f compose.k6.yaml run --rm -T --no-deps k6 > resultado-k6.txt 2>&1
set "codigo=%errorlevel%"
type resultado-k6.txt
echo Codigo de saida do teste %codigo%
exit /b %codigo%
