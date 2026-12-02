# ÍRIS: pacote aprovável para o MÍMIR (planejamento de implementação)

Data: 2026-12-02. Continua `docs/design/2026-12-02-iris-analise-ui.md` (achados A1 a B8, specs 7.1 a 7.7). Somente leitura no código; nada commitado.
Status: **aprovado pelo Luciano nos itens 2, 3, 4 e 6; consentimento (item 5) com pendência; ainda não está no HEFESTO.** Fluxo combinado: ÍRIS → MÍMIR (plano de implementação) → ATENA integra → HEFESTO executa.

## 1. Decisões do Luciano (02/12, 01:47Z) e o que muda

| # | Decisão | Efeito neste pacote |
|---|---|---|
| 1 | Hyperframe = https://github.com/heygen-com/hyperframes | Li o repositório (seção 8). É framework de **vídeo** (HTML → MP4). Serve para clipes de movimento, não para o código do app. Não instalei nada. |
| 2 | Aceita "vidro leve" no lugar de blur | Token `glass` sólido a 90–92% + borda + sombra. Sem blur no mapa. |
| 3 | Tokens novos aprovados | Diff na seção 3. Ainda passa por ATENA (contrato e CI de cores). |
| 4 | Mover o sentido para a faixa inferior | Spec `ThumbBar` na seção 5. Produto: MÍMIR confirma no plano. |
| 5 | Texto de consentimento: **24 h** | Registrado, **mas com conflito de fato** (seção 2). |
| 6 | Diagnóstico sem `FLAG_SECURE`: o Luciano disse "Sim", depois que o pacote passar pelo MÍMIR | Spec 5.6. Só vai ao código depois do plano do MÍMIR. **A TÊMIS ainda não decidiu** (segurança); o "Sim" é do Luciano, não dela. |
| 7, 8 | Sem resposta (diagnóstico visível na Conta do release; iOS agora ou etapa 8) | Mantido o padrão da análise: diagnóstico por pressão longa como hoje; iOS fica na etapa 8. Reabrir se o Luciano quiser outro caminho. |

## 2. Prazo do consentimento: RESOLVIDO em 02/12 (01:50Z): beta usa 7 dias

**Atualização:** o Luciano decidiu **7 dias** para o texto do beta (alinhado à D-028 e ao termo dos testadores). O "24 h" fica só para a versão pública futura. A string `tracking_disclosure_retention` passa a ser: "As posições brutas são apagadas em até 7 dias." (beta). A variante de 24 h entra só quando houver build público (recurso por variante). A divulgação 5.4 deixa de ter bloqueio de conteúdo; resta a revisão final do texto pela TÊMIS. O restante desta seção fica como registro do raciocínio.

(Registro) O Luciano havia decidido "24 h". Mas o beta **guarda a posição bruta por 7 dias** (D-028; `docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md:17` diz "7 dias"; a mitigação S-027 e o TTL de 168 h estão **previstos** para o backend do piloto; só valem depois de executados e verificados). Um texto no app dizendo 24 h seria **falso para o beta**, e consentimento LGPD exige que o texto bata com a prática.
Opções para a TÊMIS/ATENA (a escolha é deles, não minha):
- (a) texto "7 dias" no beta e "24 horas" na versão pública (a string vira recurso por variante de build); ou
- (b) antecipar o TTL de 24 h no backend (S-020) antes do reteste, e aí o texto 24 h fica verdadeiro.
Até lá, a spec trata o prazo como **uma única string** (`tracking_disclosure_retention`), valor pendente. A divulgação 5.4 não vai ao HEFESTO enquanto isso estiver aberto; o resto do pacote não depende dela.

## 3. Diff de tokens proposto (`contracts/brand-tokens.json`)

Aplicar primeiro no JSON (contratos mandam). O Compose é gerado dele. **O iOS está PAUSADO e o `CLAUDE.md` manda não alterá-lo: a E1 não pode mudar a saída do iOS** (critério de aceite da S-028). Se o gerador do SwiftUI lê o mesmo JSON, os tokens novos entram em chaves novas que o gerador iOS ignora, e a saída do iOS tem de ficar byte a byte igual (verificar por diff antes de integrar). Valores validados por cálculo de contraste (WCAG) sobre `surface`.

