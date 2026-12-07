# Sessão Hefesto, 2026-12-01: APK 0.1.8

PAPEL: HEFESTO

## Objetivo da sessão
1. S-016: subir o backend local e deixá-lo acessível a um 2º computador.
2. Gerar o APK 0.1.8 para o teste das 17h (celular do Vinicius, 4G), com descoberta dinâmica do servidor via túnel Cloudflare e Gist.

## Branch e commits
Branch: `feat/mapa-3d-motion` (sem merge na main). Tag: `v0.1.8` no commit `0bec954`, o código que gerou o APK.

| Hash | Mensagem |
|---|---|
| `76d1662` | feat(backend): HOST configuravel (padrao 0.0.0.0) e runbook do servidor local |
| `0bec954` | feat(android): descoberta dinamica do servidor via Gist e scripts/tunnel.ps1 |

## Arquivos alterados (6c1a96d..0bec954)
- `backend/src/main/kotlin/br/malhaviva/Application.kt`: lê `HOST` (padrão `0.0.0.0`).
- `android/app/build.gradle.kts`: `CONFIG_URL` (`-Pmalhaviva.configUrl`, https obrigatório).
- `android/app/src/main/kotlin/br/malhaviva/app/di/AppModule.kt`: `DiscoveringTransport` no transporte; `DiscoveryModule`.
- `android/app/src/main/kotlin/br/malhaviva/app/MalhaVivaApplication.kt`: descoberta ao iniciar, antes do `prefetch`.
- `android/core/data/.../net/ApiBaseUrl.kt`: interface `BaseUrlSource`.
- `android/core/data/.../net/ServerDiscovery.kt` (novo): `ServerDiscovery` e `DiscoveringTransport`.
- `android/core/data/.../net/ServerDiscoveryTest.kt` (novo): 8 testes.
- `scripts/tunnel.ps1` (novo).
- `docs/runbook.md` e `docs/testes/2026-12-01-servidor-local.md` (novos).

## APK
- Versão: `versionName` 0.1.8, `versionCode` 9, release, modo piloto (`-Pmalhaviva.pilot=true`), assinado com a keystore de `~/.gradle/gradle.properties`.
- Parâmetros de build: `apiBaseUrl` = URL do túnel da hora do build (`unwrap-vampire-alexander-elected`, já extinta; é só o padrão antes da 1ª descoberta) e `configUrl` = CONFIG_URL abaixo.
- Artefato: `C:\dev\malha-viva\android\app\build\outputs\apk\release\app-release.apk`. Cópia feita pelo Dantas (fora de `build/`, ignorada pelo git): `C:\dev\malha-viva\malhaviva-0.1.8.apk`, 75.265.704 bytes (71,8 MiB).
- SHA-256 da cópia: `ED7FC8E5D3C792ACC787A47C6C7260396AF6BBC6F48D0964302964AB8B501F73`.
- [DADO AUSENTE] Não comparei a cópia com o original (leitura de `build/` bloqueada) nem o certificado com o do 0.1.7 (não existe tag nem commit do 0.1.7).
- [FATO] `ESTADO.md` já registra "APK de campo 0.1.8 (código 8)" de 2026-11-26; por isso o código é 9.

