# ÍRIS: plano visual priorizado do app (2026-12-02, 12:50 BRT)

PAPEL: ÍRIS. Proposta, sem código; nada aqui é aprovado. Continua `2026-12-02-iris-analise-ui.md` (achados A1 a B8) e `2026-12-02-iris-pacote-aprovavel-mimir.md` (specs, tokens, strings). Plano de implementação: `2026-12-02-mimir-plano-implementacao-ui.md`.
Fontes lidas: bloco HANDOFF 2026-12-02 do `ESTADO.md` e `INDICE-PACOTE-IRIS.md` (ambos em `origin/feat/mapa-3d-motion`, lidos com `git show`, sem trocar de branch), `docs/sprint.md`, `docs/decisoes.md` (D-037, D-039, D-049, D-051) e `UploadDiagnostics.kt` em `origin/feat/s-017-observabilidade` (fora do índice do Graphify, que cobre só a `main`; por isso li com `git grep`/`git show`).

## 1. Correção pedida no handoff
- [VERIFICADO] A frase "E1 a E4 e E10 cabem antes do reteste" já está corrigida em `iris-pacote-aprovavel-mimir.md:98` (commit `0cb72d5`): "não os coloca antes do reteste". Nenhuma etapa de UI entra no APK 0.1.8 (D-037).

## 2. Restrições que ordenam tudo
| Restrição | Fonte | Efeito |
|---|---|---|
| Portão 0: S-018 (`TrackingTest`) verde | D-035, D-051 | Nenhum PR de UI faz merge antes |
| UI nova só em build separado; APK 0.1.8 congelado | D-037 | Não vai ao campo antes de S-018 verde, E9 corrigido e revisão final da TÊMIS |
| E1 e E5 são Bloco 3, "liberado" dado, mas S-028/S-033 seguem PROPOSTO | D-039 | Só o Luciano aprova (S-028 a S-033) |
| Consentimento do beta: 7 dias (24 h só no público) | Luciano, 02/12 | String única `tracking_disclosure_retention` |
| Orçamento R$ 100 e prazo de 2 meses (até ~02/02/2027) | handoff | Nada neste plano exige serviço pago; Hyperframes segue em stand by; iOS segue pausado |
| ASUS A001D (Android 8.1) é o aparelho-alvo; fps já é o ponto fraco | ESTADO.md | Vidro leve sem blur; medir fps em E2 e E6 e parar se cair |

## 3. Prioridade (ordem proposta)
Critério: (1) o que destrava o diagnóstico e o reteste; (2) gravidade do achado (A antes de M antes de B); (3) esforço; (4) risco de fps e de dados. Esforço do MÍMIR (P/M/G) é [PRESSUPOSTO] dele.

| # | Onda | Etapa (sprint) | Entrega visível | Achado | Esforço | Por que aqui |
|---|---|---|---|---|---|---|
| 0 | Portão | S-018 | nenhuma | n/a | n/a | sem ela nada integra |
| 1 | 1 | **E1** (S-028) | fim do roxo padrão, bordas visíveis ao sol, claro/escuro coerentes | A1, B3 a B5 | M | base de todas as telas |
| 2 | 1 | **E8 + S-037** (sem id próprio) | tela de diagnóstico rolável e copiável | A4 | M | é o que separa "não enviou" de "não havia o que enviar" no reteste; causa da parada em Santa Cruz segue DESCONHECIDA |
| 3 | 1 | **E3** (S-032) | faixa "sem conexão" e erro do mapa com "Ver lista" | A2, M4 | M | achado A (quadro vazio com 4G ruim); sobe à frente de E4/E7 |
| 4 | 1 | **E2** (S-029) | pílulas legíveis, marcador 32 dp, anel de compartilhamento | M1, B2, B4 | M | medir fps antes/depois |
| 5 | 2 | **E4** (S-030) | abas com ícone e ponto vivo | M7 | P | barato |
| 6 | 2 | **E7** (S-031) | lista que cresce com a fonte | M3 | M | acessibilidade |
| 7 | 2 | **E5** (S-033) | sentido e seguir na faixa do polegar; Lista/Mapa no topo | A3, M2 | G | maior mudança de fluxo; aceite: mapa ≥ 45% em 360×640 |
| 8 | 2 | **E6** (sem id) | painel inferior com minutos grandes, estados vazio/sem sinal | 7.3 | M | depende de E5 |
| 9 | 3 | **E9** (sem id) + parte cliente da S-020 | divulgação em 3 blocos, recusa com o mesmo peso | A5, M5, M6 | M | só depois da TÊMIS; sem "Anônimo" e "300 m" enquanto não forem verdade (D-037) |
| 10 | 3 | **E10** (sem id) | barras do sistema e tema de janela | M8 | P | só depois da captura em aparelho |
| 11 | 3 | **E11** (sem id) | háptico, esqueleto, `role`/`onClickLabel` | B1, B6 a B8 | M | PRs pequenos |

