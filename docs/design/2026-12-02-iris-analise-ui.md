# ÍRIS: análise da interface e do visual do app (Android)

Data: 2026-12-02. Autora: ÍRIS (design). Base: `feat/mapa-3d-motion` (árvore atual) e, para a tela de diagnóstico, a branch `feat/s-017-observabilidade` (commit `3e0a5ae`), lida por `git show`, sem checkout.
Escopo: somente leitura. Nada foi alterado no código. Status deste documento: **proposta, não aprovada**. Nada aqui vai ao HEFESTO sem o aval descrito na seção 8.
Marcação: [FATO] visto no código ou em documento do repo; [CÁLCULO] medi com os tokens; [INFERÊNCIA] deduzido do código, **nunca visto em aparelho**.

## 1. Resumo (o que importa em 30 segundos)

1. **expo-glass-effect não se aplica.** O app é Kotlin + Jetpack Compose nativo. O módulo só tem implementação para iOS 26+; no Android ele renderiza uma `View` comum. Mesmo em Expo, não daria vidro no Android. O equivalente Android é uma superfície translúcida (e, onde couber, blur), e o blur tem limites sérios aqui (seção 2).
2. **Vidro de verdade (blur) não é viável no mapa** e não vale o custo no aparelho-alvo: o celular de teste é Android 8.1 (API 27, Snapdragon 625) e o `RenderEffect` só existe a partir do Android 12 (API 31). Além disso, o mapa é um `SurfaceView` com um `TextureView` do Filament por cima; o Compose não consegue borrar o que está em outra superfície. Recomendo **"vidro leve" = superfície sólida a ~92% + borda + sombra**, sem blur no mapa. Blur só como acabamento opcional em API 31+, fora do mapa.
3. **Hyperframe: não tenho ferramenta nem skill com esse nome nesta sessão** (busquei). Não sei com segurança o que é e não vou descrever. Segui sem ela.
4. **O maior problema de legibilidade ao sol não é o contraste dos tokens (bom), é o que o tema do Material deixa no padrão:** várias cores (contêiner dos chips selecionados, barra de navegação, diálogos, borda dos botões) caem no roxo padrão do Material 3, fora da paleta Floresta Profunda, e com contraste de borda quase nulo contra o fundo (1,1:1 a 1,2:1).
5. **Quatro problemas de uso real mais graves:** (a) o controle mais usado (sentido do trem) fica no topo da tela, longe do polegar; (b) se o estilo do mapa não carrega (4G ruim), a tela fica vazia sem aviso nem "tentar de novo"; (c) a tela de diagnóstico da S-017 é um `AlertDialog` que, pelo código, **bloqueia captura de tela** quando aberto sobre Login ou Conta e não rola, então o testador não consegue mandar um print; (d) o texto de consentimento no app diz "apagadas em até 24 horas" enquanto o beta usa 7 dias (D-028).

## 2. Stack, expo-glass-effect e Hyperframe (verificação)

### 2.1 Stack [FATO]
- Kotlin 2.4.21, Compose BOM 2026.11.01, Material 3, MapLibre 13.7.1, Filament 1.80.0 (`android/gradle/libs.versions.toml`). Nenhuma dependência de Expo, React Native, Node ou Metro. `CLAUDE.md` e `docs/ESTADO.md` já registram "Expo: [A PREENCHER] onde entra, pois o app é nativo".
- `minSdk = 26`, `targetSdk = 37` (`android/app/build.gradle.kts:117-118`). Aparelho de teste real: ASUS_A001D, Android 8.1, 3 GB de RAM, 47 MB livres (`docs/ESTADO.md`).
- iOS é SwiftUI nativo, também sem Expo.

### 2.2 expo-glass-effect
- [FATO] Documentação oficial: o pacote "só suporta iOS 26+"; o módulo declara só a plataforma `apple`, e `GlassView` fora do iOS é uma `View` simples (confirmado na doc do Expo via Context7).
- Conclusão: **não se aplica ao Android e só poderia entrar no iOS se o app virasse (ou embutisse) React Native, o que contradiz a arquitetura.** O equivalente nativo no iOS seria `glassEffect` do SwiftUI (iOS 26+), fora do escopo desta análise (o pedido é Android).
- Se o Luciano quer o *visual* de vidro em todo o app, a rota Android é a da seção 6. Se quer a regra "app inteiro igual nos dois sistemas", a rota é um token de superfície `glass` com implementação nativa em cada plataforma (Compose aqui, SwiftUI depois).

