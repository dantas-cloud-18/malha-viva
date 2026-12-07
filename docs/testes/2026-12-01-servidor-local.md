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
---

# Teste de campo 0.1.8 (HEIMDALL), 2026-12-01

Papel: HEIMDALL (testa; não implementa, não corrige, não gera APK). Base: tag `v0.1.8` = `0bec954` (branch `feat/mapa-3d-motion`; HEAD atual `fb939c1` só tem docs). Horários em BRT (UTC−3); logs do cloudflared e do Gist estão em UTC.

## Critérios (coordenação)
| # | Critério | Regra |
|---|---|---|
| C1 | Reconexão | T1 − T0 ≤ 3 min (T0 = reinício do túnel; T1 = primeiro envio aceito depois) |
| C2 | Health | `GET /v1/health` = 200 durante toda a janela |
| C3 | Lacunas | registrar TODOS os intervalos entre envios; limiar provisório = 2 × 5 s = **10 s** (envio da v0.1.8 = 5 s, `SamplingPolicy.kt:12`); causa provável por lacuna: túnel, 4G, segundo plano, GPS ou backend |

Abortar se: hash divergir; health falhar > 10 min; túnel não voltar em 10 min após o reinício; alguém precisar mexer em `oracle-backend` ou `oracle-db`.

## Pré-checagem (feita às 16:08 BRT, pelo PC)
| Item | Resultado | Evidência |
|---|---|---|
| 1. Hash/tamanho do `malhaviva-0.1.8.apk` | **PASSOU** | 75.265.704 bytes; SHA-256 `ED7FC8E5D3C792ACC787A47C6C7260396AF6BBC6F48D0964302964AB8B501F73` (idêntico ao do handoff) |
| Tag `v0.1.8` | PASSOU | resolve para `0bec954` |
| 2. Túnel ativo | PASSOU | container `mv-tunnel` Up; `tunnel.ps1` rodando (PID 10492); servidor local `gradlew run` ativo |
| 2. URL no Gist | PASSOU | `baseUrl` = `https://transcript-nails-shoe-years.trycloudflare.com`, `updatedAt` 18:37:43Z; coincide com a URL do log do `mv-tunnel` (18:37:35Z) |
| 3. Health local `127.0.0.1:8080/v1/health` | PASSOU | 200 `{"status":"ok"}` |
| 3. Health pela URL do túnel | PASSOU (parcial) | 200, mas **deste PC, não de 4G**. A exigência "de 4G" segue **PENDENTE** (precisa do celular, Wi-Fi desligado) |
| 4. Celular do Vinicius | **PENDENTE** | só o Vinicius/Dantas conferem (localização "sempre", bateria sem otimização, horário automático) |
| Banco (baseline) | OK | `malha-viva-db-1` (healthy): `telemetry_points` com 0 linhas antes do teste |

## Anomalias e riscos da pré-checagem
1. **[ATENÇÃO] Qual túnel reiniciar.** A autorização é "reiniciar o `oracle-tunnel` uma vez". Mas o túnel que o app usa é o `mv-tunnel` (criado por `scripts/tunnel.ps1`, URL publicada no Gist). `oracle-tunnel-1` é outro túnel rápido (para `oracle-backend-1`), com URL própria que **não** vai ao Gist. Reiniciar o `oracle-tunnel` não exercita a reconexão do app e não valida C1. A reinicialização que importa é a do `mv-tunnel` (ou matar o cloudflared dentro dele, como o Hefesto fez às 15:37). **Aguardando confirmação do Luciano/Dantas** de qual contêiner reiniciar; nada foi reiniciado.
2. **[FATO] Queda curta do túnel antes do teste.** `mv-tunnel` 18:48:13Z (15:48 BRT): `timeout: no recent network activity` (QUIC), reconectou em 1 s com a mesma URL. Mostra que microquedas acontecem sem trocar a URL; lacunas de poucos segundos podem ter essa causa.
3. **[RISCO] 4 testes falhando em `core:domain` `TrackingTest`** (handoff do Hefesto) cobrem `sanitize`/`shortTripSendsNothing`/limite lateral. Podem alterar quais pontos o app envia (corte de pontas e de pontos fora do corredor). Se faltar dado no início/fim do trajeto, essa é uma causa possível (categoria "app/amostragem"), além das cinco listadas.
4. **[RISCO] Assinatura.** Não se sabe se a chave do APK é a mesma do instalado no celular (handoff, pendência). Se "instalar por cima" falhar, o teste é invalidado (regra do Hefesto), sem desinstalar sem aprovação (desinstalar apaga o login/dados).
5. **[RISCO] S-015.** O túnel público expõe o servidor local com `MALHAVIVA_DEV_INTEGRITY` e `MALHAVIVA_DEV_CAPTCHA` ligados; o Gist é público. Aceito para o teste; registrar para a ATENA.
6. **[DADO AUSENTE]** Registro de acesso do backend local: o `gradlew run` roda numa janela/processo cujo stdout não encontrei arquivado. Para o "log do backend da janela" preciso que alguém salve o console do `gradlew run` (ou eu redirecionar a saída; não reinicio o servidor sem aval). Substituto disponível: `telemetry_points.received_at` no banco.
7. **[NOTA]** A amostragem do GPS vai a 15 s quando parado (`IDLE_INTERVAL_MS`); pontos podem ficar a >10 s com o celular parado sem ser falha. Classificar cada lacuna cruzando com `motion_state`.

