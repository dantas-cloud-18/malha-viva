# Estado do trabalho

## HANDOFF 2026-12-02 (sessões novas leem só isto)
Conferido em 2026-12-02 12:35 UTC. Só fatos gravados no repo; [INFERÊNCIA] vem marcado. Detalhes: `docs/decisoes.md`, `docs/sprint.md`.

**1. Estado.** Campo de 02/12 concluído (testador, 07:52 a 08:34 BRT). Fechamento: `docs/dossies/2026-12-02-fechamento-campo.md`; critérios: `docs/testes/2026-12-02-resultado-campo.md`. Causa da parada em Santa Cruz (manual ou automática): NÃO confirmada.

**2. Branches e worktrees** (a `main` está em `a08ec07`, origin: o PR 3 de `feat/s-017-observabilidade` foi mesclado em 02/12 às 14:46 BRT e trouxe S-017, S-018 (`TrackingTest`), S-034, S-035, S-037 (contadores), S-039, S-040 e S-041; as demais branches não foram mescladas).
- `feat/mapa-3d-motion` (origin `e8a5f00`): docs, sprint, decisões, estado. Só commitar por worktree separado.
- `feat/s-017-observabilidade` (origin `5e5484d`): backend e app da S-017, S-025, S-026, S-027 e S-035 (Hefesto).
- `feat/s-025-backup` (origin `8058227`): `scripts/backup` e teste de restauração (D-034, D-040).
- `docs/iris-design-ui` (origin `f5f0903`): análise, pacote, plano visual e specs da onda 1 da Íris. Sem push (só local): `docs/lgpd-retencao-d044` (`71ef9e7`, Mímir, aguarda a Têmis) e `docs/argos-compactacao` (`5164545`).
- **A pasta principal `C:\dev\malha-viva` está em `docs/iris-design-ui`** (a coordenação disse `docs/lgpd-retencao-d044`; o `git branch` mostrou `docs/iris-design-ui`). **NUNCA `git switch`/`checkout` nela: usar `git worktree`.** Worktrees: `.worktrees/atena-docs` (detached), `s-017`, `s025-backup`.

**3. Decisões D-046 a D-051.**
- D-046: conta do piloto de 25/11 preservada no expurgo; só revoga o dispositivo novo e apaga a janela.
- D-047: reinício único do `oracle-tunnel-1` (C1) confirmado e feito; C1 passou como amostra única.
- D-048: limiar do C3-T sobe para lacuna > 60 s com o trem em movimento.
- D-049: S-037 fundida no E8 (a S-039 foi aprovada em 12:11 UTC, ver sprint).
- D-050: domínio (S-023): não; custo de IA nos R$ 100: ainda não.
- D-051: ordem de execução e mapeamento da ordem do Luciano; `oracle-*` só com ordem dele.

**4. Sprint aberta (ordem da D-051).** S-018 (Portão 0, `TrackingTest` verde) primeiro; depois S-041, S-039, S-040, S-034, S-035, S-036, S-038; S-037 junto com o E8. S-028 a S-033 (UI) ficam PROPOSTO para a etapa da Íris; só o Luciano as aprova.

**5. Pendências só do Luciano.** Merge das demais branches na `main` (o PR 3 já foi mesclado); parada automática (o testador tocou em Parar?); Bloco 3 (gravar posição bruta, S-020); domínio (não); 4 notas do Graphify para revisar; rotação do log do `oracle` e qualquer mudança em `oracle-*`; aprovar S-028 a S-033.

**6. O que cada papel faz a seguir.**
- Hefesto: seguir a ordem da D-051 a partir da S-018; sem tocar em `oracle-*` sem ordem.
- Têmis: parecer final da S-017 e revisão dos arquivos da Mímir antes de qualquer commit deles; E8 e E9 depois.
- Heimdall: redefinir as classes do C3-T para 60 s, fechar o C8 (expurgo) e confirmar a parada com o testador.
- Íris: retomar a UI só depois da S-018 e da aprovação; corrigir a frase "E1 a E4 cabem antes do reteste" (D-037).
- Mímir: alinhar RIPD, `RETENCAO.md` e consentimento à D-044 (30 dias `train_events`, 7 dias bruto); sem commit antes da Têmis.
- Atena: manter sprint, decisões e estado; registrar respostas do Luciano com a fonte literal; não aprovar por inferência.
- Hugin: fechar o texto dos segredos do Gist e a análise do campo, só leitura.
- Argos: explicar o escopo e commitar `docs/argos-compactacao`.