### 2.3 Equivalente em Compose: o que dá e o que não dá
| Opção | Funciona em | Custo | Veredito |
|---|---|---|---|
| `Modifier.blur()` / `RenderEffect` | API 31+ (Android 12). Abaixo disso, é ignorado | GPU extra por quadro; num Adreno 506 é caro | Só acabamento opcional |
| Blur do fundo atrás de um painel (tipo biblioteca "Haze") | Só enxerga conteúdo Compose; **não amostra `SurfaceView`/`TextureView`** (mapa e Filament) | Alto | **Inviável sobre o mapa** |
| Superfície translúcida sólida (`surface` a 90–96%) + borda de 1 dp + sombra | Todas as versões | Quase zero | **Recomendado** |
| Vidro fosco "pintado" (gradiente sutil + ruído) | Todas | Baixo | Opcional, só para identidade |
- [CÁLCULO] Translucidez reduz contraste: texto `#0E1A15` sobre `surface` é 16,0:1; sobre `surface` a 90% sobre um mapa claro e movimentado cai, no pior caso, para ~9:1 (ainda bom). Abaixo de ~85% o texto passa a depender do que está no mapa. Por isso o piso proposto é **90%**.
- Acessibilidade: o Android não tem "reduzir transparência" como o iOS. Proponho um interruptor próprio "Alto contraste" (Conta) que torna `glass` opaco 100% e engrossa bordas, além de respeitar texto grande do sistema.

### 2.4 Hyperframe
- [FATO] Não há ferramenta, skill ou servidor MCP chamado Hyperframe nesta sessão. Busquei por ferramentas diferidas e pela lista de skills.
- Não afirmo o que é. **Pergunta ao Luciano** (seção 9): é um link, um produto ou um arquivo que ele tem em mente? Se for ferramenta de vídeo/animação, só ajudaria em protótipo de motion ou em material de divulgação, não no código do app. Segui sem ela, usando o código e os tokens (`contracts/brand-tokens.json`) como fonte.

## 3. O que existe hoje (inventário curto)

- **Tokens** (`contracts/brand-tokens.json` → `MalhaVivaColors.kt`): paleta Floresta Profunda, claro e escuro seguindo o sistema. Status em 5 estados, sempre com **cor + glifo + texto** (`StatusBadge`, `StatusPill`): ponto forte, deve ser preservado. Escala tipográfica Space Grotesk (marca) + Inter (UI) com números tabulares. Espaçamento 4–32. Raios 8/12/16.
- **Componentes novos** (`Panels.kt`: `StatusPill`, `TrainCard`, `StationBoard`, `MapInfoSheet`, `SharingRing`, `BigNumber`): prontos e **ainda sem uso em nenhuma tela** (etapa 6 pendente, `docs/ESTADO.md`).
- **Telas**: `TrainsScreen` (mapa ou lista, com `FilterChip` padrão do Material), `TrackingScreen` (viagem), `AuthScreen` e subfluxos (conta, privacidade), `ServerDialog` (menu oculto).
- **Navegação**: `NavigationBar` com 3 abas (Trens, Viagem, Conta) sem ícones (`AppRoot.kt:89-98`).

## 4. Achados priorizados

Legenda de esforço: P = pequeno (até 0,5 dia), M = médio (0,5 a 2 dias), G = grande (mais de 2 dias). Gravidade: **A** alta, **M** média, **B** baixa.

### A: bloqueiam o uso real

**A1. Tema do Material incompleto: cores caem no roxo padrão** · esforço P · gravidade A
- Evidência [FATO]: `toColorScheme` define só `primary`, `onPrimary`, `secondary`, `background`, `onBackground`, `surface`, `onSurface`, `onSurfaceVariant` e `error` (`MalhaVivaTheme.kt:51-76`). Ficam nos valores padrão do Material 3: `secondaryContainer` (chip selecionado, indicador da barra de abas), `surfaceContainer`/`surfaceContainerHigh` (barra de navegação e **diálogos**), `outline` (borda do `OutlinedButton`), `errorContainer`/`onErrorContainer` (faixa "trem parado", `TrainsScreen.kt:143-153`).
- Efeito [CÁLCULO, valores padrão do M3 que conheço, conferir no aparelho]: chip selecionado `#E8DEF8` (lavanda) contra o fundo `#EEF4F0` = **1,16:1**; no escuro, diálogo `#2B2930` contra `#0F392D` = 1,12:1. O estado "selecionado" fica quase invisível ao sol e destoa da marca.
- Correção: completar o `ColorScheme` com tokens novos (seção 5). Nenhuma cor nova fora de `brand-tokens.json`; a CI de cores atual cobre.