```diff
 "color": {
   "light": {
-    "textMuted": "#4F6A5F",
+    "textMuted": "#3F584D",
     "status": { ..., "noSignal": "#5F6B66", ... },
+    "surfaceRaised": "#FFFFFF",
+    "outline": "#6F8A7D",
+    "outlineSoft": "#B9CCC2",
+    "selected": "#CFE5D8",
+    "onSelected": "#0B2B22",
+    "accentText": "#25693F",
+    "glass": { "base": "surface", "alpha": 0.92 },
+    "glassBorder": { "base": "outline", "alpha": 0.6 },
+    "scrim": { "base": "#0B2B22", "alpha": 0.4 }
   },
   "dark": {
+    "surfaceRaised": "#14473A",
+    "outline": "#7E9A8D",
+    "outlineSoft": "#2C5A4C",
+    "selected": "#1E5A47",
+    "onSelected": "#F2F5F3",
+    "accentText": "#48D467",
+    "glass": { "base": "surface", "alpha": 0.90 },
+    "glassBorder": { "base": "outline", "alpha": 0.6 },
+    "scrim": { "base": "#000000", "alpha": 0.55 }
   }
 },
+"elevation": { "card": 2, "panel": 6 },
+"contrastMode": { "glassAlpha": 1.0, "borderDp": 2, "mutedAsText": true }
```
- `noSignal` claro: `#5F6B66` → `#56625D` (5,7:1 sobre `surface`; a pílula agora usa texto `text`, então a tinta não derruba mais o contraste).
- Escala tipográfica: acrescentar `minutesDisplay: [34, 38]` (Space Grotesk Bold, `tnum`).

**Contrastes conferidos [CÁLCULO]:** `outline` 3,4:1 (claro) e 4,2:1 (escuro) sobre `surface`; `onSelected` sobre `selected` 11,5:1 e 7,3:1; `textMuted` novo 6,9:1 sobre `surface` e 7,7:1 sobre `surfaceRaised` claro; `textMuted` escuro sobre `surfaceRaised` 4,8:1; `accentText` claro 5,9:1.
**Atenção:** `selected` sozinho contra `surface` dá só 1,2:1 (claro) e 1,6:1 (escuro). Por isso o estado selecionado **nunca é só cor**: sempre `selected` + borda `outline` de 1,5 dp + ícone de marca (✓) ou glifo. Isto é regra de componente, não opcional.

### Mapeamento no `ColorScheme` (Compose)
| Papel do Material 3 | Token |
|---|---|
| `secondaryContainer` / `onSecondaryContainer` | `selected` / `onSelected` |
| `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest` | `surfaceRaised` |
| `surfaceContainerLow`, `surfaceContainerLowest` | `surface` |
| `outline` / `outlineVariant` | `outline` / `outlineSoft` |
| `errorContainer` / `onErrorContainer` | `interrupted` a 12% sobre `surface` / `text` |
| `scrim` | `scrim` |
| `surfaceVariant` / `onSurfaceVariant` | `surface` / `textMuted` |
Critério de aceite: nenhum papel do `ColorScheme` fica no valor padrão do Material 3 (teste de unidade que compara com `lightColorScheme()`/`darkColorScheme()` padrão e falha se algum papel for igual ao padrão).

## 4. Ordem, dependências e nível (para o MÍMIR planejar)

Níveis conforme `CLAUDE.md`. "Ref." aponta para achado/spec da análise.