## Roteiro de execução (quem faz o quê)
| Passo | Quem | Registrar |
|---|---|---|
| Instalar por cima a cópia com o hash acima (conferir o hash no celular, se possível, ou transferir direto do PC) | Dantas/Vinicius | print de Configurações > Sobre = 0.1.8 |
| Wi-Fi desligado; abrir `…/v1/health` no navegador do celular | Vinicius | print + hora (item 3 da pré-checagem) |
| Abrir o app; mapa carrega estações; login/consentimento | Vinicius | hora da 1ª chamada (meta ≤ 30 s) |
| Iniciar o compartilhamento e andar Realengo ↔ Santa Cruz | Vinicius | hora/estação nos pontos-chave (saída, cada parada, chegada) |
| Reinício do túnel (uma vez, em trecho estável) | Luciano/Dantas, após resposta ao item 1 | **T0** com segundos |
| Heimdall coleta pelo PC | Heimdall | **T1** = primeiro `received_at` > T0 + health a cada 10 s durante a janela |

## Coleta (consultas prontas, somente leitura)
Intervalos entre envios (chegada no servidor) e entre amostras (GPS), por viagem:
```sql
-- envios: intervalo entre lotes recebidos
select anon_epoch_id, received_at,
       received_at - lag(received_at) over (partition by anon_epoch_id order by received_at) as dt_recebimento
from (select distinct anon_epoch_id, received_at from telemetry_points) t order by 1,2;
-- amostras: intervalo entre pontos de GPS
select anon_epoch_id, seq, recorded_at, motion_state,
       recorded_at - lag(recorded_at) over (partition by anon_epoch_id order by seq) as dt_gps
from telemetry_points order by 1,2;
```
Executar com `docker exec malha-viva-db-1 psql -U malhaviva -d malhaviva` (somente `malha-viva-db-1`; `oracle-db` proibido).

## Resultado por critério
| Critério | Resultado | Evidência |
|---|---|---|
| Hash do APK | PASSOU | tabela da pré-checagem |
| C1 Reconexão (T1 − T0 ≤ 3 min) | **NÃO AVALIÁVEL** (teste abortado 17:03 BRT) | sem T0 (túnel não reiniciado) nem T1 (0 envios) |
| C2 Health 200 na janela | **PASSOU só na visão do PC**; 4G: 1 ponto (16:29) | `evidencias-2026-12-01/health-monitor-pc.csv`: 292/294 = 200, 2 falhas em 16:17 (pré-teste) |
| C3 Lacunas (limiar 10 s) | **NÃO AVALIÁVEL** | `telemetry_points` = 0 |
| Pré-condição "envios em até 60 s" | **FALHOU** | 0 pontos 19 min após 16:44 |
| Handoff Hefesto: instala por cima; 1ª chamada ≤ 30 s; sem http | **NÃO VERIFICADO** | sem prints; "declarado" pelo Vinicius |

**TESTE ABORTADO** por decisão do Luciano (17:03 BRT). Relatório para o Hugin: `docs/testes/2026-12-01-relatorio-hugin-teste-abortado.md`.