**A2. Mapa sem estado de erro: estilo não carrega = quadro vazio** · esforço M · gravidade A
- Evidência [FATO]: `TrainsMap.kt:67` só trata o sucesso de `setStyle`. Não há `OnDidFailLoadingMap` nem tempo limite (busca por `FailLoading` não acha nada). Com o OpenFreeMap sem SLA (`docs/planos/MAPA-3D-E-REPAGINACAO.md`) e 4G instável, o usuário vê só os dois chips sobre um quadro em branco. [INFERÊNCIA] o `map`/`style` nunca viram não-nulos e nada é desenhado, nem a linha e os trens que o plano promete manter visíveis.
- Correção: (1) fundo `surface` sempre atrás do mapa; (2) após 8 s sem estilo, faixa "Mapa sem conexão. Mostrando a lista." com botão **Tentar de novo** e troca automática para a visão em lista; (3) a lista não depende de tiles.

**A3. Controles de sentido e de visão no topo da tela** · esforço M · gravidade A
- Evidência [FATO]: `ViewToggle` e `DirectionChips` ficam acima do mapa (`TrainsScreen.kt:101-104`, `TrainsHeader.kt:36-67`), depois de `LineHeader`. São os controles mais usados, em celular de uma mão, em pé no trem.
- Correção: mover **sentido** para a faixa inferior, junto do painel do mapa, ao alcance do polegar; manter o topo só para título e estado (spec 7.2).

**A4. Diagnóstico da S-017 não é capturável nem rolável** · esforço M · gravidade A (bloqueia o suporte ao testador)
- Evidência [FATO] (`ServerDialog.kt` na branch `feat/s-017-observabilidade`): é um `AlertDialog` com `Column` sem rolagem, quatro linhas de texto, um campo e, no `dismissButton`, **uma `Column` com três `TextButton`** empilhados. Textos fixos no código, fora do `strings.xml`.
- [INFERÊNCIA]: (a) `AuthContent` aplica `SecureScreen` (FLAG_SECURE) em Login/Conta; o `AlertDialog` do Compose herda a flag por padrão, então **a captura de tela do diagnóstico é bloqueada** onde ele abre; (b) com fonte grande (1,3x) ou teclado aberto, o campo e os botões podem ficar cortados, porque o texto do `AlertDialog` não rola; (c) a entrada é "pressionar e segurar o título", sem pista visual.
- Compilada, nunca vista em aparelho: **tratar como não validada**.
- Correção: tela cheia de diagnóstico com rolagem, botão **Copiar diagnóstico** (texto sanitizado, sem token e sem coordenada) e **Compartilhar**, estados com glifo (spec 7.5).

**A5. Texto de consentimento diverge da decisão do beta** · esforço P (texto) · gravidade A (conformidade, decisão não é minha)
- Evidência [FATO]: `tracking_disclosure_delete` diz "As posições brutas são apagadas em até 24 horas" (`feature/tracking/src/main/res/values/strings.xml`), enquanto a D-028 e o termo dos testadores dizem **7 dias** (`docs/decisoes.md`, `TERMO-CONSENTIMENTO-TESTADORES.md:17`).
- Não altero o texto. **Precisa de TÊMIS/ATENA** decidir o texto exato do beta. O redesenho da tela (7.4) deixa o prazo como valor vindo de uma única string.

### M: prejudicam, mas há contorno

**M1. Pílulas de status abaixo de 4,5:1 no modo claro** · esforço P · gravidade M
- [CÁLCULO] Texto 13 sp na cor do estado sobre o fundo tingido a 12%: `interrupted` **4,2:1**, `noSignal` **4,3:1** (claro); `noSignal` 4,2:1 e `lowConfidence` 4,4:1 (escuro). Sobre a superfície lisa todos passam (≥5,0:1).
- Correção: texto da pílula em `text` (alto contraste) e só o glifo/borda na cor do estado; ou escurecer `interrupted`/`noSignal` no claro (valores na seção 5).