| Etapa | Conteúdo | Ref. | Nível | Depende de | Aceite |
|---|---|---|---|---|---|
| E1 | Tokens no JSON, geração Compose, `ColorScheme` completo, teste de papéis | A1, M1 (parte), B3–B5, seção 3 | **Bloco 3** (`ColorScheme` inteiro; exige "liberado" explícito do Luciano) | aprovação ATENA do contrato | CI de cores verde; captura claro/escuro sem roxo; **saída do iOS inalterada (S-028)** |
| E2 | `StatusPill`/`StatusBadge` com texto `text` e glifo na cor; `TrainMarker` 32 dp; `SharingRing` 100% | M1, B2, B4 | Bloco 2 | E1 | contraste ≥4,5:1 em todos os 5 estados e 2 temas |
| E3 | `StatusStrip` + estado de erro do mapa (fundo `surface`, tempo limite 8 s, "Ver lista", "Tentar agora") | A2, M4 | Bloco 2 | E1 | simulação sem rede: faixa aparece em ≤8 s e a lista abre |
| E4 | Barra de abas com ícones e ponto vivo | M7 | Bloco 2 | E1 | rótulo sempre visível, alvo ≥48 dp |
| E5 | `ThumbBar` (sentido, seguir/visão geral, Lista/Mapa) e cabeçalho compacto | A3, M2, 7.1, 7.2 | **Bloco 3** (refaz o fluxo da tela principal; exige "liberado" explícito do Luciano) | E1, E2, **confirmação do MÍMIR (fluxo)** | uma mão no ASUS: alcança tudo sem esticar o polegar |
| E6 | Painel inferior do mapa (`MapInfoSheet` em uso) e estados vazio/sem sinal | 7.3 | Bloco 2 | E5 | minutos legíveis a ~1 m; estados com glifo |
| E7 | Linha do tempo com altura que cresce com a fonte e teto de `fontScale` | M3 | Bloco 2 | E1 | fonte 130%: sem corte e marcadores alinhados |
| E8 | Tela de diagnóstico (substitui o `AlertDialog`), copiar/compartilhar, sem `FLAG_SECURE` | A4, 5.6 | **Bloco 3** (cruza segurança e privacidade) | S-017 mergeada; **TÊMIS ainda precisa decidir** (sem `FLAG_SECURE` e conteúdo sanitizado); o Luciano disse "Sim" ao tema, a TÊMIS não decidiu | print possível; texto copiado sem token/coordenada |
| E9 | Divulgação e consentimento (3 blocos, recusa igual, "Abrir Privacidade") | M5, M6, 5.4 | **Bloco 3** | prazo já definido (7 dias, seção 2); revisão final do texto pela TÊMIS | texto idêntico ao termo; botões do mesmo tamanho |
| E10 | Barras do sistema e tema de janela (verificar primeiro) | M8 | Bloco 2 | validação em aparelho | sem clarão branco no escuro; ícones legíveis |
| E11 | Háptico, esqueleto de carregamento, `role`/`onClickLabel`, refinamentos | B1, B6, B7, B8 | Bloco 2 | E1 | revisão de acessibilidade com TalkBack |
- **Nada disto entra no APK 0.1.8 congelado (D-037).** A UI nova vai em **build separado**, conforme o plano do MÍMIR. E1 a E4 e E10 não tocam rastreamento nem backend, mas isso não os coloca antes do reteste. E1 e E5 são Bloco 3 e dependem do "liberado" do Luciano; E8 e E9 não entram antes da S-017 e da decisão da seção 2.
- **Marcação de nível:** só começo por E1 com "liberado" explícito do Luciano e troca de modelo (`/model`) ou delegação a subagente do nível maior, nunca por conta própria.
- Validação em aparelho que hoje é inferência (M8, A4, M3, A2): antes de E10, E8, E7 e E3 respectivamente, no ASUS A001D e num Android 15+.

## 5. Wireframes descritos e medidas (referência para implementação)

Medidas em dp; coluna de referência 360 de largura. `▢` = alvo de toque, `░` = vidro leve.

### 5.1 Trens (mapa)
```
┌───────────────────────────────────┐ status bar (insets)
│ Ramal Santa Cruz      [● Ao vivo] │ 72 dp (cabeçalho compacto)
│ Para Santa Cruz · atualizado 3 s  │
│                    ┌─────┬─────┐  │ Lista | Mapa (48 dp, canto sup. direito)
│                    │Lista│Mapa✓│  │
│  ┌ StatusStrip (40) ─────────────┐│ aparece só se houver aviso
│  │▲ Sem conexão. Posições de 12 s││
│  └───────────────────────────────┘│
│              MAPA                 │ fundo surface sempre
│                                   │
│ ░░ MapInfoSheet (min 96, raio 16)░│ margem 16, sombra 6
│ ░ Trem para Santa Cruz  [● vivo] ░│
│ ░ Próxima: Bangu          12 min ░│ minutesDisplay 34/38
│ ░ VELOC. 48 km/h · LOTAÇÃO média ░│
│ ┌ThumbBar (56) ─────────────────┐ │
│ │▢ Para Santa Cruz✓ │▢ Para Central│ ▢ ⌖ │  segmentado + botão 48×48
│ └───────────────────────────────┘ │
│  Trens · Viagem · Conta  (64 dp)  │
└───────────────────────────────────┘
```
- Segmentado de sentido: cada metade ≥48 dp de altura, largura igual, selecionado = `selected` + borda `outline` 1,5 dp + ✓ 16 dp.
- Botão ⌖: 48×48, alterna "Seguir trem"/"Visão geral"; `contentDescription` muda com o estado.
- Distância mínima entre alvos adjacentes: 8 dp. Margens laterais 16.
- A pílula do cabeçalho: fundo `glass`, borda 1,5 dp na cor do estado, glifo 12 dp na cor do estado, **texto em `text`**.

### 5.2 Trens (lista)
Mesmo cabeçalho e `ThumbBar` (sem o botão ⌖). Linha da linha do tempo: altura mínima 48 dp que cresce com a fonte; nome (titleMedium) e minutos à direita (`TimeTextStyle`); detalhe de lotação (labelMedium) abaixo. Toque na linha: `role = Button`, `onClickLabel = "Escolher estação"`. Com `fontScale` > 1,3, a linha passa a empilhar nome e minutos.

