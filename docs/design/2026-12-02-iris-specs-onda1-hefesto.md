# ÍRIS: especificações finais da onda 1 para o HEFESTO (2026-12-02, 14:55 BRT)

PAPEL: ÍRIS → HEFESTO (via ATENA). Só especificação; nenhuma linha de código foi escrita. Base: `origin/main` em `a08ec07` (PR 3 mesclado, S-018 já na main). Complementa `2026-12-02-iris-plano-visual-priorizado.md` (ordem), `2026-12-02-iris-pacote-aprovavel-mimir.md` (wireframes e strings) e `2026-12-02-iris-analise-ui.md` (achados). Onde este arquivo diverge do pacote, vale este (a divergência está marcada).

## 0. Status de aprovação (para a ATENA registrar com a fonte literal)
- Textos literais do Dantas, repassados pela coordenação às 17:48Z: "Vamos começar com a íris" (`cmsg_01Xq4q2sVdNcLy6xvVzArHroH5R1h6MsXQYMfcPFV6MXEp`) e "Quero o plano dela em excecução" (`cmsg_01Xq4q2sVdNcLy6xvVzArHroNEeDejhYiWwHYdiMbWdP5W`).
- O mapeamento para "onda 1 APROVADA" (S-028, S-029, S-032 e E8 fundido na S-037, mais os 3 campos novos do diagnóstico) foi feito pela coordenação; a ÍRIS não o infere. A ATENA registra a fonte literal e o mapeamento, como fez na D-049/D-051. As mensagens citadas têm autor "Dantas"; o sprint atribui as aprovações ao Luciano: a ATENA confirma que é a mesma decisão.
- **Fora da aprovação:** contador de pontos retidos pelo corte de 300 m (não entra). S-030, S-031, S-033 (E4, E7, E5) e E6, E9 a E11 seguem PROPOSTO.
- D-039: a trava do Bloco 3 foi liberada para E1; o HEFESTO usa o nível do modelo que o Luciano definir para a E1 (`ColorScheme` inteiro).

## 1. Regras comuns às 4 etapas
1. Um PR por etapa, nesta ordem: **E1 → E8(+S-037) → E3 → E2**. Sequencial: todos tocam `core/designsystem` e `TrainsScreen`.
2. Build separado. Nada no APK 0.1.8 congelado (D-037); versão nova só quando a ATENA disser.
3. Antes de cada commit: `ktlintCheck`, `detekt` e testes verdes no módulo alterado (CLAUDE.md). `.\gradlew.bat` pelo PowerShell.
4. Contratos mandam: `contracts/brand-tokens.json` antes do Kotlin. **Nada em `ios/`**: [VERIFICADO] `ios/Packages/MalhaVivaKit/Sources/DesignSystem/MalhaVivaTheme.swift` é um stub sem cores, então o critério "iOS inalterado" é `git diff origin/main -- ios` vazio.
5. Estado nunca só por cor (cor + glifo + texto), inclusive "selecionado".
6. Sem coordenadas, IP, token, `account_id`, `device_id` ou UUID em tela, log, texto copiado ou documento.
7. Strings só em `strings.xml` do módulo (pt-BR). Sem texto fixo em Kotlin.
8. Comentários e commits sem referência a ferramentas de IA; trailer dos commits de agente conforme D-027.

---

## 2. E1 (S-028): tokens, `ColorScheme` completo, teste de papéis — Bloco 3

### 2.1 Alterações em `contracts/brand-tokens.json`
Acrescentar em `color.light` e `color.dark` **só hex de 6 dígitos** (o `scripts/check_tokens.py` lê `val` como string ou dicionário de hex; um dicionário `{base, alpha}` como no rascunho do pacote **quebraria o script**: divergência com o pacote, seção 3).