**M2. Chip "Visão geral/Seguir trem" sem fundo sobre o mapa** · esforço P · gravidade M
- Evidência [FATO]: `CameraToggle` usa `FilterChip` padrão (`TrainsMap.kt:160-176`); `docs/ESTADO.md` já lista "chip sem fundo por cima do nome da estação". O chip não selecionado é transparente.
- Correção: contêiner `glass` + borda (spec 7.3).

**M3. Linha da lista com altura fixa de 48 dp** · esforço M · gravidade M
- Evidência [FATO]: `TimelineRow` usa `.height(48.dp)` com nome (24 dp de linha) e detalhe de lotação (18 dp) (`Components.kt:167`), e o `TrainOnLine` posiciona marcadores por essa altura (`TrainsScreen.kt:50, 207`).
- [CÁLCULO] Com fonte do sistema em 130%: 24×1,3 + 18×1,3 ≈ 54 dp > 48 dp. [INFERÊNCIA] texto cortado ou sobreposto, e marcadores desalinhados.
- Correção: altura mínima 48 dp que cresce com a fonte e marcadores posicionados pela medida real (a linha vira `Layout` ou usa `onSizeChanged`); ou limitar `fontScale` no componente a 1,3 e testar (decisão de ATENA).

**M4. Sem aviso de "sem conexão" no mapa e na viagem** · esforço M · gravidade M
- Evidência [FATO]: no modo mapa só há `RefreshIndicator` pequeno em cinza (`TrainsHeader.kt:29-33`); o alerta de "trem parado entre estações" só existe na lista (`TrainsScreen.kt:142-154`). Na viagem, a fila de reenvio aparece como texto corrido em `TripDiagnosticsPanel` (`TrackingExtras.kt:40-57`).
- Correção: barra de estado única, global, com glifo (spec 7.6), usada em Trens e Viagem.

**M5. Consentimento de localização em dois lugares, sem atalho** · esforço M · gravidade M
- Evidência [FATO]: se falta o consentimento da conta, a tela diz "ative em Conta, Privacidade" e oferece só "Entendi" (`TrackingScreen.kt:198-214`). O usuário precisa achar o caminho sozinho.
- Correção: botão **Abrir Privacidade** que troca de aba e abre o subfluxo (spec 7.4).

**M6. Divulgação em bloco de texto, botões com pesos diferentes** · esforço M · gravidade M
- Evidência [FATO]: cinco parágrafos em `bodyLarge` (`TrackingScreen.kt:231-237`); "Aceitar e continuar" tem 56 dp de largura total, "Agora não" é `OutlinedButton` de tamanho padrão (`TrackingScreen.kt:238-244`). Recusar fica menos fácil que aceitar.
- Correção: 3 blocos escaneáveis com ícone, recusa com o mesmo peso (spec 7.4). Conteúdo jurídico continua o de TÊMIS.

**M7. Barra de abas sem ícones** · esforço P · gravidade M
- Evidência [FATO]: `icon = {}` (`AppRoot.kt:94`). A barra reserva o espaço do ícone vazio e o indicador do M3 aparece como pílula vazia.
- Correção: ícones simples (trem, ponto de viagem, pessoa) com rótulo sempre visível; alvo 48 dp já garantido pelo componente.

**M8. Barras do sistema e tema de janela** · esforço P · gravidade M (verificar em aparelho)
- Evidência [FATO]: nenhum `enableEdgeToEdge` nem controle de `isAppearanceLightStatusBars` no código; o tema do manifesto é `Theme.Material.Light.NoActionBar` fixo (`AndroidManifest.xml`), mesmo com tema escuro do sistema.
- [INFERÊNCIA] (não vi em aparelho): clarão branco na abertura em modo escuro e ícones da barra de status com contraste errado no tema escuro. Confirmar no ASUS (8.1) e num aparelho Android 15+.

### B: refinamentos