**7. Regras fixas.** Sem merge na `main` sem ordem do Luciano. `oracle-*` só com ordem dele. Trailer D-027: commits de agentes levam `Co-Authored-By: Claude <noreply@anthropic.com>`; manuais não. Aprovação só com texto literal do Luciano (id da mensagem). Nunca `git switch` na pasta principal. Fatos separados de [INFERÊNCIA]. Sem coordenadas, IP, token ou senha em documento.

## Atualização 2026-12-09 (Etapa 8, segurança S-014/S-015, branch `seg-s014`)
- [FEITO] Integridade do piloto: `PilotIntegrityVerifier` (HMAC-SHA256 do segredo `MALHAVIVA_PILOT_SECRET`, carimbo de ±5 min, nonce de uso único). O literal `dev-integrity` só vale com o serviço preso a 127.0.0.1 (`MALHAVIVA_BIND`/`HOST`); no servidor exposto é recusado. O release de piloto atesta com o segredo injetado no build pelo ambiente (nunca no repositório).
- [FEITO] Tokens: teto de 3 tokens emitidos por IP a cada 6 h (tentativa recusada não gasta); 1 token = 1 trem por vez (o id sai do outro sentido ao entrar num novo). `MALHAVIVA_TRAIN_MIN_CONTRIBUTORS` não foi alterado (decisão 3).
- [FEITO] Cadastro: `invite_code` comparado em tempo constante com `MALHAVIVA_INVITE_CODE` (403 `invite_required`) e teto diário global (`MALHAVIVA_SIGNUP_DAILY_CEILING`, padrão 50, 429). O app manda o convite injetado no build.
- [FEITO] LGPD: o servidor recusa consentimento de `location` para menor de 18 (403 `location_forbidden_for_minors`).
- [FEITO] `MALHAVIVA_DEV_SHOW_OTP=true` derruba a subida fora de 127.0.0.1; `infra/local` publica em 127.0.0.1 por padrão (`up.ps1 -Lan` para abrir).
- [FEITO] Docs públicos sem endereço de túnel, ID do Gist, IP da LAN e nome do testador (marcadores `<TUNEL>`, `<GIST>`, `<IP_LAN>`, `<TESTADOR>`). Os scripts do Gist leem o ID de `MALHAVIVA_GIST_ID`. O histórico do git continua com os valores antigos: por isso a rotação é obrigatória.
- [JÁ ESTAVA NA MAIN] Teto de corpo no check-in e limite de tentativas do OTP parental (PR 18); o código parental só é gerado se o envio for permitido.
- [PENDENTE, USUÁRIO] Gerar segredo do piloto e convite localmente e pôr no `.env` do servidor; trocar o token do Gist (escopo só `gist`) e o túnel; instalar o APK novo no celular do testador (o APK antigo deixa de enviar posição); conferir que `MALHAVIVA_DEV_SHOW_OTP` não está ligado.
- [LIMITE] `MALHAVIVA_DEV_CAPTCHA` continua necessário para o servidor subir (não há CAPTCHA real); o convite cobre o cadastro até o Turnstile na publicação.

## Atualização 2026-12-04 (ATENA)
- [FATO] PR #13 (dados OSM e teste de geometria) mesclado na `main` em 04/12 12:01Z, commit `9924393`, por ordem do Luciano. Sem job `check` (backend e Android) no PR.
- [FATO] PR #14 (modelo multi-ramal, V16 aditiva) mesclado na `main` em 04/12 12:56Z, commit `111f048`, por ordem do Luciano.
- [FATO] Parecer da TÊMIS, PR #14: APROVADO COM RESSALVAS. Ressalvas 1 e 2 fechadas no commit `2d8cf8a`; 3 e 4 aceitas pelo Luciano.
- [FATO] PR #13: a TÊMIS revisou só os trechos tocados pelos critérios, não as 8906 linhas. Revisão parcial.
- [FATO] Migrações na `main`: V1 a V14 e V16. V15 está livre e a S-020 usa V17.
- [FATO] Decisões D-062 a D-066 e S-050 registradas (PROPOSTO → PARCIAL). Escopo: 8 ramais, rastreamento só no Ramal Santa Cruz.
- Próximo: Luciano decide sobre o rastreamento nos demais ramais (D-065).

