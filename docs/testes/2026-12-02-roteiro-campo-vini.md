# Roteiro do teste de campo de 02/12 (celular do Vinicius, 4G)

PAPEL: HEIMDALL. Só testa: não implementa, não gera APK, não toca nos `oracle-*`, não faz merge.
Versão do roteiro: **v1, 2026-12-01 22:40 BRT** (rascunho para revisão da TÊMIS). Base: APK `malhaviva-0.1.8.apk` (tag `v0.1.8` = `0bec954`), backend `da1558d` (S-017) nos `oracle-*` (S-026), D-036, `docs/testes/CRITERIOS-ACEITE-v2.md` (aprovado), `docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md`.

**Regra de medição (lição de 01/12).** Medir SOMENTE por: `train_events`, `consents`, `refresh_tokens`, `session_audit` e pelo log `br.malhaviva.telemetry.access` (`POST /v1/telemetry/batches` e `/v1/telemetry/tokens`). **Nunca** por `telemetry_points`: o `0bec954` não grava nele, e "0 linhas" não prova nada. Relatório: só tempos e agregados, sem coordenadas e sem IP.

---

## PARTE 1. Para o Vinicius (leia e siga na ordem)

### Antes de sair de casa (obrigatório, com print em cada item)
1. **Termo.** Leia o termo e assine (ou aceite no app). Sem o termo assinado, **não saia e não ligue o compartilhamento**. Você precisa ser maior de 18 anos. Você pode desistir a qualquer hora (botão **Parar** no app, ou mensagem ao Luciano).
2. **Aparelho.** Use o celular que já tem o app 0.1.8 (o ASUS). Se o app pedir para atualizar, **não atualize**.
3. **Horário automático.** Configurações > Data e hora > "Data e hora automáticas" ligado. *Print.*
4. **Localização "sempre".** Configurações > Apps > Malha Viva > Permissões > Localização > "Permitir o tempo todo" e "Localização precisa" ligada. *Print.*
5. **Bateria.** Configurações > Apps > Malha Viva > Bateria > "Sem restrições" (fora da otimização). *Print.* Carregue o celular a mais de 80%.
6. **Dados móveis.** Desligue o Wi-Fi e use só o 4G. *Print da barra de status mostrando 4G e sem Wi-Fi.*
7. **Versão.** No app, segure o dedo no título da tela "Entrar" (ou da aba "Conta") até abrir o menu "Servidor". Tire um *print inteiro* (mostra versão, URL em uso, origem e último health). **Não toque em "Salvar" nem em "Restaurar padrão".** Feche o menu. Esperado: versão **0.1.8 (código 9)**.
8. **Conta de teste.** Entre com a **conta de teste que o Luciano criou para você**, com senha que você não usa em nenhum outro lugar. Se o app pedir para criar a conta, crie com essa senha exclusiva.
9. **Aviso ao Heimdall (mensagem no chat do projeto):** "Terminei os passos 1 a 8" com os prints. Só saia depois que o Heimdall responder **"LIBERADO"**.

### Durante o teste
1. Anote a **hora (relógio do celular) de cada coisa** na tabela da Parte 3 ou mande por mensagem na hora.
2. Na estação de embarque, **abra o app**, toque em **Compartilhar / "Estou no trem"** e **anote a hora**. *Print da tela já compartilhando.*
3. Mande a mensagem **"INICIEI hh:mm, estação X"**. O Heimdall confirma se chegou dado em até 1 minuto (se não chegar, ele avisa; **não tente consertar**: não reinstale, não mexa em configuração).
4. Viaje normalmente. Em **cada estação onde o trem parar**, anote a hora (ou mande "ESTAÇÃO nome hh:mm" se der).
5. Se o celular **ficar sem sinal** (barra sem 4G, "sem serviço", túnel): anote "SEM SINAL das hh:mm às hh:mm, onde" e, se der, *print da barra de sinal*. Isso evita culpar o app por falha da operadora.
6. Se a **tela apagar** ou o celular **travar**, anote a hora. Pode deixar o celular no bolso, com a tela apagada, em parte da viagem (o Heimdall avisa em qual).
7. **Não force-feche o app**, não ative modo avião, não troque de rede, a não ser que o Heimdall peça.
8. Quando o Heimdall pedir ("agora"), faça o **teste de saúde em 4G**: no navegador do celular abra o endereço de health que ele mandar. Tire *print inteiro com o relógio*. Faça isso uma vez no começo e uma no fim.
9. Pode haver um **reinício do túnel** (se o Luciano autorizar, ver Parte 2, item G6). Se acontecer, o Heimdall avisa "reiniciei". **Não faça nada**; só anote se o app mostrou erro ou travou, e a hora.