## CORREÇÃO do registro (Heimdall, 17:55 BRT; base: parecer do Hugin, `2026-12-01-parecer-hugin-teste-abortado.md`)
**As conclusões acima sobre "0 pontos" e "app não alcança o servidor" estavam erradas e ficam substituídas por esta seção.** O registro anterior fica preservado como histórico, mas não vale.
- [COMPROVADO, reproduzido por P3] A métrica era inválida: o backend do `0bec954` não grava `telemetry_points` (0 linhas e `telemetry_nonces` = 0 é o esperado). O que o servidor persiste são `train_events`, `consents`, `devices`, `refresh_tokens`. Eu só consultei `telemetry_points` e `access_logs`: falha de método minha (não li o código nem `train_events`).
- [COMPROVADO] O celular **chegou** ao servidor local: 24 `train_events` de 16:52:32 a 17:21:01 (sentido Santa Cruz → Central: Tancredo Neves 16:52, Paciência 16:55, Inhoaíba 17:01, Benjamim do Monte 17:04, Campo Grande 17:06, Santíssimo 17:12, Senador Camará 17:14–17:17, Bangu 17:17–17:21); consentimento de localização 16:47:53 (não revogado); 1 dispositivo (`asus ASUS_A001D`, criado 15:51:36, último uso 17:15:14); 9 `refresh_tokens` encadeados (15:51:36 … 16:57:20, 16:57:29, 16:57:56 … 17:15:14). Detalhe em `evidencias-2026-12-01/p3-consultas-malha-viva-db.txt` (consulta às 17:54 BRT).
- [COMPROVADO] O "login refeito" das ~16:59 foram restaurações de sessão por refresh (16:57:20/29/56), que não geram `access_logs`. O `signup`/`login` das 15:51 foram do celular (dispositivo criado nessa hora), não de validação do Hefesto; o IP igual ao do PC indica a mesma Wi-Fi (inferido).
- [CORRIJO] "contas = 2" do arquivo `banco-final-leitura.txt` era contagem de linhas de `access_logs`, não de contas (`accounts` = 1).
- Hipóteses H2a, H6, H2b, H3, H5, H7, H4: descartadas pelo Hugin; severidade P1 → P2 recomendada (decisão do Luciano).
- Sem novos eventos desde 17:21:01 (consulta de 17:54): compatível com o envio parado, **não confirmado** (aguarda P4/Vinicius).
- **Resultado dos critérios** (substitui a tabela): C1 reconexão **NÃO EXECUTADO** (túnel não reiniciado; sem T0/T1); C2 health **200 no PC (292/294)**; 4G só 1 ponto; C3 lacunas **NÃO AVALIÁVEL por `telemetry_points`**; trajeto parcial **válido** (Tancredo Neves → Bangu, K = 0 nos `train_events`, `consensus_devices` = 0 em todos), a confirmar com P1/P2.
- **Reteste (decisão do Luciano, via ATENA, 17:52):** sim, trecho completo Santa Cruz → Central, K ≥ 1; métricas `train_events`, `consents`, `refresh_tokens` (e `telemetry_points` só se passar a existir); depois de S-017, S-019, S-020 e do domínio `api.malhaviva.com.br` (estimativa: após 10/12); plano reserva: build dev com URL fixa do túnel, entrada manual só no flavor dev.
- **Respostas (repassadas por Dantas, 17:58 BRT):** **P1: sim** (aparelho ASUS_A001D e conta das 15:51 são do Vinicius). **P2:** embarcou em Santa Cruz e **compartilhou depois das 17:03** (confirma o abortado só no relatório; os eventos vão até 17:21:01). Hora de embarque e hora em que parou: **não informadas**. **Severidade P2 aceita** (rebaixamento P1 → P2 do Hugin).
- **Fechamento (Dantas, 18:00 BRT):** **P4: o Vinicius encerrou o compartilhamento** (consistente com o último evento às 17:21:01). **Embarque confirmado** como a linha do tempo inferida (compartilhamento ligado ~16:44–16:47, primeiro evento 16:52:32; hora exata não informada). **Desembarque às 17:21.**
- **Linha do tempo final (BRT):** 15:51 cadastro/login (Wi-Fi) → 16:44 início informado → 16:47:53 consentimento → 16:52:32 primeiro `train_event` (Tancredo Neves) → 16:57 restaurações de sessão → 17:03 aborto (falso negativo) → 17:21:01 último evento (Bangu) → 17:21 desembarque/encerramento. Cobertura válida: Tancredo Neves → Bangu, K = 0 (1 aparelho), parcial.
- **Estado do registro: FECHADO para o MUNIN.** Nenhum pendente de pessoas. Reteste: ver item acima.

