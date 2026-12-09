# Estado do trabalho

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

## Atualização 2026-12-09 (S-025b, backup diário)
- [FATO] Entregue: backup diário cifrado (age) com cópia externa (rclone), alerta e retenção 14 diários + 8 semanais (`scripts/backup/`, `docs/backup-restauracao.md`). Teste com dados sintéticos OK (dump, cifra, envio, hashes, falha simulada, retenção).
- [PENDENTE] Restauração real a partir da cópia externa com a chave privada (`restore-offsite-test.ps1 -Mode Full`) e reaplicar exclusões LGPD no cenário real.
- [PENDENTE] Teste do e-mail de alerta com SMTP real (hoje só o `alerts.log` foi verificado).
- [PENDENTE] Configurar o destino do Google Drive no rclone e o arquivo de configuração fora do repo (modelo local, sem segredos).
- [PENDENTE] Criar a tarefa agendada 03:30 (backup) e 09:00 (verificação) no PC; depois migrar para a VM.