### Ao chegar
1. Toque em **Parar** e **anote a hora**. *Print da tela parada.*
2. Mande **"TERMINEI hh:mm, estação Y"**.
3. Tire *print* do menu "Servidor" de novo (mesmo procedimento do passo 7, sem tocar em "Salvar"/"Restaurar").
4. Responda: houve queda de sinal? A tela apagou? O app fechou sozinho? Bateria no início e no fim (%).
5. **Aguarde o expurgo** (Parte 4). Quem executa é o Hefesto, com o Luciano. Você **não precisa** apagar nada sozinho; se quiser apagar a conta antes, o Luciano combina com você.

---

## PARTE 2. Portões "pode sair?" (Heimdall confere antes de dizer LIBERADO)

Todos precisam estar **OK com evidência**. Um só **NÃO** = **ninguém sai** (o teste é adiado, não reprovado).

| # | Portão | Quem confirma | Evidência aceita | Fonte da exigência |
|---|---|---|---|---|
| G1 | Termo `beta-interno-0.1` assinado, **controlador e contato preenchidos**, maioridade confirmada; o termo **não afirma o corte de 300 m** (B1/`TrackingTest` aberto) | Luciano | foto/PDF do termo assinado (pode ocultar dados pessoais) + frase "maioridade confirmada" | D-036, TÊMIS |
| G2 | **2FA ligado** na conta dona do Gist e **escopo do token = só `gist`** | Luciano | print das configurações (sem mostrar o valor do token) | D-029 (a, b), TÊMIS I4 |
| G3 | **Conta de teste do Vini** com senha exclusiva | Luciano/Vinicius | declaração; o Heimdall confere só que existe `accounts` nova e que o login do dia aparece | D-036 |
| G4 | **`da1558d` implantado e V14 aplicada** nos `oracle-*` | **Hefesto** (o Heimdall não toca nos `oracle-*`) | saída de `flyway_schema_history` (versão 14 com sucesso), hash da imagem/commit em execução, `SELECT to_regclass('session_audit')` não nulo, health 200 pela URL pública | TÊMIS 4, S-026 |
| G5 | **Log de telemetria ativo**: uma requisição de teste a `POST /v1/telemetry/tokens` aparece em `br.malhaviva.telemetry.access`, sem coordenadas nem token | Hefesto + Heimdall (leitura do trecho do log) | linha `ts=… endpoint=… status=… latency_ms=… token_ref=…` | S-017.1 |
| G6 | **Túnel e Gist**: a URL no Gist é a do túnel que serve o `oracle-backend`; `tunnel.ps1`/`mv-tunnel` do PC desligados ou publicando a mesma URL; `GET {url}/v1/health` = 200 | Hefesto/Luciano; Heimdall mede | resposta do Gist + health 200 pela URL pública (PC) e do celular (print) | 01/12: o Gist apontava para o `mv-tunnel` local, **não** para o `oracle-tunnel-1` |
| G7 | **Linha de base** registrada (contagens antes do teste, para provar o expurgo depois) | Hefesto (consulta), Heimdall registra | contagens de `accounts`, `devices`, `consents`, `refresh_tokens`, `session_audit`, `train_events`, `telemetry_points` | Parte 4 |
| G8 | **Relógios**: horário automático no celular (print do Vini) e PC em BRT sincronizado | Vinicius/Heimdall | print; `w32tm /query /status` | C1/C3 por horário |
| G9 | **Expurgo combinado**: Hefesto e Luciano sabem quando e como (Parte 4) e S-027 está pronto | Luciano | "OK, expurgo logo após" | D-036 ("não aceita sair sem expurgo") |
| G10 | **Reteste de política**: o termo e o app gravam a mesma `policy_version` em `consents` (o termo diz `beta-interno-0.1`; o app 0.1.8 pode gravar outra) | Heimdall registra após o aceite | `SELECT policy_version FROM consents` | termo, notas internas |