## Configuração de rede
- Servidor local: `gradlew.bat run` na porta 8080, escutando em `0.0.0.0`; saúde em `/v1/health`.
- Túnel: `scripts/tunnel.ps1 -GistId b204155adf4433c663783be8396100d0` (com `GH_TOKEN` na variável de ambiente). Sobe o cloudflared (imagem Docker `cloudflare/cloudflared:2025.11.1` apontando para `host.docker.internal:8080`, ou cloudflared local se estiver no PATH), extrai a URL `*.trycloudflare.com`, valida `/v1/health` = 200 e publica no Gist. Reinicia e republica se o túnel cair ou o health falhar 3 vezes seguidas.
- Gist (público): https://gist.github.com/dantas-cloud-18/b204155adf4433c663783be8396100d0
- CONFIG_URL: `https://gist.githubusercontent.com/dantas-cloud-18/b204155adf4433c663783be8396100d0/raw/config.json`
- URL do túnel no fim da sessão (18:37Z): `https://transcript-nails-shoe-years.trycloudflare.com` (muda a cada reinício).
- App: busca o CONFIG_URL ao abrir (`?t=` contra o cache do raw), aceita só https e host `*.trycloudflare.com`, guarda em cache; em `IOException`, timeout, 502 ou 530 rebusca e repete a chamada uma vez, se o endereço mudou. Falha do CONFIG_URL mantém o último endereço.
- Plano reserva [PROPOSTA, não implementado]: se o Gist ou o túnel falhar, subir `tunnel.ps1` de novo e, se o app não achar o servidor, gerar novo APK com `-Pmalhaviva.apiBaseUrl` apontando para a URL do momento. O release não tem o menu "Servidor".

## Problemas encontrados e workarounds
- Docker Desktop parado: aberto manualmente pelo Dantas.
- `/health` não existe; o endpoint é `/v1/health` (documentado no runbook).
- `.env.example`: a regra `Read(./.env*)` do `settings.json` bloqueia leitura e escrita; não contornei. O modelo das variáveis está em `docs/runbook.md`, seção 3.
- `build/`: bloqueado pela regra `Read(./**/build/**)`; por isso o Dantas copiou o APK, e não foi possível listar `build/test-results` nem conferir o certificado.
- `oracle-tunnel-1` é túnel rápido, sem domínio fixo: foi descartada a opção de rota fixa.
- Bug do `tunnel.ps1` achado na validação (o loop morria quando o container sumia, por causa do stderr do `docker inspect` no PowerShell 5.1): corrigido com chamadas via `cmd /c`.
- Edição temporária de rede em `android/app/src/debug/res/xml/network_security_config.xml` ficou de uma tentativa interrompida do build debug; revertida com `git checkout`, árvore limpa.
- APK de 71,8 MiB excede o limite de 20 MiB de anexo; entrega manual.
- Validação do reinício do túnel: derrubado às 15:37:24 (local), Gist atualizado em cerca de 23 s com a nova URL.
- `ktlintCheck` e `detekt` verdes. `test`: 4 falhas em `core:domain` `TrackingTest` (`sanitizeDropsOffCorridorAndTrimsEnds`, `shortTripSendsNothing`, `lateralLimitFollowsAccuracyWithHardCap`, `sanitizeKeepsPointsNearStationsInsideTheTrim`). [INFERÊNCIA] Antigas, ligadas ao limite lateral/precisão de `ceedb93`; `core:domain` não foi tocado. Não corrigi nem rodei sem as minhas mudanças.
- Limitações: o SSE de trens só pega a URL nova na reconexão; repetir um POST após timeout pode duplicar um lote de telemetria.

## Pendências abertas
- S-016: servidor no ar e `/v1/health` = 200 em `127.0.0.1` e no IP da LAN, mas **falta** a regra de firewall (admin, comando em `docs/runbook.md`, seção 7) e o teste a partir do 2º computador.
- `.env.example`: não atualizado (regra de permissão); decisão do Dantas.
- Conferir se a chave de assinatura é a mesma do build instalado no celular do Vinicius (senão não instala por cima).
- Corrigir os 4 testes de `core:domain` (fora do escopo de hoje).
- Risco (S-015): o túnel público expõe o servidor local com `MALHAVIVA_DEV_INTEGRITY` e `MALHAVIVA_DEV_CAPTCHA`; o Gist é público.
- O teste só funciona com este PC ligado, o servidor local rodando e o `tunnel.ps1` ativo.

## Handoff para HEIMDALL: teste das 17h
Participante: Vinicius, celular com 4G. Os critérios abaixo são [PROPOSTA] do Hefesto; ajuste conforme o roteiro.