### 5.3 Viagem
Estado desligado: título, texto curto, botão primário "Ativar compartilhamento" (56 dp, largura total, rodapé alto o bastante para o polegar). Estado ativo: `SharingRing` 190 dp no centro, `StatusStrip` abaixo, linha única de diagnóstico tocável para expandir, botão **Parar** 56 dp largura total.

### 5.4 Divulgação e consentimento (**não vai ao HEFESTO até a seção 2 fechar**)
Tela rolável, botão primário fixo no rodapé.
```
 Antes de compartilhar sua localização
 (ícone)  Só durante a viagem
          Com uma notificação sempre visível. Você para quando quiser.
 (ícone)  Anônimo
          Não fica ligado à sua conta.
 (ícone)  Começo e fim cortados
          Cerca de 300 m, para proteger casa e trabalho.
 {tracking_disclosure_retention}   ← uma string, valor pendente
 Ver política completa  (alvo 48)
 [ Aceitar e continuar ]  56, largura total
 [ Agora não ]            56, largura total, contornado, 8 dp abaixo
```
Sem opção pré-marcada. Recusa leva de volta ao app normal, sem insistir. Se faltar o consentimento da conta: botão primário "Abrir Privacidade" (troca de aba e abre o subfluxo) e secundário "Agora não".

### 5.5 Barra de abas
3 itens, ícone 24 + rótulo, altura 64, indicador `selected` com borda `outline`. "Viagem" ganha ponto `live` (8 dp, com contorno `surface`) com o compartilhamento ativo.

### 5.6 Diagnóstico (E8)
Tela cheia rolável, `TopAppBar` "Diagnóstico". Cartões `surfaceRaised`: **Versão**, **Servidor** (URL, origem), **Saúde** (pílula "OK 200" ou "Sem resposta", horário), **Viagem** (último ponto bom, precisão, fila; `liveRegion` polite), **Aparelho** (Android, modelo, economia de bateria, localização em segundo plano). Rodapé fixo: **Testar agora** (56 dp), **Copiar diagnóstico**, **Compartilhar**. "Endereço da API" numa seção "Avançado" recolhida, com validação inline. Esta tela **não herda `FLAG_SECURE`** (decisão do Luciano, condicionada ao plano do MÍMIR). O texto copiado: só versão, URL, origem, saúde, contadores e dados do aparelho; **nunca** token, coordenada ou identificador de conta.

## 6. Strings novas (rascunho em português; vão para `strings.xml` do módulo correspondente)

```xml
<!-- feature/trains -->
<string name="trains_map_offline_title">Mapa sem conexão</string>
<string name="trains_map_offline_message">Mostrando a lista. O mapa volta quando houver conexão.</string>
<string name="trains_map_offline_action">Ver lista</string>
<string name="trains_status_strip_stale">Sem conexão. Posições de há %1$d s.</string>
<string name="trains_status_strip_retry">Tentar agora</string>
<string name="trains_sheet_empty">Nenhum trem agora neste sentido</string>
<string name="trains_sheet_estimated">Última posição há %1$d min (estimada)</string>
<string name="trains_camera_follow_a11y">Seguir trem</string>
<string name="trains_camera_overview_a11y">Ver a linha toda</string>
<string name="trains_pick_station_a11y">Escolher estação</string>

<!-- feature/tracking -->
<string name="tracking_disclosure_block_trip_title">Só durante a viagem</string>
<string name="tracking_disclosure_block_trip_text">Com uma notificação sempre visível. Você para quando quiser.</string>
<string name="tracking_disclosure_block_anon_title">Anônimo</string>
<string name="tracking_disclosure_block_anon_text">Não fica ligado à sua conta.</string>
<string name="tracking_disclosure_block_trim_title">Começo e fim cortados</string>
<string name="tracking_disclosure_block_trim_text">Cerca de 300 m, para proteger casa e trabalho.</string>
<string name="tracking_disclosure_retention">As posições brutas são apagadas em até 7 dias.</string>
<!-- beta (D-028). Variante pública futura: "...em até 24 horas." -->

<string name="tracking_disclosure_policy_link">Ver política completa</string>
<string name="tracking_consent_open_privacy">Abrir Privacidade</string>
<string name="tracking_stopped_not_now">Agora não</string>

<!-- app -->
<string name="diag_title">Diagnóstico</string>
<string name="diag_section_version">Versão</string>
<string name="diag_section_server">Servidor</string>
<string name="diag_section_health">Saúde do servidor</string>
<string name="diag_section_trip">Viagem</string>
<string name="diag_section_device">Aparelho</string>
<string name="diag_section_advanced">Avançado</string>
<string name="diag_health_ok">OK (200) às %1$s</string>
<string name="diag_health_down">Sem resposta às %1$s</string>
<string name="diag_action_test">Testar agora</string>
<string name="diag_action_copy">Copiar diagnóstico</string>
<string name="diag_action_share">Compartilhar</string>
<string name="diag_copied">Diagnóstico copiado</string>
<string name="diag_entry_hint">Diagnóstico</string>
```
Textos de erro e `contentDescription` seguem o padrão atual: estado = glifo + texto, nunca só cor.