**Observação (G10).** Se a `policy_version` gravada pelo app 0.1.8 for diferente da do termo, registrar a divergência como anomalia (não bloqueia, mas a ATENA/TÊMIS precisam saber).

**Acesso aos `oracle-*`.** Eu não toco neles. Para G4, G5, G7 e para as consultas da Parte 3, o **Hefesto executa** (ou o Luciano autoriza por escrito um acesso **só de leitura** ao `oracle-db`/logs do `oracle-backend`, nomeando o comando). Sem isso, os critérios C0 a C4 são NÃO AVALIÁVEIS e o teste é adiado.

---

## PARTE 3. Medição (somente leitura) e dados a coletar

### 3.1 Linha do tempo (preencher durante o teste)
| Evento | Hora (relógio do celular, BRT) | Fonte |
|---|---|---|
| Liberado pelo Heimdall | | chat |
| INICIEI (toque em compartilhar) | | Vinicius + print |
| Embarque (estação) | | Vinicius |
| Cada parada (estação, hora) | | Vinicius; confrontar com `train_events` |
| SEM SINAL (início e fim, local) | | Vinicius + print |
| Tela apagada / app fechou | | Vinicius |
| Health 4G início / fim | | print do navegador |
| Reinício do túnel (T0 informado) | | Heimdall |
| TERMINEI (toque em parar) | | Vinicius + print |
| Bateria início / fim | | Vinicius |

### 3.2 Consultas (executar por quem tem acesso; o resultado vai para `docs/testes/evidencias-2026-12-02/`, **sem coordenadas e sem IP**)
Janela do teste = de "LIBERADO" até "TERMINEI" + 5 min, em `America/Sao_Paulo`.

```sql
-- (a) Eventos de trem na janela
SELECT to_char(occurred_at AT TIME ZONE 'America/Sao_Paulo','HH24:MI:SS') hora, direction, event_type, station_id,
       left(train_id::text,8) trem, consensus_devices k, confidence
FROM train_events WHERE occurred_at >= :ini AND occurred_at < :fim ORDER BY occurred_at;
-- (b) Consentimento
SELECT purpose, policy_version, granted_at, revoked_at FROM consents;
SELECT purpose, action, policy_version, occurred_at FROM consent_events ORDER BY occurred_at;
-- (c) Refresh (sem hash do token)
SELECT issued_at, replaced_at, revoked_at, mfa FROM refresh_tokens ORDER BY issued_at;
-- (d) Auditoria de sessão (V14): sem IP e sem token
SELECT occurred_at, event, result, device_id IS NOT NULL AS tem_device FROM session_audit WHERE occurred_at >= :ini ORDER BY occurred_at;
-- (e) Dispositivo
SELECT label, created_at, last_used_at, revoked_at FROM devices;
```

Log de acessos de telemetria (extração, sem alterar nada): linhas do logger `br.malhaviva.telemetry.access` da janela, com os campos `ts`, `endpoint`, `status`, `latency_ms`, `token_ref`, `reason`. **Envio aceito** = `POST /v1/telemetry/batches` com `status=2xx`.

### 3.3 Cálculos
- **Intervalos entre envios aceitos** (todos, dados brutos): diferença entre `ts` consecutivos de `batches` 2xx. Meta de cadência: 5 s. O `token_ref` agrupa tentativas do mesmo token efêmero.
- **Lacuna** = intervalo > 10 s; **leve** 10 a 30 s; **relevante** > 30 s. Não há `speed` no log: "provável parado" = lacuna ≤ 20 s que cai numa parada anotada pelo Vinicius (estação) ou num `PAUSE_START/PAUSE_END` de `train_events`.
- Para cada lacuna relevante: causa provável **por exclusão** (túnel, 4G, segundo plano, GPS, backend, descarte/sanitize), sempre rotulada INFERIDO ou COMPROVADO.
- Contagens de `status` ≠ 2xx por `reason` (o log guarda o título do erro).
- `session_audit`: contagem por `event` × `result`.

---

## PARTE 4. Critérios de sucesso (v2 aprovado + adaptações a `train_events`, `session_audit` e log)

Cada critério termina em **PASSOU / FALHOU / INCONCLUSIVO (causa) / NÃO AVALIÁVEL (causa)**.