## Atualização 2026-12-02 (Atena)
- [FATO, relatório do Hefesto, repassado pela Mímir às 12:16 UTC] `telemetry_points` = 0 foi desenho: a posição só existe em memória e o backend não grava telemetria bruta.
- Gravar posição bruta ou não é decisão futura do Luciano (Bloco 3, S-020). Até lá, o expurgo do campo exclui `train_events` e sessões da janela (S-027), sem TTL de posição.
- `train_events` no banco: 30 dias (D-044); o backup exclui os dados (D-040).
- Graphify (informado pela coordenação, 12:21 UTC; a ATENA não verificou o índice): o índice cobre só a `main` (commit `51a54c3`, 3.797 nós); os branches `feat/` e `docs/` ficam fora até o merge.
- 4 notas técnicas do Graphify, sem dados pessoais, aguardam revisão do Luciano.
- [FATO, `gh api`, só leitura] PR 3 mesclado às 17:46:43Z (aberto às 17:46:16Z, head `dc8f2db`). No PR: 6 checks de segurança (5 success, zap skipped), sem Android nem backend; na `main` (`a08ec07`), depois do merge: 10 checks, todos success exceto zap (skipped), com dois `check` (17:49:49Z e 17:51:57Z; qual é Android e qual backend: [DADO AUSENTE]).
- S-018, S-034, S-035, S-039, S-040 e S-041 FEITO por commit na `main`; S-037 parcial (contadores). CI/testes não verificados pela Atena; ressalva do Hefesto na D-053.
- [FATO, `gh api`] PR 4 (E8 dados, `f917bfc`, 18:02:30Z) e PR 5 (E1, `cb04925`, 18:40:42Z) mesclados na `main`. `gitleaks` falhou no merge commit do PR 4 (exit 125, [INFERÊNCIA] falha de container) e passou nos commits seguintes. S-028 e S-037: FEITO PARCIAL (D-054, D-055).

## Atualização 2026-12-01 (Atena)
- [FATO] Repo oficial: `C:\dev\malha-viva`, privado, remoto `dantas-cloud-18/malha-viva`. `C:\Projetos\malha-viva` está arquivado: não usar.
- [FATO] Branch `feat/mapa-3d-motion`, HEAD `38eab29` no início desta consolidação, árvore limpa e em sincronia com `origin`.
- [FATO] Criados `docs/decisoes.md` (D-001 a D-027) e `docs/sprint.md` (S-001 a S-016, todos PROPOSTO exceto S-016) a partir de `docs/dossies/2026-12-01-atena-consolidacao.md`.
- [DECIDIDO 2026-12-01] D-026: Oracle Always Free (ARM) + Cloudflare Tunnel, 100% Docker, backup diário do Postgres obrigatório, revisar com tráfego real ou receita. D-027: agentes mantêm o trailer Co-Authored-By; commits manuais sem trailer.
- [BLOQUEIO EXTERNO] `docs/trecho.md` (lista de estações Realengo ↔ Santa Cruz) depende do <TESTADOR>. `docs/testes/` recebe o primeiro registro hoje, depois do teste do Hefesto (S-016).
- Sprint: S-001 FEITO (evidência: D-026, commit `ca3274b`). S-017 (backup diário do Postgres) e S-018 (deploy 100% Docker) criadas como PROPOSTO, responsável Hefesto, ligadas a D-026. S-002 (VM Oracle ARM) pendente e não bloqueia o teste local de hoje.
- Meta do dia (APROVADO, Hefesto): S-016, primeiro teste do servidor hoje, local + 2º computador. Faltam registros de campo e `docs/trecho.md` (ver bloqueio externo acima).
- [FATO] S-017 (Hefesto, branch `feat/s-017-observabilidade`, a partir da tag `v0.1.8`, `0bec954`): .1 log em `POST /v1/telemetry/*` (`token_ref`, sem coordenadas nem token); .2 auditoria de refresh em `session_audit` (V14 aditiva, sem IP e sem token; o app envia só o cabeçalho `X-Auth-Reason: restore` e o `device_id` vem do servidor; resultado OK, UNKNOWN, EXPIRED, REVOKED, REUSE ou FAIL reservado; retenção de 30 dias, D-028); .3 diagnóstico no diálogo Servidor (0.1.9, versionCode 10); .4 docs (o release TEM o menu Servidor oculto). Fora: .5, .6 e `TrackingTest` (S-018), que já falha na própria tag `v0.1.8` (4 testes).
- As seções abaixo são de 2026-11-26 e não foram reverificadas hoje.