## Lacunas (preencher após o teste)
| # | Início (BRT) | Fim | Duração | Trecho/estação | Causa provável | Evidência |
|---|---|---|---|---|---|---|

## Decisões do Luciano (16:11 BRT)
1. Reiniciar o `mv-tunnel` **uma vez** durante o teste. Autorização do `oracle-tunnel` **revogada**: `oracle-backend`, `oracle-tunnel` e `oracle-db` intocáveis.
2. Salvar o console do `gradlew run` como evidência (copiar o histórico ao final).
3. Falha de assinatura na instalação por cima: desinstalar e reinstalar a mesma cópia (hash conferido) **somente** se o Vinicius tiver as credenciais de login; senão, ABORTAR.
4. Health em 4G e conferência do celular: Dantas/Vinicius, até 16h40.

### Console do servidor (decisão 2)
- [FATO] O servidor local (`gradlew.bat run`, PID 8076, iniciado 15:11:35) grava o console em `%TEMP%\mv-server.log` (3.759 bytes, última escrita 15:11:44, só startup e migrações). Requisições, inclusive os health checks de hoje, **não geram linha**: o log não registra acessos. Será copiado ao final como evidência de que o processo não reiniciou/errou, mas **não serve para medir envios**.
- [DECISÃO PARA A EVIDÊNCIA] Registro de envios = `telemetry_points.received_at` no banco `malha-viva-db-1` (consultas acima), mais o log de health abaixo.
- Monitor de health (somente leitura, desta máquina) iniciado às ~16:20 BRT: a cada 10 s grava UTC, health local, health pela URL do Gist, latência e `baseUrl`/`updatedAt` do Gist. Arquivo bruto copiado ao final para `docs/testes/evidencias-2026-12-01/`. Limite: mede o caminho PC → internet → túnel, não o 4G do celular.

### Decisões do Luciano (16:15 BRT)
1. **T0** = timestamp do restart lido por Heimdall em `docker logs -t mv-tunnel` (somente leitura). O horário avisado por Luciano/Dantas é só conferência.
2. **Evidência do backend** = `telemetry_points.received_at`.

### Limitação registrada: sem log de requisições
- [LIMITAÇÃO] O backend não registra requisições. Uma lacuna nos dados do banco **não distingue** "o app não enviou" de "o app enviou e o servidor/túnel rejeitou ou perdeu". A causa de cada lacuna é, portanto, **inferência** (cruzando health, log do túnel, `motion_state` e relato do Vinicius), nunca fato.
- Item para sprint futura (HEFESTO): log de acesso/rejeição de `POST` de telemetria no backend. Nada alterado antes do teste.

### Limiar de lacunas confirmado (16:26 BRT)
- Intervalo de envio 5 s; **lacuna = intervalo > 10 s**. Classes: **leve** 10–30 s (registrar); **relevante** > 30 s (correlacionar com tela apagada, túnel ou área sem sinal). Critério de reconexão inalterado: T1 − T0 ≤ 3 min.
- [FATO] `telemetry_points` tem timestamp do dispositivo (`recorded_at`) além de `received_at`. **Lacunas medidas por `recorded_at`** (consulta "amostras" acima, por `anon_epoch_id`/`seq`); `received_at` só confirma que o dado chegou e quando (um lote de 5 s traz vários pontos, então `received_at` sozinho não mede lacuna do GPS).
- [NOTA] `recorded_at` mede a cadência do GPS (2/5/15 s conforme `motion_state`), não o envio. Com o celular parado, 15 s é esperado e vai ser sinalizado como "provável parado", não como falha. Pontos descartados pelo `sanitize` do app (corte de pontas/corredor) também aparecem como lacuna; a causa continua inferência (limitação de log acima).