Divergência com o plano do MÍMIR (que propõe E1 → E2 → E4 → E7 → E3): subo E3 e E8 por gravidade e por valor para o reteste. Cabe ao MÍMIR/ATENA aceitar ou manter a ordem dele. E6, E8, E9, E10 e E11 não têm id em `sprint.md`: a ATENA numera.

Calendário [INFERIDO, depende de S-018 e das aprovações]: semana de 02/12 a 09/12 portão e aprovações; ondas 1 a 3 nas semanas seguintes, um PR pequeno por etapa, com folga final para reteste e ajustes. Esforço total de agente do MÍMIR: ~26 a 32 h com E8 e E9.

## 4. E8: tela de diagnóstico sobre `UploadDiagnostics`

### 4.1 O que o código oferece hoje [VERIFICADO em `feat/s-017-observabilidade`]
`UploadDiagnosticsSnapshot` (só contagens, em memória, zeram ao fechar o app): `accepted` (202), `rateLimited` (429), `unauthorized` (401), `serverError` (5xx), `rejectedOther`, `network`, `noSession`, `queueSize`, `maxQueueSize`, `lastBurst`, `expiredDropped`; `attempts` calculado; `toText()` com uma linha por contador. O painel atual (`TripDiagnosticsPanel`) mostra só idade do último ponto bom, precisão e fila.

### 4.2 Lacuna: o snapshot não responde a "quando" nem a "o que foi o último"
A S-037 aprovada pede "hora do último aceito". [VERIFICADO] não há campo de horário nem de último resultado. Sem isso a tela só mostra totais e não separa "parou de enviar" de "nunca enviou". Campos mínimos, só numéricos e sem posição (para o HEFESTO decidir o formato):
- `lastAcceptedAtMs` (S-037, já aprovado), `lastAttemptAtMs`, `lastOutcome: UploadOutcome?`.
- [DECISÃO, fora do que a S-037 diz literalmente] contador de pontos retidos pelo corte de 300 m, para explicar silêncio legítimo (campo de 02/12, S-036). Se o Luciano não quiser ampliar a S-037, a tela mostra o veredito sem essa causa.
- Coordenar com a S-039: `UploadOutcome` (ou o resultado tipado novo) deve ser o mesmo enum nas duas, para não haver dois vocabulários.

### 4.3 Estrutura (tela cheia rolável, `TopAppBar` "Diagnóstico"; cartões `surfaceRaised`)
```
┌ Diagnóstico ───────────────── ← ┐
│ ┌ Veredito ───────────────────┐ │  liveRegion polite (só esta linha)
│ │ [glifo] Enviando normalmente│ │  pílula: glifo na cor, texto em `text`
│ │ Último envio aceito há 4 s  │ │
│ └─────────────────────────────┘ │
│ ┌ Envios desta sessão ────────┐ │
│ │  42   aceitos               │ │  BigNumber (minutesDisplay)
│ │  ✓ 42 aceitos (202)         │ │
│ │  ⏸  3 servidor pediu pausa (429)│
│ │  ✕  0 sessão recusada (401) │ │
│ │  ✕  0 erro do servidor (5xx)│ │
│ │  ✕  0 outras recusas        │ │
│ │  ⚠  1 falha de rede         │ │
│ │  ○  0 sem sessão de envio   │ │
│ └─────────────────────────────┘ │
│ ┌ Fila de reenvio ────────────┐ │
│ │ Agora 2 · máxima 10 · última rajada 10 │
│ │ Descartados por idade: 0    │ │
│ └─────────────────────────────┘ │
│ Viagem · Servidor · Saúde · Aparelho · Versão   (conforme 5.6 do pacote)
│ ▸ Avançado (recolhido): endereço da API (só dev), Zerar contadores │
├─────────────────────────────────┤
│ [ Testar agora ]  56 dp         │  rodapé fixo
│ [ Copiar ]  [ Compartilhar ]    │
└─────────────────────────────────┘
```

### 4.4 Regras de comportamento
- **Veredito** (primeira regra que casar, nesta ordem; depende dos campos de 4.2): `unauthorized` no último resultado → "Sessão recusada. Entre de novo."; `network`/`serverError` → "Sem conexão com o servidor"; `rateLimited` recente → "Servidor pediu pausa; reenviando devagar"; fila > 0 → "N lotes aguardando reenvio"; último aceito ≤ 15 s → "Enviando normalmente"; `attempts` = 0 → "Ainda sem tentativa de envio". O limite de 15 s é [PRESSUPOSTO]: HEIMDALL confirma.
- Linhas com valor 0 ficam em `textMuted`; não-zero de falha ganha glifo e peso de fonte, **nunca só cor**. Código HTTP em texto secundário, entre parênteses.
- Rótulos em português simples; 429 e 401 explicados em uma frase na linha ("o servidor pediu para esperar"), não só o número.
- "Zerar contadores" em "Avançado", com confirmação ("apaga a evidência desta sessão"); contadores já zeram ao fechar o app, e a tela diz isso em uma linha.
- "Endereço da API" só no flavor dev; no release o cartão Servidor mostra o tipo do endereço (padrão ou salvo à mão), a origem e a saúde, sem a URL completa e sem editar; só o debug mostra a URL e o editor de endereço (S-019, MÍMIR seção 6; D-056).
- **Sem `FLAG_SECURE`** (Luciano disse "Sim"; a TÊMIS ainda não decidiu). Se ela negar, "Copiar" vira o único caminho e é obrigatório.
- **Texto copiado**: cabeçalho com versão, tipo do endereço (no debug, a URL), origem, saúde e horário; depois as linhas de `toText()` mais "último aceito há X s" e "último resultado". **Nunca** token, coordenada, IP, e-mail, `account_id`, `device_id` nem UUID de sessão; teste automatizado de sanitização (MÍMIR seção 6, condição 1).
- Entrada: pressão longa de hoje **mais** linha "Diagnóstico" no fim da Conta. [DESCONHECIDO] o Luciano não respondeu o item 7 (visível no release); mantido o padrão.
- Acessibilidade: alvo ≥ 48 dp, 56 dp nos primários; rótulo e papel em cada linha; fonte a 130% sem corte.