Atualizado em 2026-11-26. Branch `feat/mapa-3d-motion` (a partir de `feat/fase-1`, HEAD `ceedb93`). ~~Nada commitado~~ (desatualizado em 2026-12-01: as etapas 1 a 5 já estão commitadas, ver `git log`).

## Sincronização de estado 2026-12-01 18:00 BRT (ATENA externa)
Registro do que foi informado; nada foi implementado nem verificado além do que está marcado [FATO].
- Sprints (externas): S-017 Observabilidade parte 1, APROVADA 17:44, com o Hefesto na branch `feat/s-017-observabilidade` (a partir da tag `v0.1.8`, `0bec954`): .1 log em `POST /v1/telemetry/*` sem coordenadas nem tokens; .2 auditoria de refresh/restore (`session_audit`, V14 aditiva, sem IP e sem token, `device_id` no cabeçalho do app, a registrar no RIPD); .3 tela de diagnóstico (0.1.9, versionCode 10); .4 correção de docs (o release TEM o menu Servidor oculto). Fora: .5, .6 e `TrackingTest` (S-018 externa). Planejadas: S-019 Segurança (3 a 4 dias; depende da S-017 e do domínio) e S-020 Telemetria "C reduzida" (2 a 4 dias; V15; `segment_stats` adiado até k ≥ 5).
- Infra (Luciano, até 08/12): domínio `malhaviva.com.br` + Cloudflare + túnel nomeado `api.malhaviva.com.br` + 2FA (GitHub, Registro.br, Cloudflare) + alertas de DNS. Reteste Santa Cruz → Central depois de S-017, S-019, S-020 e do domínio (após 10/12); reserva: build dev com URL fixa do túnel.
- Decisões M1 a M3 e T1 a T4: **CONFIRMADAS pelo Luciano em 2026-12-01 (D-032)**. Pendentes antes do reteste: condições (a) e (b) da D-029 (2FA e escopo do token do Gist).
- TÊMIS sobre `0bec954`: release REPROVADO (P0, `ServerDialog.kt:47`); teste interno APROVADO COM RESSALVAS; P1 `*.trycloudflare.com` em `ServerDiscovery.kt:60-64`; P2 refresh sem auditoria.
- Threads: HUGIN aguardando o texto completo (segredos do Gist parcial); HEFESTO na S-017.2; TÊMIS, MÍMIR e HEIMDALL em andamento.
- [RESOLVIDO 2026-12-01, delegado pelo Luciano] Colisão de IDs: as tarefas locais de D-026 foram renumeradas para S-021 (backup diário do Postgres) e S-022 (deploy 100% Docker). S-017 e S-018 ficam com a numeração da ATENA externa (Observabilidade e TrackingTest); S-019 e S-020 idem. Os registros anteriores neste arquivo que citam S-017/S-018 como backup/Docker referem-se a S-021/S-022.
- [FATO] `feat/mapa-3d-motion` está em `fb939c1`, além do `76d1662` citado na regra "sem merge"; `feat/s-017-observabilidade` existe localmente (HEAD `a892af5`, S-017.1).
- [FATO] Árvore com alterações não commitadas de terceiros: `docs/decisoes.md` (D-028, retenção de 7 dias com opt-in) e `docs/testes/2026-12-01-servidor-local.md`. Não toquei neles.
- Regras: não mexer nos containers `oracle-backend`, `oracle-tunnel`, `oracle-db` sem aprovação; sem merge em `main` nem em `feat/mapa-3d-motion`.