### Regra de lacuna ajustada (16:29 BRT)
1. Intervalo (por `recorded_at`) **≤ 20 s** com velocidade ≈ 0, **ou** deslocamento < 30 m entre os pontos vizinhos = **"parado"**, não conta como lacuna.
2. **> 20 s** (ou ≤ 20 s em movimento) segue as faixas: 10–30 s = leve (registrar); > 30 s = relevante (correlacionar).
3. Descarte pelo `sanitize` do app: **limitação registrada**; vai para a sprint futura (HEFESTO) junto com o log de requisições.

### Mudança de protocolo (16:45 BRT, Luciano/Dantas)
- O teste começou **sem prints**. Versão instalada, permissões do celular e URL descoberta: **"declaradas, sem print"** (não verificadas por Heimdall).
- **T0 = hora informada pelo Vinicius.** (Substitui a decisão das 16:15 de ler T0 em `docker logs -t mv-tunnel`; Heimdall lerá o log do container só como conferência cruzada, e registrará ambos.)
- Pré-condição trocada por: **envios aparecendo no "log do backend" em até 60 s.** Como o backend não registra requisições, a medição será por `telemetry_points.received_at`.
- [FATO] Às 16:45:23 BRT o banco tinha **0 linhas** em `telemetry_points` (nenhum envio recebido até então); o backend usa `malha-viva-db-1` (`127.0.0.1:5432`; `oracle-db` não publica porta no host). Início do compartilhamento pelo Vinicius: **hora não informada**. Pré-condição dos 60 s: **não avaliável / não atendida até este momento**.
- [FATO] Queda do túnel pré-teste, `mv-tunnel` 16:17:34–16:17:51 BRT (19:17:34Z–19:17:50Z, ~17–27 s): `timeout: no recent network activity` (QUIC) e falhas de dial, depois `Registered tunnel connection`, **mesma URL**. Meu monitor registrou 2 leituras `ERR` (19:17:24Z e 19:17:42Z); de resto, 200 em tudo. Segunda microqueda do túnel no dia (a primeira, 15:48).

### Início do teste ("Começamos", 16:49:37 BRT)
- 16:50:28 BRT (51 s depois): `telemetry_points` = **0 linhas**; `access_logs` só tem `signup` 15:51:26 e `login` 15:51:36 (anteriores ao teste; provável validação do Hefesto, não confirmado). **Nenhum signup/login/envio do celular do Vinicius no banco.** Health PC→túnel 200 durante todo o intervalo.
- Hipóteses a verificar (não confirmadas): compartilhamento ainda não iniciado; app sem login (precisa de conta nova ou credenciais); o app não alcançou o servidor.

### Origem do signup/login das 15:51 (16:54 BRT)
- [FATO] `access_logs` guarda `occurred_at`, `event`, `ip` (sem user-agent). O IP do `signup` (15:51:26) e do `login` (15:51:36) é **o mesmo IP público deste PC** (obtido por consulta externa de IP às 16:54). Conclusão: vieram da rede do PC, **não do celular do Vinicius em 4G**. (O IP não é reproduzido aqui.) Não há como confirmar o aparelho (sem user-agent), mas o IP basta para excluir o 4G.
- [FATO] Às 16:53:46 BRT: `telemetry_points` = 0; `access_logs` = apenas esses 2 eventos. O celular do Vinicius **não aparece** no servidor (sem signup, sem login, sem envio). Observação: o backend só registra `signup`/`login` em `access_logs`; uma sessão retomada por refresh token ou chamadas de leitura (mapa/estações) não deixam registro, então um app aberto e logado antes do teste poderia existir sem aparecer, mas **telemetria** só existe se houve envio.
- Regra do Luciano: os 60 s contam da hora que o Vinicius informar (ainda não informada).