### 4.5 Strings novas (somam-se às de `iris-pacote` seção 6; `strings.xml` do módulo `app`)
```xml
<string name="diag_verdict_ok">Enviando normalmente</string>
<string name="diag_verdict_unauthorized">Sessão recusada. Entre de novo.</string>
<string name="diag_verdict_offline">Sem conexão com o servidor</string>
<string name="diag_verdict_rate_limited">Servidor pediu pausa; reenviando devagar</string>
<string name="diag_verdict_queued">%1$d lotes aguardando reenvio</string>
<string name="diag_verdict_idle">Ainda sem tentativa de envio</string>
<string name="diag_last_accepted">Último envio aceito há %1$d s</string>
<string name="diag_section_uploads">Envios desta sessão</string>
<string name="diag_section_queue">Fila de reenvio</string>
<string name="diag_row_accepted">aceitos (202)</string>
<string name="diag_row_rate_limited">servidor pediu pausa (429)</string>
<string name="diag_row_unauthorized">sessão recusada (401)</string>
<string name="diag_row_server_error">erro do servidor (5xx)</string>
<string name="diag_row_rejected_other">outras recusas</string>
<string name="diag_row_network">falhas de rede</string>
<string name="diag_row_no_session">sem sessão de envio</string>
<string name="diag_queue_line">Agora %1$d · máxima %2$d · última rajada %3$d</string>
<string name="diag_expired">Descartados por idade: %1$d</string>
<string name="diag_counters_note">Os contadores zeram ao fechar o app.</string>
<string name="diag_reset">Zerar contadores</string>
<string name="diag_reset_confirm">Isto apaga a evidência desta sessão. Continuar?</string>
```

### 4.6 Aceite do E8 (verificável)
1. Com contadores simulados (teste de unidade sobre o snapshot), cada regra do veredito aparece e só uma por vez.
2. Texto copiado passa no teste de sanitização (sem token, coordenada, IP, e-mail, ids).
3. Fonte a 130%: nada cortado; rodapé fixo alcançável com uma mão.
4. Contraste ≥ 4,5:1 em texto e ≥ 3:1 em componentes, claro e escuro; nenhum estado só por cor.
5. Tela capturável (sem `FLAG_SECURE`) se a TÊMIS aceitar; caso contrário "Copiar" funciona.
6. Substitui o diagnóstico da S-017.3 (uma só tela de diagnóstico) e consome o mesmo resultado tipado da S-039.

## 5. O que não está validado
- [DESCONHECIDO] M8, A4 (captura), M3 (fonte) e A2 (tempo do estilo do mapa) são inferência; falta o ASUS A001D e um Android 15+ nesta sessão. Validar antes de E10, E8, E7 e E3.
- [INFERIDO] ordem e calendário da seção 3; a ATENA/MÍMIR podem reordenar.
- Contrastes citados vêm do cálculo do pacote, não de medição em tela.

## DECISÕES PENDENTES
1. **Luciano:** aprovar S-028 a S-033 (UI) e, se quiser, a ordem da seção 3 (E3 e E8 à frente de E4/E7). Sem isso, nada vai ao HEFESTO.
2. **Luciano:** aceitar `lastAcceptedAtMs`, `lastAttemptAtMs` e `lastOutcome` no snapshot (cabe na S-037) e dizer se o contador de pontos retidos pelo corte de 300 m entra (amplia a S-037).
3. **TÊMIS:** decidir diagnóstico sem `FLAG_SECURE` e revisar o texto de E9.
4. **ATENA:** numerar E6, E8, E9, E10, E11 em `sprint.md`; confirmar com o MÍMIR a ordem (divergência da seção 3).
5. **Luciano:** diagnóstico visível na Conta do release (item 7 do pacote) segue sem resposta.

## PRÓXIMO PASSO
ATENA integra esta ordem ao `sprint.md` e leva as decisões 1 e 2 ao Luciano; HEFESTO só começa após S-018 verde e APROVADO do Luciano.