- **B1. Estado de carregamento** só texto "Carregando a linha…" com `CircularProgressIndicator` de 16 dp. Trocar por esqueleto da linha (spec 7.6). Esforço P.
- **B2. `TrainMarker` 28 dp sem texto** fica pequeno ao sol; aumentar para 32 dp e usar borda de 2,5 dp. Esforço P.
- **B3. Borda dos cartões a 25% de `textMuted`** = 1,4:1 (claro) e 1,6:1 (escuro) [CÁLCULO]. Decorativa, mas some ao sol; subir para 40–45% e somar sombra. Esforço P.
- **B4. Anel de compartilhamento**: a borda viva a 50% de alpha dá 2,0:1 no claro [CÁLCULO]; é indicador de estado, deveria ter ≥3:1. Subir para 100% com 3 dp (e manter o pulso só com movimento permitido). Esforço P.
- **B5. `accent`/`live` no claro** estão em 4,5:1, no limite. Para texto, usar `accentText` (seção 5). Esforço P.
- **B6. Ordem de leitura e acessibilidade**: `clearAndSetSemantics` nos componentes de status está correto; falta `role = Role.Button` e `onClickLabel` nas linhas clicáveis da linha do tempo ("Escolher estação"). Esforço P.
- **B7. Háptico** nos eventos (aceito, recusado, chegada) está nos tokens (`haptics`) mas não foi encontrado uso nas telas lidas. Esforço M.
- **B8. Tela de login**: campos e botões padrão do Material; `StatusLine` usa `primary` para aviso e `error` para erro. Funcional; entra na repaginação da etapa 6. Esforço M.

## 5. Tokens propostos (alteram `contracts/brand-tokens.json` primeiro, depois Compose e SwiftUI)

Princípio: nada de cor fora do arquivo de tokens; tudo derivado da paleta aprovada.

**Cores adicionais (sugestão a validar com ATENA/Luciano)**
| Token | Claro | Escuro | Uso |
|---|---|---|---|
| `surfaceRaised` | `#FFFFFF` | `#14473A` | cartões e painéis sobre `surface` |
| `outline` | `#6F8A7D` | `#7E9A8D` | bordas de campos e botões (≥3:1 vs `surface`) |
| `outlineSoft` | `#B9CCC2` | `#2C5A4C` | divisores |
| `selected` | `#CFE5D8` | `#1E5A47` | chip/aba selecionado (substitui o lavanda) |
| `onSelected` | `#0B2B22` | `#F2F5F3` | texto sobre `selected` |
| `glass` (cor) | `surface` a 92% | `surface` a 90% | painéis sobre o mapa |
| `glassBorder` | `outline` a 60% | `outline` a 60% | borda do vidro leve |
| `accentText` | `#25693F` | `#48D467` | texto/ícone em cor de destaque (5,9:1 no claro) |
| `scrim` | `#0B2B22` a 40% | `#000000` a 55% | fundo de diálogo |
- Ajustes de existentes: `textMuted` claro de `#4F6A5F` para `#3F584D` (6,9:1) para uso ao sol [CÁLCULO]; `noSignal` claro de `#5F6B66` para `#56625D` (5,7:1 sobre `surface`). `interrupted` claro mantém `#C62828`; a pílula passa a usar texto `text` (M1).
- `ColorScheme`: mapear `secondaryContainer=selected`, `onSecondaryContainer=onSelected`, `surfaceContainer*=surfaceRaised`, `outline`, `outlineVariant=outlineSoft`, `errorContainer` e `onErrorContainer` derivados de `interrupted`, `scrim`.

**Modo "Alto contraste" (opcional, em Conta)**: `glass` vira 100% opaco, bordas 2 dp, `textMuted` vira `text`, pílulas sem tinta.

**Tipografia** (manter a escala; acrescentar):
| Token | Tamanho/linha | Uso |
|---|---|---|
| `minutesDisplay` | 34/38, Space Grotesk Bold, `tnum` | minutos grandes (ETA) legíveis a 1 m |
| `caption` mínimo | 13/18 (já existe) | nunca abaixo de 13 sp |
- Teto de `fontScale` nos componentes de linha: 1,3 (decisão de ATENA); acima disso, layout empilhado.