| Chave | Claro | Escuro |
|---|---|---|
| `surfaceRaised` | `#FFFFFF` | `#14473A` |
| `outline` | `#6F8A7D` | `#7E9A8D` |
| `outlineSoft` | `#B9CCC2` | `#2C5A4C` |
| `selected` | `#CFE5D8` | `#1E5A47` |
| `onSelected` | `#0B2B22` | `#F2F5F3` |
| `accentText` | `#25693F` | `#48D467` |
| `scrim` | `#0B2B22` | `#000000` |

Valores alterados: `light.textMuted` `#4F6A5F` → `#3F584D`; `light.status.noSignal` `#5F6B66` → `#56625D`.

Novos blocos de topo (não são cores; fora de `color`, o script não os lê):
```json
"alpha": { "glass": { "light": 0.92, "dark": 0.90 }, "glassBorder": 0.6, "scrim": { "light": 0.4, "dark": 0.55 } },
"elevation": { "card": 2, "panel": 6 },
"contrastMode": { "glassAlpha": 1.0, "borderDp": 2, "mutedAsText": true }
```
Em `type.scale`: `"minutesDisplay": [34, 38]` (Space Grotesk Bold, `tnum`).
Derivados em código, sem token de cor próprio: `glass` = `surface` com `alpha.glass`; `glassBorder` = `outline` com `alpha.glassBorder`.

### 2.2 Kotlin (`core/designsystem`)
- `MalhaVivaColors.kt`: novos campos `surfaceRaised, outline, outlineSoft, selected, onSelected, accentText, scrim` com o **mesmo nome do JSON** e a sintaxe `nome = Color(0xFFRRGGBB)` (o script casa por regex `\bnome\s*=\s*Color(0xFF…)`). Atualizar os dois objetos (`Light…`, `Dark…`) e os valores alterados.
- Constantes de alfa (`GLASS_ALPHA_LIGHT = 0.92f` etc.) num `object MalhaVivaAlpha`; **estender `check_tokens.py`** para comparar o bloco `alpha` com essas constantes, e `.github/workflows/repo.yml` segue chamando o script.
- `MalhaVivaTheme.kt`, `toColorScheme()`: preencher **todos** os papéis do Material 3 (mapeamento do pacote, seção 3, tabela "Mapeamento no ColorScheme"): `secondaryContainer/onSecondaryContainer = selected/onSelected`; `surfaceContainer*` = `surfaceRaised` (Highest, High, normal) e `surface` (Low, Lowest); `outline/outlineVariant = outline/outlineSoft`; `errorContainer = interrupted` a 12% sobre `surface` e `onErrorContainer = text`; `scrim = scrim.copy(alpha)`; `surfaceVariant/onSurfaceVariant = surface/textMuted`; mais `tertiary*`, `inverse*`, `surfaceTint`, `primaryContainer`, `secondaryContainer`, `onXxx` que ainda estiverem no padrão. O BOM é `2026.11.01`: [INFERIDO] já expõe `surfaceContainer*` (Material 3 ≥ 1.2); se algum papel não existir, o HEFESTO reporta e não contorna.
- Chip/filtro selecionado, abas e segmentado: componente usa `selected` + borda `outline` 1,5 dp + marca (✓ ou glifo). Regra de componente, não opcional ([CÁLCULO] `selected` sozinho dá 1,19:1 claro e 1,59:1 escuro sobre `surface`).
- `MalhaVivaTheme.colors` ganha acesso a `glass` e `glassBorder` (funções `@Composable` ou propriedades) para E2/E3/E6.