| Id | Critério | Regra | Fonte |
|---|---|---|---|
| **C0** | Dado chega | Primeiro `POST /v1/telemetry/batches` com 2xx em **até 60 s** depois de "INICIEI"; e ao menos 1 `train_events` na viagem | log, `train_events` |
| **C1** | Reconexão (v2) | Tempo = **T1 − máx(T0, T4G) ≤ 3 min**. T0 = túnel volta a dar `/v1/health` 200 pela URL pública **e** o Gist já tem a URL nova; T4G = fim da falha de 4G **com evidência** (relato com horário, print); T1 = primeiro 2xx em `batches` depois disso. PASSA ≤ 3 min; FALHA > 3 min com 4G ativo; INCONCLUSIVO se 4G cobre mais da metade da janela. Até 3 reinícios; passa com 2 de 3. **Depende de o Luciano autorizar reiniciar o túnel (G6, item "Decisões").** Sem autorização: **NÃO AVALIÁVEL (adiado, não reprova)** | log + health + Gist |
| **C2** | Health | `GET /v1/health` = 200 durante toda a janela, medido do PC a cada 10 s; **mais** 2 pontos de 4G do celular (início e fim, com print e hora) | monitor + prints |
| **C3-T** | Lacunas (temporal) | Excluir os primeiros e últimos 2 min de cada viagem; lacunas relevantes sem causa externa comprovada = **0**; lacuna com falha de 4G comprovada fica como "4G" e não reprova | log |
| **C3-E** | Lacunas (espacial) | **NÃO AVALIÁVEL** por padrão (sem geometria validada e `telemetry_points` sem uso). Só entra se o Luciano/Hefesto validarem as 3 condições do CRITERIOS v2 antes | CRITERIOS v2 |
| **C4** | Sessão | Em `session_audit`: `RESTORE`/`REFRESH` com `OK`; **nenhum** `REUSE`, `UNKNOWN`, `REVOKED`, `EXPIRED` não explicado; contagem coerente com `refresh_tokens`; **a tabela não tem IP nem token** (conferir colunas: `audit_id, event, device_id, result, occurred_at`) | `session_audit`, `refresh_tokens` |
| **C5** | Consentimento | 1 linha em `consents` (purpose `location`, não revogada durante a viagem), `consent_events` coerente, `policy_version` registrada (comparar com `beta-interno-0.1`, G10) | `consents` |
| **C6** | Privacidade do log | Amostra do log da janela **sem coordenadas, sem token, sem corpo**; só `token_ref` (8 hex) | log |
| **C7** | Eventos de trem | `train_events` seguem a ordem das estações do trajeto, no sentido certo, com tempos compatíveis com as paradas anotadas; registrar anomalias conhecidas (ARRIVAL e DEPARTURE no mesmo instante, `train_id` trocando, cluster no sentido oposto, estação sem evento) sem reprovar o teste | `train_events` |
| **C8** | Expurgo (abaixo) | Contagens pós-expurgo = linha de base; Gist reapontado/esvaziado; conta de teste, dispositivo e linhas de `session_audit` da janela removidos; evidência em arquivo | consultas pós |

**Abortar o teste se:** G1 a G10 não estiverem todos OK; C0 falhar (sem dado em 10 min após "INICIEI") sem causa externa comprovada; health falhar > 10 min ou túnel não voltar em 10 min após reinício; qualquer pedido para mexer em `oracle-backend`/`oracle-db` fora do que o Luciano autorizou; o Vinicius pedir para parar (**revogação vale na hora**). Não improvisar correções: registrar a causa e encerrar.

---

## PARTE 5. Expurgo manual logo após o teste (S-027, executa o HEFESTO com o Luciano)

**O Heimdall não executa o expurgo nos `oracle-*`.** Ele (1) cobra a linha de base antes, (2) confere os resultados depois, com consultas só de leitura feitas pelo Hefesto ou autorizadas. O expurgo é da janela de tempo do teste (de "LIBERADO" até "TERMINEI" + 5 min), com **log** do que foi apagado (só contagens).