**Espaçamento, forma e movimento**
- `space`: manter 4/8/12/16/24/32; acrescentar **48** (já está nos tokens, falta no código) para respiros de painel.
- `touchTargetMin`: Android 48 (já no token). **Alvos primários da viagem (aceitar, parar, estou nesta estação): 56 dp de altura, largura total** (já é o `CheckInButton`). Distância mínima entre alvos adjacentes: 8 dp.
- Raios: `glassPanel` 16 (igual `sheet`); pílula 999.
- `elevation`: 0 (sem vidro), 2 dp (cartão), 6 dp (painel sobre mapa). Sombra substitui o blur como pista de profundidade.
- Movimento: manter `enterMs 200`, `exitMs 150`; troca de visão mapa↔lista com fade de 150 ms; respeitar `ANIMATOR_DURATION_SCALE = 0` como hoje (`TrainsMap.kt:237`) e esse mesmo critério para o pulso do anel.

## 6. Vidro no app: recomendação concreta

1. **Não adotar blur no mapa.** Motivos: aparelho-alvo API 27 (sem `RenderEffect`), `SurfaceView` + `TextureView` não são amostráveis, custo de GPU num Adreno 506 que já anda a 22 a 30 fps no trecho denso (`docs/ESTADO.md`), e perda de contraste ao sol.
2. **Adotar "vidro leve" nas superfícies sobre o mapa:** painel inferior, chip da câmera, faixa de estado. Fórmula: `glass` (superfície a 90–92%) + borda `glassBorder` 1 dp + sombra 6 dp + raio 16. Visualmente parece "vidro fosco" sem custo.
3. **Blur real só como acabamento em API 31+**, fora do mapa (ex.: fundo de diálogo, barra de abas sobre listas rolando), atrás de uma verificação de versão, do modo de economia de bateria e do interruptor "Alto contraste". Fica para depois da validação em campo; não é necessário para a v0.1.9.
4. **Paridade iOS:** o mesmo token `glass` vira `glassEffect` nativo do SwiftUI (iOS 26+) com fallback translúcido; decisão e implementação ficam para a etapa 8 do plano, com macOS.
5. **Teste obrigatório antes de aprovar:** captura no ASUS A001D com sol direto simulado (brilho máximo) comparando `glass` a 90% × 100%.

## 7. Specs implementáveis

Unidades em dp/sp. Todo texto vem de `strings.xml`. Estados de cada componente: normal, pressionado, desabilitado, erro, carregando, offline.

### 7.1 Conjunto de controles de polegar (`ThumbBar`)
- Faixa inferior fixa acima da barra de abas, altura 56 dp + 8 dp de margem, largura total com 16 dp laterais.
- Conteúdo: segmentado de 2 opções ("Para Santa Cruz" / "Para Central"), cada uma 48 dp de altura mínima, largura igual; selecionado usa `selected` + `onSelected` + borda `outline`; não selecionado usa `glass`. Ao lado, botão-ícone 48×48 "Seguir trem / Visão geral" (alterna; rótulo de acessibilidade muda com o estado).
- Substitui `DirectionChips` e o `CameraToggle` flutuante.
- `Lista | Mapa` passa para o canto superior direito como segmentado de 48 dp de altura (uso menos frequente).

### 7.2 Cabeçalho da tela Trens (`LineHeader` compacto)
- Altura 72 dp: nome da linha (titleLarge, 1 linha) + `StatusPill` na mesma linha; abaixo, sentido (bodyLarge, `textMuted`) e "Atualizado há N s" (labelMedium). Sem `FilterChip`s aqui.
- Pílula: glifo 12 dp + texto em `text` (cor do estado só no glifo e na borda de 1,5 dp), fundo `glass`.

### 7.3 Painel inferior do mapa (`MapInfoSheet` em uso)
- Posição: acima do `ThumbBar`, margem 16 dp, raio 16, `glass`, borda 1 dp, sombra 6 dp, altura mínima 96 dp, máxima 40% da tela.
- Conteúdo: título do trem (titleMedium) + pílula; próxima estação (bodyLarge) e **minutos em `minutesDisplay`**; até 3 fatos (rótulo caixa-alta 13 sp, valor bodyMedium), como já está em `Panels.kt`.
- Estado sem trem: "Nenhum trem agora neste sentido" com ícone de linha pontilhada; mesmo painel, sem minutos.
- Estado sem sinal: pílula `NoSignal` + "Última posição há N min (estimada)"; minutos escondidos.