### 2.3 Testes (`ContrastTest.kt` e novo teste de papéis)
Estender `ContrastTest.check` com (valores calculados pela ÍRIS; **limites** são o aceite, não os números):
- `outline` sobre `surface` ≥ 3:1 (claro 3,36; escuro 4,19) e sobre `surfaceRaised` ≥ 3:1 (3,75; 3,46).
- `onSelected` sobre `selected` ≥ 4,5:1 (11,46; 7,33).
- `textMuted` sobre `surface` ≥ 4,5:1 (6,94; 5,78) e sobre `surfaceRaised` ≥ 4,5:1 (7,74; 4,77).
- `accentText` sobre `surface` e sobre `surfaceRaised` ≥ 4,5:1 (5,94/6,62; 6,63/5,47).
- `noSignal` sobre `surface` ≥ 4,5:1 (5,71; 5,07).
- Teste novo: **nenhum papel de `toColorScheme()` igual ao de `lightColorScheme()`/`darkColorScheme()` padrão** (via reflexão simples sobre os papéis conhecidos ou lista explícita).
- [CÁLCULO, regra de uso] Em `surfaceRaised` escuro, `lowConfidence` dá 4,40:1 e `interrupted` 4,62:1: **cor de estado sobre `surfaceRaised` só em glifo/borda (≥ 3:1); texto de estado sempre em `text`**. Vale para E2 e E8.

### 2.4 Aceite E1
1. `python3 scripts/check_tokens.py contracts/brand-tokens.json …/MalhaVivaColors.kt` verde; `ktlintCheck`, `detekt`, `:core:designsystem:testDebugUnitTest` verdes.
2. Captura (emulador ou ASUS) nas telas Trens, Viagem e Conta, claro e escuro: nenhuma cor roxa do Material; bordas dos chips visíveis.
3. `git diff origin/main -- ios` vazio.
4. Nenhuma cor hexadecimal fora de `MalhaVivaColors.kt`/JSON.

---

## 3. E8 + S-037: tela de diagnóstico — Bloco 3 (segurança e privacidade)
Depende de E1 (cartões `surfaceRaised`). **Condição de segurança aberta:** a TÊMIS ainda não decidiu "sem `FLAG_SECURE`". Esta spec implementa o caminho do Luciano ("Sim"); se a TÊMIS negar, "Copiar diagnóstico" vira o único meio e o resto fica igual.

### 3.1 Dados: `UploadDiagnostics` (`feature/tracking/.../net/UploadDiagnostics.kt`)
Os três campos novos aprovados, **só numéricos/enumerados, sem posição**:
- `lastAcceptedAtMs: Long?` (hora do último 202; é a hora pedida na S-037),
- `lastAttemptAtMs: Long?`,
- `lastOutcome: UploadOutcome?`.

Mudanças:
- `UploadDiagnosticsSnapshot` ganha os campos (padrão `null`); `reset()` volta tudo a `null`; `attempts` e `toText()` continuam.
- `UploadDiagnostics.record(outcome: UploadOutcome, nowMs: Long = System.currentTimeMillis())`: atualiza `lastAttemptAtMs` e `lastOutcome`; se `ACCEPTED`, também `lastAcceptedAtMs`. O relógio é parâmetro para teste determinístico. `HttpBatchUploader` e `RetryQueue` não mudam de chamada (os pontos de `record` já existem: `HttpBatchUploader.kt:60,76,88`).
- **Coordenação com a S-039:** a S-039 troca o retorno de `upload` por resultado tipado. `UploadOutcome` deve ser o vocabulário comum; se a S-039 criar outro enum, converter na fronteira, sem segundo vocabulário na tela. A S-039 está aprovada mas depois na ordem da D-051: o E8 não a espera (usa `UploadOutcome` atual).
- **Fora do escopo:** contador de pontos retidos pelo corte de 300 m (não aprovado). Sem ele, o veredito "nada a enviar por causa do corte" não existe: a tela não afirma essa causa.

### 3.2 `toText()` sanitizado
Cabeçalho (versão e código, tipo do endereço em uso (no debug, a URL), origem, `/v1/health` com horário) + linhas atuais dos contadores + `último envio aceito há N s` + `último resultado: <rótulo>` + `gerado às hh:mm`. **Nunca**: token, coordenada, IP, e-mail, `account_id`, `device_id`, UUID de sessão. Teste de unidade que falha se o texto casar padrões de UUID, e-mail, IPv4, `lat`/`lon`, `Bearer`/`token`.