## 7. Critérios de aceite gerais (para o plano do MÍMIR)
1. Nenhuma cor fora de `brand-tokens.json`; CI de cores e teste de papéis do `ColorScheme` verdes.
2. Contraste ≥4,5:1 para texto e ≥3:1 para componentes e estados, nos dois temas e em `contrastMode`.
3. Alvos: 48 dp mínimo; 56 dp nos primários; 8 dp entre vizinhos.
4. Estado nunca só por cor (cor + glifo/ícone + texto), inclusive selecionado.
5. Fonte do sistema a 130% sem cortes; TalkBack lê cada componente com rótulo e papel corretos.
6. Movimento reduzido respeitado (como hoje), e pulso do anel parado.
7. Sem rede (4G caindo): faixa de estado em ≤8 s, lista funcional, nada de quadro vazio.
8. Verificação em aparelho no ASUS A001D (Android 8.1) e num Android 15+, com brilho máximo, antes de aprovar cada etapa visual. Esta etapa não foi feita ainda por falta de aparelho nesta sessão.

## 8. Hyperframes (item 1 do Luciano)

- [FATO] O repositório `heygen-com/hyperframes` (Apache-2.0, da HeyGen) é um framework de **vídeo**: "escreva HTML, renderize MP4". Tem CLI (`npx hyperframes init/preview/render`, exige Node 22.19+ e FFmpeg), skills para agentes (`npx skills add heygen-com/hyperframes`), plugin do Claude Code e app Studio com plano gratuito.
- **Onde ajuda o Malha Viva:** clipes curtos de movimento (o trem deslizando, o painel subindo, a faixa de estado) para o Luciano ver a intenção antes de gastar código, e vídeo de divulgação do teste. **Onde não ajuda:** não gera nem testa a interface do app em Compose.
- **STAND BY (Luciano, 02/12 01:50Z): não instalar nada e não produzir os clipes por enquanto.**
- **Não instalei nada.** Instalar traz pacotes de terceiros (npm) e skills que passam a orientar agentes; isso é decisão do Luciano. Se aprovar, o uso seria isolado (pasta fora do app, sem tocar no repositório do app), e eu entregaria 3 clipes: 5.1 (mapa com painel), 5.4 (consentimento) e 5.6 (diagnóstico). Pergunta para a próxima rodada: **instalo e produzo esses clipes?**

## 9. DECISÕES PENDENTES (restantes)
1. ~~Prazo do consentimento~~ **Resolvido:** 7 dias no beta; 24 h só na versão pública futura. Falta apenas a revisão final do texto pela TÊMIS.
2. **ATENA:** aprovar o diff de `brand-tokens.json` e a regra "selecionado nunca só por cor".
3. **MÍMIR:** confirmar o fluxo novo (sentido embaixo, Lista|Mapa no topo) e a ordem E1 a E11.
4. **ATENA:** teto de `fontScale` em 1,3 nos componentes de linha.
5. **Luciano:** Hyperframes em **stand by** (decidido). Em aberto, se quiser: diagnóstico visível na Conta do release e iOS na mesma rodada (itens 7 e 8 ficaram sem resposta; mantive o padrão).

## 10. PRÓXIMO PASSO
1. MÍMIR recebe este pacote e a análise (`2026-12-02-iris-analise-ui.md`) e devolve o plano de implementação por etapa (E1 a E11), com responsáveis e riscos.
2. TÊMIS/ATENA fecham a seção 2; ATENA integra os tokens.
3. ÍRIS valida a inferência em aparelho assim que houver ASUS/Android 15+ disponível e ajusta as specs se algo divergir.
4. Só com plano do MÍMIR + "liberado" explícito do Luciano (E1 e E5 são Bloco 3), o HEFESTO começa pela E1, em build separado do APK 0.1.8 congelado (D-037) e sem alterar a saída do iOS (S-028).