## Feito
- Etapa 1: `TrainMotion.kt` (suavização das posições), com testes.
- Etapa 2: troca do osmdroid pelo MapLibre 13.7.1 com tiles do OpenFreeMap, vagões em extrusão e câmera que segue o trem. Conferida no emulador.
- Etapa 3 (protótipo glTF): Filament 1.80.0 desenha os vagões numa TextureView transparente por cima do MapView (`TrainModelOverlay.kt`, `MapCamera.kt`, `trainCarPoses`). No emulador com a GPU do PC: 36 a 60 fps com 4 vagões e descolamento de 1,45 a 1,8 px. **Passou no critério.** Se o Filament falhar, o mapa volta para a extrusão.
- Checagens verdes: `:feature:trains:testDebugUnitTest ktlintCheck detekt lintDebug`.
- Teste em celular real em 2026-11-26: ASUS_A001D (Snapdragon 625, Adreno 506, 3 GB de RAM, Android 8.1, tela 1080x2280), com 4 vagões e a câmera seguindo o trem. **Não passou no critério.**
  - Com o Filament: o overlay faz de 5 a 11 fps (60 sem vagões) e o mapa (SurfaceView) faz cerca de 20 fps. O descolamento fica perto de 1 px, com picos de 9 e 22 px.
  - Sem o Filament (só extrusão, build temporária): o mapa faz cerca de 17 fps. **O gargalo principal é o MapLibre neste aparelho**, não o Filament.
  - Não é CPU: a thread principal usa cerca de 50% de um núcleo e os outros 7 ficam livres. O aparelho está com pouca memória livre (cerca de 47 MB) e com swap em uso.
  - Otimização feita no mesmo dia: o GeoJSON dos trens vai para o mapa a no máximo cerca de 15 Hz, e a fonte da extrusão não é reenviada quando o Filament está ativo. Os prédios 3D do estilo ficam escondidos em todos os aparelhos (`hideBuildings3d` em `TrainsMap.kt`), por decisão do usuário. Isso também resolve o problema dos prédios que não escondiam o trem.
  - Resultado no ASUS: no trecho denso de Campo Grande, o mapa foi de 6 a 10 fps para 22 a 30 fps, e o overlay de 8 a 10 para 26 a 37. Em trechos mais vazios, o mapa faz de 37 a 46 fps e o overlay de 41 a 59, com descolamento de 1 a 2 px. O limite de 15 Hz sozinho ficou dentro do ruído da medição. Sem os prédios, o Filament roda bem neste aparelho, então ele continua ligado.
  - Tamanho por ABI, estimado a partir do APK debug: as libs nativas ocupam 17,9 MB em arm64-v8a e 13,3 MB em armeabi-v7a (libmaplibre 12,4 MB, Filament e gltfio 5,5 MB); o resto do APK ocupa 15,5 MB, sem R8. O release real não foi gerado, porque exige keystore e URL https.

## Decisões
- O pós-processamento do Filament está desligado: no SwiftShader os shaders não compilam, e com ele ligado o overlay apareceu branco (sem confirmação da causa). Por isso não há tonemapping, a luz é calibrada à mão (50k/22k) e a cor vai em sRGB cru quando a tela não converte.
- O teto do vagão vai na cor do estado, porque de cima é o que aparece.
- O emulador só funciona com `-gpu host`. Com o SwiftShader, o fps não vale como medida.

## Pendências
- No trecho denso, o mapa ainda fica abaixo de 60 fps (22 a 30) mesmo no modo leve. Os próximos suspeitos são os rótulos e POIs do estilo e a câmera em movimento contínuo.
- Ainda falta medir no celular real o atraso da câmera ao girar e o tamanho do APK release por ABI.
- O celular de teste está com a build atual, apontando para <IP_LAN>.
- O chip "Visão geral" fica sem fundo por cima do nome da estação; resolver na repaginação.
- Fonte e licença do modelo glTF real (etapa 4): [A PREENCHER]. O modelo atual é `assets/models/vagao_provisorio.glb`, gerado por script.
- Outros [A PREENCHER]: papel de Expo, Instant e Nhost, logo v05 final, macOS para o iOS, planilha e Supabase (P2).