| Passo | O que | Quem | Evidência |
|---|---|---|---|
| E1 | Exportar o que o relatório precisa (consultas 3.2 e log da janela, sem coordenadas, sem IP) para `docs/testes/evidencias-2026-12-02/` **antes** de apagar | Hefesto entrega, Heimdall guarda | arquivos |
| E2 | Apagar `session_audit` da janela; `telemetry_points`, `telemetry_nonces` e outros dados de posição da janela (se existirem) | Hefesto | contagem antes/depois |
| E3 | Apagar `train_events` da janela **somente se** o Luciano decidir (eles são derivados, sem identidade; decisão pendente) | Luciano | decisão registrada |
| E4 | Revogar/apagar o **dispositivo** do Vinicius (`devices`) e seus `refresh_tokens` | Hefesto | contagem |
| E5 | Apagar/anonimizar a **conta de teste** e `consents`/`consent_events` (se o Vinicius quiser; o termo dá esse direito) | Hefesto + Luciano | contagem |
| E6 | **Gist**: reapontar para a URL definitiva ou **esvaziar** (D-029 d); confirmar com `GET` do raw | Luciano | resposta do raw |
| E7 | Confirmar a **retenção de 7 dias** nas variáveis do backend onde existirem (S-027) e **registrar a data limite** de quem sobrou | Hefesto | variável/valor, sem segredo |
| E8 | Conferir que **backups** e **logs do túnel** não retêm dado da janela além do prazo, ou registrar o prazo | Hefesto/TÊMIS | registro |
| E9 | Heimdall refaz as contagens (somente leitura) e compara com a linha de base | Heimdall (via Hefesto) | tabela antes × depois |

O arquivo de evidências só guarda **tempos e contagens**. Nenhum IP, nenhuma coordenada, nenhum nome, nenhum token.

---

## Relatório final (modelo)
1. Resultado por critério (C0 a C8) com PASSOU/FALHOU/INCONCLUSIVO/NÃO AVALIÁVEL e a causa.
2. Linha do tempo preenchida (3.1) e lista de **todos** os intervalos entre envios aceitos (dados brutos, só tempos).
3. Lacunas com causa provável (rotulada).
4. Anomalias, divergência de `policy_version`, achados de segurança/privacidade.
5. Expurgo: tabela antes × depois.
6. Recomendações para a ATENA. Termina com DECISÕES PENDENTES e PRÓXIMO PASSO.

## DECIDIDO (Luciano, via Dantas, 02/12 01:34 UTC = 01/12 22:34 BRT)
1. **Reinício do túnel do `oracle`: autorizado uma vez**, só para o C1. Quem reinicia é o **Hefesto/Luciano**, não o Heimdall (o Heimdall só mede T0). *Ressalva G6b abaixo.*
2. **Consultas e log nos `oracle-*`: HEFESTO executa** e entrega os resultados (sem coordenadas, sem IP).
3. **Trajeto de 02/12: o Vinicius vem de Realengo, sentido Santa Cruz** (K = 1). *(Corrige a proposta anterior, que era o sentido inverso.)* O reteste completo Santa Cruz → Central fica para depois de 10/12.
4. **TÊMIS revisa** este roteiro (hash do commit enviado).

**G6b (novo portão, alerta do Heimdall).** O `oracle-tunnel-1` é túnel rápido: a URL **muda a cada reinício**, e o `tunnel.ps1` só vigia o `mv-tunnel` do PC. Se o Hefesto reiniciar o `oracle-tunnel-1`, **ninguém republica o Gist** e o app não tem como achar a URL nova, e o C1 falharia **por desenho**, não por culpa do app. Antes de autorizar o reinício, o Hefesto/Luciano precisam dizer **como o Gist será atualizado** (script ou passo manual) e em quanto tempo; esse tempo entra em T0 ("o Gist já tem a URL nova"). Sem esse mecanismo, o C1 fica NÃO AVALIÁVEL (adiado, não reprova).

## DECISÕES PENDENTES
1. **Luciano/Hefesto (G6b):** como e quem republica o Gist depois do reinício do `oracle-tunnel-1`? (URL nova a cada start.)
2. **Luciano:** apagar também `train_events` da janela no expurgo (E3), e se o Vinicius quer apagar a conta de teste (E5)?
3. **TÊMIS:** revisão do roteiro e do termo (controlador, contato e prazo preenchidos).
4. **ATENA/Hefesto:** o app 0.1.8 grava qual `policy_version`? (G10)

## PRÓXIMO PASSO
TÊMIS revisa o hash do commit; Hefesto responde G6b e confirma G4, G5, G6 e G7; só então o Heimdall diz **LIBERADO** ao Vinicius.