Antes de sair (Luciano):
1. Servidor local rodando, `tunnel.ps1` ativo e `https://gist.githubusercontent.com/.../config.json` com a URL atual.
2. Abrir `{baseUrl do Gist}/v1/health` no navegador de outro aparelho: deve dar 200.

O que testar:
1. Instalar `malhaviva-0.1.8.apk` por cima da versão anterior (sem desinstalar). Em Configurações > Sobre, a versão é 0.1.8.
2. Abrir o app no 4G (Wi-Fi desligado): o mapa deve carregar as estações.
3. Cadastro/login e consentimento de localização.
4. Compartilhar a posição durante o trajeto Realengo ↔ Santa Cruz e conferir no banco que chegam posições (lotes de ~5 s).
5. Troca de URL (Luciano): reiniciar o túnel com o app aberto e conferir que o app volta a funcionar sozinho em poucos minutos, sem reinstalar.
6. Registrar: horário, trecho, quedas de conexão, travamentos/fps, bateria.

Critérios de sucesso:
- Instala por cima, sem desinstalar.
- Primeira chamada no 4G funciona em até 30 s.
- Posições chegam ao banco ao longo do trajeto; lacunas maiores que 60 s são registradas com a causa.
- Após reiniciar o túnel, o app recupera a conexão em até 3 minutos sem ação do usuário.
- Nenhum envio por http (cleartext bloqueado no release).

Falha que invalida o teste: app abre sem alcançar nenhum servidor (checar CONFIG_URL, `tunnel.ps1` e o servidor local), ou a assinatura não permite instalar por cima.

## Intervalo de envio de posição (v0.1.8, commit `0bec954`)
- [FATO] **Envio ao servidor: 5 s.** `LIVE_UPLOAD_INTERVAL_MS = 5_000L` em `android/core/domain/src/main/kotlin/br/malhaviva/core/domain/sampling/SamplingPolicy.kt:12`, usado no laço `delay(SamplingPolicy.LIVE_UPLOAD_INTERVAL_MS)` de `android/feature/tracking/src/main/kotlin/br/malhaviva/feature/tracking/TrackingService.kt:130`. A cada 5 s o app envia o lote acumulado (e tenta de novo um lote pendente de falha anterior).
- [FATO] **Amostragem do GPS (separada do envio)** no mesmo `SamplingPolicy.kt`: 2 s perto de estação ou lento (`NEAR_INTERVAL_MS`, linha 13), 5 s andando (`FAST_INTERVAL_MS`, linha 14), 15 s parado ou bateria baixa (`IDLE_INTERVAL_MS`, linha 15). O intervalo é escolhido por `nextIntervalMs` (linhas 19 a 30).
- [FATO] Esses arquivos não mudaram entre `6c1a96d` e `0bec954`: a sessão de hoje não alterou o intervalo.
- [PENDÊNCIA] `docs/sprint.md` S-005 (atualizar `PARIDADE.md`, 15 s para 5 s) segue PROPOSTO.

## Organização dos registros
- `docs/sessoes/`: o que foi feito em cada sessão (este arquivo): objetivo, commits, arquivos, decisões, problemas, pendências e handoff.
- `docs/testes/`: evidências de teste (resultados, medições, registros de campo), por exemplo `docs/testes/2026-12-01-servidor-local.md`.
- Regra: o relato fica em `sessoes/`; a evidência bruta e os resultados ficam em `testes/`; um aponta para o outro.

## Proibição de squash e rebase (tag `v0.1.8`)
**Não fazer squash, rebase, amend nem force-push na branch `feat/mapa-3d-motion`, nem em qualquer branch que contenha o commit da tag `v0.1.8`.** A tag aponta para `0bec954`, que gerou o APK com o SHA-256 acima. Reescrever o histórico muda o hash, a tag deixa de apontar para o código do APK e o artefato perde a rastreabilidade. Para integrar à main, usar merge normal (merge commit) ou fast-forward, preservando `0bec954`. Correções entram em commits novos; um novo build leva nova tag.