### 7.4 Compartilhar viagem: divulgação e consentimento
Tela de passos, rolável, com o botão primário fixo no rodapé (dentro do alcance do polegar):
1. **Título**: "Antes de compartilhar sua localização" (titleLarge).
2. **Três blocos** (ícone 24 dp + título bodyLarge SemiBold + 1 frase bodySmall): "Só durante a viagem, com notificação sempre visível"; "Anônimo: não fica ligado à sua conta"; "Começo e fim cortados (~300 m) para proteger casa e trabalho". O bloco de prazo ("apagado em N dias") vem de uma string única, **a definir por TÊMIS (A5)**.
3. **Link** "Ver política completa" (alvo 48 dp).
4. **Botões**: "Aceitar e continuar" (primário, 56 dp, largura total) e "Agora não" (secundário contornado, 56 dp, largura total, 8 dp de distância). **Mesmo tamanho**, nada pré-marcado.
5. `NeedsConsent`: no lugar do "Entendi", botão primário **Abrir Privacidade** (troca para a aba Conta e abre o subfluxo) e secundário "Agora não".
6. Depois do aceite: tela de "Preparando" com `RefreshIndicator`, e a permissão do sistema só então (comportamento atual, mantido).
7. Viagem ativa: **`SharingRing`** no centro (190 dp), botão **Parar** 56 dp largura total abaixo, faixa de estado (7.6). Fatos do diagnóstico em linha única, tocável para expandir.

### 7.5 Tela de diagnóstico (substitui o `AlertDialog` da S-017.3)
- Tela cheia, rolável, com `TopAppBar` "Diagnóstico" e botão voltar. Entrada: mesma pressão longa de hoje **mais** uma linha "Diagnóstico" no fim da Conta (decisão do Luciano, pois no release o menu fica oculto de propósito; ver `docs/runbook.md` seção 9).
- Seções (cartões `surfaceRaised`): **Versão** (nome e código), **Servidor** (URL, origem), **Saúde** (`StatusPill`: "OK 200" `OnTime` ou "Sem resposta" `NoSignal`, com horário), **Viagem** (último ponto bom, precisão, fila de reenvio, com `liveRegion` polite), **Aparelho** (Android, modelo, bateria/economia ativa, se a localização em segundo plano está concedida).
- Ações no rodapé fixo: **Testar agora** (primário, 56 dp), **Copiar diagnóstico**, **Compartilhar**. O texto copiado é sanitizado: sem token, sem coordenadas, sem identificador de conta; só o que a S-017.1/.2 já registra.
- Campo "Endereço da API" fica numa seção "Avançado", recolhida por padrão, com validação inline e botões "Salvar" e "Restaurar padrão" (hoje empilhados no `dismissButton`).
- Captura de tela: como a tela aparece sobre fluxos com `FLAG_SECURE`, **não herdar a flag** nesta tela (decisão de segurança: TÊMIS). Se TÊMIS não aceitar, "Copiar diagnóstico" é o único meio e é obrigatório.
- Tudo em `strings.xml`.

### 7.6 Faixa de estado e estados vazios (`StatusStrip`)
- Altura 40 dp (cresce com a fonte), fundo `glass`, glifo 16 dp + texto labelMedium + ação opcional ("Tentar agora", alvo 48 dp).
- Estados: **Conectando** (progresso indeterminado discreto), **Ao vivo** (some após 3 s), **Sem conexão, tentando de novo** (glifo `NoSignal`; mostra "Posições de há N s"), **Mapa sem conexão** (ação "Ver lista"), **Trem parado entre estações** (glifo `Delayed`, `liveRegion` polite; vale no mapa também, não só na lista), **Fila de reenvio com N lotes** (na Viagem).
- Esqueleto de carregamento da linha: 6 linhas de 48 dp com barra cinza `outlineSoft`, sem animação se o movimento estiver reduzido.

### 7.7 Barra de abas
- 3 itens com ícone 24 dp + rótulo sempre visível, altura 64 dp, indicador `selected`. Item "Viagem" mostra um ponto vivo (`live`) com contorno quando o compartilhamento está ativo.

## 8. O que precisa de aprovação antes do HEFESTO