### Pré-condição "envios em até 60 s": FALHOU (16:54 BRT)
- Início informado pelo Vinicius: **16:44**. Limite dos 60 s: 16:45. Às 16:54:52 BRT (**10 min 52 s** depois): `telemetry_points` = **0**; `access_logs` sem evento novo (só os 2 das 15:51, origem no PC).
- Health PC→túnel/local: **200 em todas as 64 leituras** desde 16:44 (nenhuma falha); `mv-tunnel` sem erros nos últimos 15 min. O caminho de rede visto do PC está sadio.
- Resultado dos critérios: **C1 NÃO AVALIÁVEL** (sem envios, não há T1); **C2** health do PC 200 na janela observada (não prova o caminho 4G); **C3 NÃO AVALIÁVEL** (0 pontos).
- Causas prováveis, **todas inferência** (backend sem log de requisições): (a) **o celular não tem conta neste servidor**: o banco local foi recriado às 15:11 (13 migrações) e não há signup do Vinicius; sem login o app não consegue enviar telemetria; (b) o app não descobriu a URL do Gist e usa o endereço embutido (túnel extinto); (c) compartilhamento não ativo de fato / consentimento não dado; (d) restrição de segundo plano ou localização; (e) envio rejeitado (401/integridade/captcha de dev), indistinguível de "não enviou" sem log. Nenhuma foi verificada.
- Não foi tocado em nada (nem túnel, nem servidor, nem banco além de leitura). Reinício do túnel **não executado** (sem trecho estável com envios).

### Relato do Vinicius (16:56 BRT)
- "O app está rodando certo, para ele está logado" (sem print). **Contradição com o servidor local:** às 16:56:28 `telemetry_points` = 0 e não existe login/signup do celular. Se o app está de fato logado, a sessão **não foi criada neste servidor**: o app fala com outro backend (p.ex. endereço embutido/antigo), ou a sessão é de um build anterior e o servidor local não a conhece/rejeita. Inferência; nada verificado. `oracle-backend`/`oracle-db` não foram consultados (proibido mexer).

### Novo login do Vinicius (relato 16:59 BRT; reconsulta 17:00:05)
- Relato: versão e funcionamento "conforme"; ele refez o login no APK (sem print).
- [FATO] Às 17:00:05 BRT: `access_logs` **continua só com os 2 eventos das 15:51** (origem no PC); `telemetry_points` = 0. O servidor local registra `signup`/`login` (o fez às 15:51), logo **um login feito no celular, se tivesse chegado, apareceria**. Não apareceu.
- [INFERÊNCIA FORTE] O app do Vinicius **não está alcançando este servidor** (o `mv-tunnel`/`:8080` local), apesar de o health do PC pelo túnel estar 200. O app pode estar apontando para outro endereço (p.ex. o túnel `oracle-tunnel-1`, também `*.trycloudflare.com`, aceito pela trava de host, ou o endereço embutido/antigo) ou o login/descoberta falha antes de chegar aqui. Sem log de requisições e sem acesso ao celular, não se confirma qual.
- Não foi consultado `oracle-backend`/`oracle-db` (proibido mexer).

### Pré-condição 3 atendida
- [FATO] Health em 4G, celular do Vinicius, pela URL do túnel: `{"status":"ok"}`. Print: `evidencias-2026-12-01/print-health-4g-1629.jpg` (indicador 4G+, relógio **16:29**, host terminado em `trycloudflare.com`).
- [DISCREPÂNCIA] O relato diz 16:24; o print mostra 16:29 (pode ser uma segunda abertura). Ambos antes das 16:40. A barra de endereço está truncada: não dá para confirmar no print qual subdomínio foi aberto (esperado `transcript-nails-shoe-years`). Wi-Fi desligado: só o ícone 4G+ aparece, sem ícone de Wi-Fi.
- [CONFIRMAÇÃO] Luciano/Dantas confirmaram a pré-condição (16:29). A conferência dos ajustes do celular (localização "sempre", bateria sem otimização, horário automático) não foi descrita item a item; mantenho como "declarada atendida, sem print".

## DECISÕES PENDENTES
1. (RESOLVIDA) Qual contêiner reiniciar: `mv-tunnel`, uma vez.
2. Quem confere os itens do celular (localização "sempre", bateria, horário automático) e faz o teste de health em 4G antes de sair.
3. Salvar o console do `gradlew run` para servir de "log do backend da janela", ou aceitar o banco como evidência.
4. Se a instalação por cima falhar por assinatura: abortar (recomendado) ou desinstalar com aval (perde login/dados do app).

## PRÓXIMO PASSO
Dantas: responder o item 1 e confirmar a instalação por cima + health em 4G no celular até 16:40; Heimdall inicia a coleta (health a cada 10 s + consulta de envios) assim que o Vinicius iniciar o compartilhamento.