### 3.3 Tela (`app` module; substitui o `AlertDialog` do `ServerDialog.kt`)
- Novo `DiagnosticsScreen` em tela cheia, rolável, `TopAppBar` "Diagnóstico" com voltar. Leitura periódica: tick de 1 s (mesmo padrão de `TripDiagnosticsPanel`, `TrackingExtras.kt`) sobre `TrackingEnvironment.diagnostics.snapshot()`; o estado de viagem de hoje (`TrackingBridge.diagnostics`) fornece "último ponto bom" e precisão (mostrar **idade e precisão, nunca coordenada**).
- Ordem dos cartões (`surfaceRaised`, borda `outlineSoft`): **Veredito**, **Envios desta sessão**, **Fila de reenvio**, **Viagem** (último ponto bom, precisão), **Servidor** (no release: tipo do endereço, padrão ou salvo à mão, origem e saúde com `StatusPill`: texto em `text`, sem a URL completa; no debug, também a URL; D-056), **Aparelho** (Android, modelo, economia de bateria, localização em segundo plano), **Versão**. Rodapé fixo: `Testar agora` (56 dp, primário), `Copiar diagnóstico`, `Compartilhar`. Seção recolhida "Avançado": `Endereço da API` com validação inline e `Salvar`/`Restaurar padrão` (**só em `BuildConfig.DEBUG`**; no release o cartão Servidor não mostra a URL completa nem edita), e `Zerar contadores` com confirmação.
- Wireframe, rótulos e strings: `iris-plano-visual-priorizado.md` seção 4.3 a 4.5 (vale; contadores zerados em `textMuted`, falha não zero com glifo + peso).
- **Veredito**: primeira regra que casar, nesta ordem: (1) `lastOutcome = UNAUTHORIZED` → "Sessão recusada. Entre de novo." (`interrupted`); (2) `NETWORK` ou `SERVER_ERROR` → "Sem conexão com o servidor" (`noSignal`); (3) `RATE_LIMITED` com `lastAttemptAtMs` ≤ 60 s → "Servidor pediu pausa; reenviando devagar" (`delayed`); (4) `queueSize > 0` → "N lotes aguardando reenvio"; (5) `lastAcceptedAtMs` ≤ 15 s → "Enviando normalmente" (`onTime`); (6) `attempts = 0` → "Ainda sem tentativa de envio" (`noSignal`); (7) senão "Sem envio aceito há N s". **Limites 60 s e 15 s são [PRESSUPOSTO]**: constantes nomeadas; o HEIMDALL ajusta. Lógica pura em função testável (`verdictOf(snapshot, nowMs)`), sem `Composable`.
- **Entrada:** pressão longa no título (Entrar, Cadastro, Conta), como hoje, **mais** linha "Diagnóstico" no fim da Conta [DESCONHECIDO: o Luciano não respondeu se aparece no release; implementar a linha, e a ATENA confirma se o release a mostra; hoje a regra do runbook é menu oculto].
- **FLAG_SECURE:** [VERIFICADO] `SecureScreen` liga `FLAG_SECURE` por contagem de referência enquanto uma tela sensível está *composta*. Um diálogo ou overlay por cima de `AuthScreen` mantém a flag. Por isso a tela de diagnóstico **substitui** o conteúdo no `AppRoot` (`if (showDiagnostics) DiagnosticsScreen(...) else { …existente… }`), em vez de aparecer por cima, para que o `SecureScreen` saia da composição. Risco: perde estado local não salvo da tela de conta; o estado de login vive no `AuthViewModel`. O HEFESTO confere em aparelho e reporta se o print continuar bloqueado.
- `BackHandler` fecha a tela e volta ao ponto de onde veio.

