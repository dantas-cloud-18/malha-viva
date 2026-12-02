# Teste do servidor local (S-016), 2026-12-01

Responsável: Hefesto. Procedimento: `docs/runbook.md`.

## Resultado
| Item | Resultado |
|---|---|
| JDK 21 (Temurin 21.0.13) | OK |
| Docker Desktop | Estava parado; Dantas abriu manualmente. OK depois disso |
| Portas 8080 e 5432 | Livres |
| Postgres via `docker compose up -d --wait db` (projeto `malha-viva`) | OK, healthy |
| `gradlew.bat test` | BUILD SUCCESSFUL (2 min 7 s) |
| Servidor (`gradlew.bat run`) | Subiu em 3,8 s, 13 migrações Flyway aplicadas (v13) |
| `GET /v1/health` em 127.0.0.1:8080 | 200 `{"status":"ok"}` |
| `GET /v1/health` em 192.168.0.208:8080 (IP da LAN, do próprio PC) | 200 `{"status":"ok"}` |
| Escuta em todas as interfaces | Sim (`::`:8080, java) |
| 2º computador | **PENDENTE**: precisa da regra de firewall (admin) e do teste manual |

## Achados
- [FATO] O endpoint de saúde já existia, mas em `/v1/health`, não `/health`.
- [FATO] A rede do PC está classificada como "Pública" e não há regra de entrada para 8080. Sem a regra do runbook (seção 7), o 2º computador deve falhar.
- [FATO] Containers `oracle-backend-1`, `oracle-tunnel-1` e `oracle-db-1` subiram sozinhos com o Docker Desktop. Não foram tocados.
- [FATO] Mudança de código: `Application.kt` agora lê `HOST` (padrão `0.0.0.0`).
- [PENDENTE] `.env.example`: a permissão da sessão bloqueia ler/escrever `.env*`. O modelo de variáveis está em `docs/runbook.md`, seção 3.
- [PENDENTE] Contagem exata de testes não registrada (leitura de `build/test-results` bloqueada); só o status do Gradle.

## APK 0.1.8 e túnel (teste das 17h, celular do Vinicius, 4G)

### Túnel
- [FATO] `oracle-tunnel-1` é túnel rápido (`tunnel --url http://backend:8080`), sem domínio fixo nem rota configurável. Por isso foi usado `scripts/tunnel.ps1`.
- [FATO] O script sobe o cloudflared (local ou pela imagem Docker `cloudflare/cloudflared:2025.11.1`, apontando para `host.docker.internal:8080`), extrai a URL `*.trycloudflare.com`, valida `GET {url}/v1/health` = 200 e publica `{"baseUrl","updatedAt"}` no Gist público (`GH_TOKEN` só em variável de ambiente). Se o túnel cair ou o health falhar 3 vezes seguidas, reinicia e republica, em loop.
- [FATO] Gist: https://gist.github.com/dantas-cloud-18/b204155adf4433c663783be8396100d0
- [FATO] CONFIG_URL (sempre a versão mais recente): `https://gist.githubusercontent.com/dantas-cloud-18/b204155adf4433c663783be8396100d0/raw/config.json`
- [FATO] Validação: túnel derrubado de propósito às 15:37:24 (local); o script reiniciou, validou o health e atualizou o Gist com a nova URL em cerca de 23 s (de `regard-indexed-showing-employ` para `transcript-nails-shoe-years`). O raw do Gist já devolvia a nova URL.
- [FATO] Bug achado e corrigido na validação: no PowerShell 5.1 o stderr do `docker inspect` encerrava o loop quando o container sumia. As chamadas ao Docker agora passam por `cmd /c`.

### App (descoberta dinâmica)
- `ServerDiscovery` busca o CONFIG_URL (com `?t=` para driblar o cache de ~5 min do raw), valida só https e host `*.trycloudflare.com`, e grava o `baseUrl` no cache do `ApiBaseUrlStore` (SharedPreferences, já existente; não foi adicionado DataStore). Falha do CONFIG_URL mantém o último endereço em cache.
- `DiscoveringTransport` envolve todas as chamadas HTTP: em `IOException` (inclui timeout), 502 ou 530, rebusca o config e repete a chamada **uma vez** com o endereço novo, só se ele for diferente do usado.
- Busca do config ao iniciar o app (antes do `routes.prefetch()`). Cleartext continua bloqueado no release.
- [LIMITAÇÃO] O SSE de trens não dispara a redescoberta sozinho; ele pega o endereço novo na próxima reconexão, depois que qualquer chamada normal redescobrir.
- [LIMITAÇÃO] Repetir um POST após timeout pode duplicar um lote de telemetria se o primeiro chegou ao servidor.
- [RISCO] Quem controlar o Gist (ou o token) redireciona os dados dos usuários; a trava de host `*.trycloudflare.com` reduz, mas não elimina. A URL pública do túnel expõe o servidor local com `MALHAVIVA_DEV_INTEGRITY` e `MALHAVIVA_DEV_CAPTCHA` ligados (ver S-015).

### Build
- `-Pmalhaviva.versionName=0.1.8 -Pmalhaviva.versionCode=9 -Pmalhaviva.pilot=true`, `apiBaseUrl` = URL do túnel da hora do build (padrão antes da primeira descoberta) e `configUrl` = CONFIG_URL. `assembleRelease` passou, com `validateSigningRelease` e `packageRelease` (assinado com a keystore configurada em `~/.gradle/gradle.properties`).
- [DADO AUSENTE] Não consegui comparar o certificado com o do 0.1.7: a leitura de `build/` está bloqueada, e não existe tag nem commit do 0.1.7.
- [FATO] `ESTADO.md` já registra um "APK de campo 0.1.8 (código 8, piloto)" de 2026-11-26. Por isso o `versionCode` foi 9: precisa ser maior que o instalado para instalar por cima.
- Checagens: `ktlintCheck` e `detekt` verdes em todos os módulos. `test` verde, exceto 4 testes de `TrackingTest` em `core:domain` (`sanitizeDropsOffCorridorAndTrimsEnds`, `shortTripSendsNothing`, `lateralLimitFollowsAccuracyWithHardCap`, `sanitizeKeepsPointsNearStationsInsideTheTrim`). [INFERÊNCIA] Falham sem relação com esta mudança: `core:domain` não foi alterado aqui e os testes cobrem o limite lateral/precisão de `ceedb93` (2026-11-26). Não corrigi.

### Correção (S-017.4): o release TEM o menu Servidor
- [FATO] O app de release tem o menu Servidor, oculto: pressionar e segurar o título das telas "Entrar", "Criar conta" ou da aba "Conta" abre o diálogo (`AppRoot.kt`, `AuthForms.kt`, `ServerDialog.kt`). Passo a passo e o que ele mostra: `docs/runbook.md`, seção 9.
- Qualquer frase deste registro ou dos docs de sessão dizendo que o release não tem esse menu está errada e vale esta correção. A partir da 0.1.9 o diálogo também mostra versão, URL em uso, origem (SALVA, GIST ou EMBUTIDA) e o último `/v1/health`.