| Item | Quem aprova | Observação |
|---|---|---|
| Tokens novos e ajustes de `textMuted`/`noSignal` em `contracts/brand-tokens.json` | **Luciano** (identidade) e **ATENA** (contrato e CI de cores) | Contratos mandam: o JSON muda antes do código |
| Vidro leve em vez de blur; blur só em API 31+ | **Luciano** (visual) | Evita prometer o que o aparelho de teste não entrega |
| Reorganização da tela Trens (sentido embaixo, painel do mapa) | **Luciano** e **MÍMIR** (produto) | Mexe no fluxo principal |
| Texto de consentimento e prazo (24 h × 7 dias) | **TÊMIS** (jurídico/LGPD) e **ATENA** | A5; sem isso 7.4 não vai ao código |
| Diagnóstico sem `FLAG_SECURE` e botão "Copiar diagnóstico" | **TÊMIS** e **ATENA** | Segurança e conteúdo sanitizado |
| Linha de diagnóstico visível na Conta no release | **Luciano** | Hoje oculta de propósito |
| Teto de `fontScale` 1,3 nos componentes de linha | **ATENA** | |
| Ícones das abas e ícones dos blocos de consentimento | **Luciano** (estilo) | Sugiro conjunto de linha 2 dp |
| Implementação | **HEFESTO**, só depois de APROVADO; Bloco 2 (Sonnet) para A1, M1–M3, M7, B1–B6 e 7.1–7.3, 7.6, 7.7; Bloco 3 (Opus, aciona a trava) para A4/7.5 e o consentimento 7.4, pelo cruzamento com privacidade e `FLAG_SECURE` | Respeitar a trava de nível do `CLAUDE.md` |

Ordem sugerida (não toca em rastreamento nem backend, mas **não entra no APK 0.1.8 congelado, D-037**: a UI nova vai em build separado, conforme o plano do MÍMIR): A1, M1, M2, M7, A2 e M4 (faixa de estado). Depois A3 e 7.3 (mapa). Depois 7.4 e 7.5 (com TÊMIS). A1 e a reorganização de A3 são Bloco 3 e dependem do "liberado" do Luciano.

## 9. DECISÕES PENDENTES

1. **Luciano:** o que é "Hyperframe" (link, produto ou arquivo)? Não achei ferramenta nem skill com esse nome.
2. **Luciano:** aceitar "vidro leve" (translúcido + borda + sombra) no lugar de blur real, com blur opcional só em Android 12+ fora do mapa?
3. **Luciano:** aprovar a troca do roxo padrão por `selected` e demais tokens da seção 5 (e o modo "Alto contraste").
4. **Luciano/MÍMIR:** mover o seletor de sentido para a faixa inferior (7.1)?
5. **TÊMIS/ATENA:** texto e prazo do consentimento no app (24 h ou 7 dias no beta) antes de qualquer mudança na tela 7.4.
6. **TÊMIS:** a tela de diagnóstico pode abrir sem `FLAG_SECURE`? Se não, só "Copiar diagnóstico".
7. **Luciano:** diagnóstico visível na Conta do release, ou continua só por pressão longa?
8. **Luciano:** iOS entra na mesma rodada visual agora ou só na etapa 8?

## 10. PRÓXIMO PASSO

1. Luciano responde 1 a 4 e 7; ATENA e TÊMIS respondem 5 e 6.
2. Com as respostas, ÍRIS entrega a versão APROVÁVEL: `contracts/brand-tokens.json` proposto como diff (sem aplicar), imagens/wireframes de 7.1 a 7.7 e a lista de strings novas.
3. Antes de qualquer implementação, validar o que hoje é inferência em aparelho: tema escuro na abertura e barras do sistema (M8), tela de diagnóstico da S-017 (A4, nunca vista), fonte a 130% (M3) e mapa com estilo indisponível (A2), no ASUS A001D e em um Android 15+.
4. Só então o pacote vai ao HEFESTO, por etapa e por bloco de nível, com ATENA integrando e Luciano aprovando.

## 11. Limites desta análise
- Sem execução em aparelho nem captura de tela: todo contraste é [CÁLCULO] sobre os tokens; comportamento visual dos itens [INFERÊNCIA] precisa de confirmação.
- Valores padrão do Material 3 (roxos) são os que conheço da versão corrente; confirmar lendo o `ColorScheme` resolvido no emulador antes de corrigir.
- Não li a pasta `ios/`, o backend nem os contratos; o iOS só foi tratado no nível de recomendação.
- O diagnóstico da S-017.3 foi lido na branch `feat/s-017-observabilidade` e pode mudar até o merge.