### 3.4 Aceite E8
1. Teste de unidade de `verdictOf` com um caso por regra; só uma regra por vez (ordem acima).
2. Teste de `record`: `lastAcceptedAtMs` só muda em `ACCEPTED`; `reset()` zera tudo; sem posição no snapshot.
3. Teste de sanitização do `toText()` (3.2).
4. Fonte do sistema a 130%: nada cortado; rodapé alcançável com uma mão. Contraste ≥ 4,5:1 texto, ≥ 3:1 componente, claro e escuro.
5. Print possível na tela (sem `FLAG_SECURE`) **se** a TÊMIS aceitar; "Copiar" funciona de qualquer forma.
6. Resta uma só tela de diagnóstico (`ServerDialog` removido; o diagnóstico da S-017.3 absorvido); a S-037 fica cumprida (aceitos, falhas e hora do último aceito visíveis).

---

## 4. E3 (S-032): erro do mapa e `StatusStrip`

### 4.1 O que existe [VERIFICADO em `origin/main`]
`TrainsMap.kt` chama `m.setStyle(Style.Builder().fromUri(STYLE_URL)) { … }` sem listener de falha e sem tempo limite; enquanto `style` for `null`, o quadro fica vazio. `TrainsState` já tem `networkError`, `link`, `nowMs`, `lastUpdateMs`, `reconnectAttempt`. `TrainsScreen` tem `showMap` (`rememberSaveable`) e `NetworkError`/`RefreshIndicator`.

### 4.2 Comportamento
- **Falha do estilo:** registrar `mapView.addOnDidFailLoadingMapListener` (MapLibre) e um `LaunchedEffect` com `delay(8_000)` enquanto `style == null`. O que vier primeiro marca `mapFailed = true`. Se o estilo carregar depois, `mapFailed` volta a `false` (sem reinício forçado).
- **Estado de erro do mapa** (no lugar do quadro vazio): fundo `surface`, ícone, título `trains_map_offline_title`, texto `trains_map_offline_message`, botão primário `trains_map_offline_action` ("Ver lista", chama `showMap = false` por callback `onMapUnavailable`) e secundário "Tentar agora" (recarrega o estilo). **Limite de 1 clique por 3 s** no "Tentar agora" (sem rajada de requisições; [aprovado na S-032]).
- **`StatusStrip`** (faixa de 40 dp, novo componente em `core/designsystem`, fundo `surfaceRaised`, borda `outline` 1,5 dp, glifo + texto em `text`): aparece quando `link` não está ao vivo ou `now - lastUpdateMs` passou do limite de "defasado" (constante nomeada, **[PRESSUPOSTO] 10 s**; a ATENA/HEIMDALL confirmam). Texto `trains_status_strip_stale` ("Sem conexão. Posições de há N s."), ação `trains_status_strip_retry`. Some sozinha ao voltar o sinal. Reaproveita `reconnectAttempt` do estado; **sem novo polling**.
- A faixa é a mesma na lista e no mapa (acima do conteúdo, abaixo do cabeçalho).

### 4.3 Strings (já no pacote, seção 6: `trains_map_offline_*`, `trains_status_strip_*`, `trains_camera_*`); acrescentar `trains_map_offline_retry` = "Tentar agora".

### 4.4 Aceite E3
1. Sem rede (modo avião) com o app aberto: erro do mapa em ≤ 8 s e a lista abre por "Ver lista"; nada de quadro vazio.
2. "Tentar agora" ignora cliques dentro de 3 s (teste de unidade da regra de limite, relógio injetado).
3. `StatusStrip` aparece e some conforme o estado; lógica pura testável (`stripState(state)`), sem tick novo.
4. **Validar o limite de 8 s no 4G real** (ASUS): se o estilo da OpenFreeMap leva > 8 s em 4G lento, reportar antes de fechar (risco de erro falso, MÍMIR seção 2). [DESCONHECIDO] sem medição hoje.
5. TalkBack lê título, texto e botões com rótulo e papel corretos.

---

## 5. E2 (S-029): pílulas, marcador e anel — Bloco 2