## Próximo
Etapa 5 feita em 2026-11-26: `core/designsystem/Panels.kt` com `StatusPill`, `BigNumber`, `TrainCard`, `StationBoard`, `MapInfoSheet` e `SharingRing`, usando só os tokens. Ainda não estão em uso; as telas entram na etapa 6. O log `MV3D` e as chaves de teste foram removidos. Por pedido do usuário, a etapa foi commitada e saiu um APK para teste de campo. APK de campo: 0.1.8 (código 8, piloto), com a URL do túnel embutida como padrão (`-Pmalhaviva.apiBaseUrl`). O release TEM o menu Servidor oculto para trocar a URL (como abrir: `docs/runbook.md`, seção 9). Se o túnel reiniciar, a URL muda; o 0.1.8 em diante a redescobre sozinho pelo Gist, e o 0.1.8 de código 8 exige digitar a nova URL nesse menu. No ASUS, o Filament subiu no release (R8), sem cair na extrusão e sem crash. Corrigida a manutenção de partições do backend, que falhava com `invalid value "metr" for "YYYY"`: o planner aplicava o `to_timestamp` no `pg_class` inteiro. A migração V13 move a conversão para dentro do laço, e há um teste que força o hash join. Já está aplicada no piloto. Próximo: teste de campo e depois a etapa 6. Depois vêm as etapas 6 a 10.

## Ambiente local (fora do git)
Os scripts de apoio estão em `C:\dev\mv-ferramentas-locais\`:
- `backend-local.ps1`: backend local com segredos descartáveis e o compose `mv-verifica`.
- `ui.ps1`: comandos de interface pelo adb.
- `gps_trajeto.py`: GPS simulado. Use `python -I gps_trajeto.py 14 900`.
- `gerar_vagao_glb.py`: gera o vagão provisório.
- `ramal.json`: traçado do ramal.

No app, o mapa precisa estar em "Para Central" para mostrar o trem simulado. O container do banco está parado, não removido. `backend-local.ps1` agora atualiza a senha do banco a cada execução, porque o volume guarda a senha da primeira criação.

Para testar num celular real (Android 8.1), o `adb reverse` não funciona pelo Wi-Fi. A saída é a URL da LAN: `-Pmalhaviva.apiBaseUrl=http://<IP do PC>:8080`, mais uma linha temporária com esse IP em `app/src/debug/res/xml/network_security_config.xml`, que precisa ser desfeita depois do build. O GPS simulado roda no emulador (`ANDROID_SERIAL=emulator-5554`), e o celular só exibe o trem que vem do servidor. Scripts novos: `build-celular.ps1` (build pela LAN, desfaz a edição de rede e instala), `fps-mapa.ps1` (fps pelo SurfaceFlinger) e `ab-mapa.ps1` (compara as chaves `debug.mv.*`).

## Papéis
- 2026-12-07: **Nêmesis** é papel definitivo do Luciano, com controle total da operação. Checagem ao fim de cada passo mantida como verificação, sem caráter de bloqueio.

## Atualização 2026-12-09 (S-025b, backup diário)
- [FATO] Entregue: backup diário cifrado (age) com cópia externa (rclone), alerta e retenção 14 diários + 8 semanais (`scripts/backup/`, `docs/backup-restauracao.md`). Teste com dados sintéticos OK (dump, cifra, envio, hashes, falha simulada, retenção).
- [PENDENTE] Restauração real a partir da cópia externa com a chave privada (`restore-offsite-test.ps1 -Mode Full`) e reaplicar exclusões LGPD no cenário real.
- [PENDENTE] Teste do e-mail de alerta com SMTP real (hoje só o `alerts.log` foi verificado).
- [PENDENTE] Configurar o destino do Google Drive no rclone e o arquivo de configuração fora do repo (modelo local, sem segredos).
- [PENDENTE] Criar a tarefa agendada 03:30 (backup) e 09:00 (verificação) no PC; depois migrar para a VM.
