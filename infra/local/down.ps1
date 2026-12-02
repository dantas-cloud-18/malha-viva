# Para a pilha local (S-025) SEM apagar dados (o volume do banco continua). Para apagar tudo, rode a mao:
#   docker compose -f docker-compose.yml --env-file .runtime\stack.env down -v     (destrutivo: apaga o banco)
$ErrorActionPreference = 'Continue'
$compose = Join-Path $PSScriptRoot 'docker-compose.yml'
$envFile = Join-Path $PSScriptRoot '.runtime\stack.env'
docker compose -f $compose --env-file $envFile down