### 5.1 `StatusPill` / `StatusBadge` (`Panels.kt`, `StatusBadge.kt`)
- Fundo: `surfaceRaised` (ou `glass` sobre o mapa); **texto sempre em `MalhaVivaTheme.colors.text`**; glifo e borda de 1,5 dp na cor do estado. Remove a tinta `PILL_TINT` do texto (hoje o texto usa a cor do estado, que dá < 4,5:1 no claro para alguns estados).
- Aceite: texto ≥ 4,5:1 em **todos os 5 estados, claro e escuro**, sobre `surface` e `surfaceRaised`; glifo/borda ≥ 3:1 sobre o fundo real da pílula (o teste usa os pares da seção 2.3).

### 5.2 `TrainMarker`
- Marcador do trem no mapa: círculo de 32 dp (hoje `CircleLayer("mv-train-dots")` em `TrainsMapLayers.kt`); borda `surface` de 2 dp + glifo do estado (não só cor). **Medir fps antes e depois** no ASUS A001D com `fps-mapa.ps1` (`C:\dev\mv-ferramentas-locais\`), no mesmo trecho denso (Campo Grande) e num vazio. **Critério de parada [PRESSUPOSTO]:** se o fps médio no trecho denso cair mais de 10% sobre a linha de base do mesmo dia, parar e reportar à ATENA; o marcador volta ao tamanho anterior. Linha de base atual no ASUS (ESTADO.md): mapa 22 a 30 fps no denso, 37 a 46 no vazio.

### 5.3 `SharingRing`
- Anel de compartilhamento a 100% de opacidade (hoje atenuado), 190 dp; pulso parado com movimento reduzido (já existe, manter). Cor `live` com contorno `surface` de 2 dp.

### 5.4 Aceite E2
1. `ContrastTest` cobre pílula (5 estados × 2 temas × 2 fundos).
2. Antes/depois de fps registrado em `docs/testes/` (HEIMDALL) ou no PR, com as duas medições.
3. Captura claro/escuro das telas Trens e Viagem mostra os 5 estados distinguíveis sem cor.

---

## 6. Fora do escopo desta onda (não fazer)
E4, E5, E6, E7, E9, E10, E11; contador de pontos pelo corte de 300 m; mudanças em backend, `oracle-*`, iOS, Gist/segredos; vídeo/Hyperframes (stand by); merge na `main` (só com ordem do Luciano).

## 7. O que não está validado
- [DESCONHECIDO] Nada desta onda foi visto em aparelho nesta sessão: captura bloqueada ou não (E8), tempo do estilo em 4G (E3), fps (E2), `ColorScheme` completo no BOM `2026.11.01` (E1).
- [PRESSUPOSTO] limites de 60 s, 15 s, 10 s, 10% de fps; a ATENA/HEIMDALL decidem.
- [CÁLCULO] Os contrastes vêm do cálculo WCAG da ÍRIS sobre os hex da seção 2; o teste do HEFESTO é a verificação.

## DECISÕES PENDENTES
1. **TÊMIS:** decidir o diagnóstico sem `FLAG_SECURE` e a substituição (e não sobreposição) no `AppRoot` (seção 3.3).
2. **ATENA:** registrar a aprovação da onda 1 com a fonte literal (seção 0), numerar o E8 (fundido na S-037) e confirmar que "Dantas" e "Luciano" são a mesma decisão.
3. **ATENA/Luciano:** linha "Diagnóstico" na Conta aparece no release? (seção 3.3)
4. **HEIMDALL:** confirmar os limites 60 s, 15 s e 10 s e a regra de parada de fps (10%).
5. **Luciano:** nível do modelo para a E1 (Bloco 3, `ColorScheme` inteiro).

## PRÓXIMO PASSO
ATENA registra a onda 1 como APROVADA em `docs/sprint.md`; HEFESTO começa pela E1 (PR próprio, sem `ios/`), depois E8, E3, E2; TÊMIS revisa cada PR; HEIMDALL mede fps (E2) e o limite de 8 s (E3).
