# Runbook: rodar o backend localmente

Testado em 2026-12-01 (Windows 11, JDK 21, Docker Desktop 29). Comandos em PowerShell, a partir da raiz do repositório.

## 1. Pré-requisitos
- JDK 21 (Temurin). Confira: `java -version`.
- Docker Desktop **aberto e ativo** (`docker info` sem erro).
- Portas livres: 8080 (servidor) e 5432 (Postgres, só em 127.0.0.1).
- Git.

## 2. Clone
```powershell
git clone https://github.com/dantas-cloud-18/malha-viva.git C:\dev\malha-viva
cd C:\dev\malha-viva
git checkout feat/mapa-3d-motion
```

## 3. Arquivo `.env` (nunca commitar; já está no `.gitignore`)
Crie `.env` na raiz com este modelo e preencha os segredos. Cada segredo: 32 bytes aleatórios em base64.
```
DB_PASSWORD=
DB_URL=jdbc:postgresql://127.0.0.1:5432/malhaviva
DB_USER=malhaviva
HOST=0.0.0.0
PORT=8080
MALHAVIVA_JWT_SECRET=
MALHAVIVA_PEPPER=
MALHAVIVA_OTP_KEY=
# Só para teste local. Não usar em produção:
MALHAVIVA_DEV_INTEGRITY=true
MALHAVIVA_DEV_CAPTCHA=true
```
Gerar um segredo:
```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

## 4. Postgres (Docker)
```powershell
docker compose up -d --wait db
```
O compose lê `DB_PASSWORD` do `.env`. A senha só vale na **primeira criação** do volume. Se mudar a senha depois, apague o volume (`docker compose down -v`, apaga os dados) ou rode `ALTER USER` no banco.

## 5. Carregar o `.env` no terminal e subir o servidor
```powershell
Get-Content .env | Where-Object { $_ -match '^\s*[^#\s][^=]*=' } | ForEach-Object {
  $k, $v = $_ -split '=', 2; Set-Item "env:$($k.Trim())" $v.Trim()
}
cd backend
.\gradlew.bat run
```
As migrações Flyway rodam sozinhas. Pronto quando aparecer `Application started`.

## 6. Testar
Endpoint de saúde: **`/v1/health`** (não existe `/health` sem prefixo).
```powershell
Invoke-RestMethod http://127.0.0.1:8080/v1/health     # {"status":"ok"}
```
Testes automatizados (precisam do Docker ativo, usam Testcontainers):
```powershell
cd backend
.\gradlew.bat test
```

## 7. Acessar de um 2º computador na mesma rede
1. No PC servidor, descubra o IP: `ipconfig` (IPv4 do Wi-Fi/Ethernet; em 2026-12-01 era 192.168.0.208).
2. Libere a porta no firewall (PowerShell **como administrador**). Limitado à sub-rede local:
```powershell
New-NetFirewallRule -DisplayName "Malha Viva backend 8080" -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow -RemoteAddress LocalSubnet -Profile Any
```
3. No 2º computador:
```powershell
Invoke-RestMethod http://<IP-DO-SERVIDOR>:8080/v1/health
```
4. Para remover a regra depois:
```powershell
Remove-NetFirewallRule -DisplayName "Malha Viva backend 8080"
```
Se a rede estiver como "Pública", o Windows bloqueia por padrão; a regra acima com `-Profile Any` resolve. Para ficar só no PC, use `HOST=127.0.0.1` no `.env`.

## 8. Parar
`Ctrl+C` no servidor; `docker compose stop db` (mantém os dados).

## 9. Menu Servidor e diagnóstico no app
O app de **release também tem** o menu Servidor, só que oculto (não há botão). Para abrir: **pressione e segure o título** de uma destas telas: "Entrar", "Criar conta" ou, com a sessão aberta, a aba "Conta" (título "Dispositivos").

Ele mostra, de cima para baixo:
- **Versão:** `versionName` e `versionCode` do APK (ex.: `0.1.9 (código 10)`).
- **URL em uso** e **Origem da URL**: `SALVA` (digitada neste menu), `GIST` (descoberta pelo Gist) ou `EMBUTIDA` (a do build).
- **Último /v1/health:** código e horário; o botão "Testar agora" repete o teste direto na URL em uso.
- Campo **Endereço da API** com "Salvar" (https obrigatório no release; http só no debug) e "Restaurar padrão" (apaga a URL salva ou do Gist e volta à embutida).

Atenção: "Salvar" e "Restaurar padrão" mudam o estado do app. Quando o Gist responde, a descoberta pode trocar a URL salva por uma nova e marcar a origem como `GIST`.

## Observações
- O servidor escuta em `0.0.0.0` por padrão (variável `HOST`).
- Containers `oracle-*` (backend, túnel Cloudflare, banco do piloto) podem iniciar sozinhos com o Docker Desktop. Não usam a porta 8080 nem a 5432 do host, então não conflitam. Não os derrube sem combinar.
- `MALHAVIVA_DEV_*` liberam integridade e captcha de mentira: só para teste local.
