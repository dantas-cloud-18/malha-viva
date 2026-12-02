# Roteiro do teste de campo de 02/12 (celular do Vinicius, 4G)

PAPEL: HEIMDALL. Só testa: não implementa, não gera APK, não toca nos `oracle-*`, não faz merge.
Versão do roteiro: **v2, 2026-12-01 23:00 BRT** (v1 22:40; v2 incorpora o parecer da TÊMIS de 01:55Z: ordem do expurgo, conta própria do Vinicius, print seguro, isolamento, dump). Base: APK `malhaviva-0.1.8.apk` (tag `v0.1.8` = `0bec954`), backend `da1558d` (S-017) nos `oracle-*` (S-026), D-036, `docs/testes/CRITERIOS-ACEITE-v2.md` (aprovado), `docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md`.

**Regra de medição (lição de 01/12).** Medir SOMENTE por: `train_events`, `consents`, `refresh_tokens`, `session_audit` e pelo log `br.malhaviva.telemetry.access` (`POST /v1/telemetry/batches` e `/v1/telemetry/tokens`). **Nunca** por `telemetry_points`: o `0bec954` não grava nele, e "0 linhas" não prova nada. Relatório: só tempos e agregados, sem coordenadas e sem IP.

---

## PARTE 1. Para o Vinicius (leia e siga na ordem)

### Antes de sair de casa (obrigatório, com print em cada item)
1. **Termo.** Leia o termo e mande a mensagem **"visto hh:mm"** (basta isso; não precisa assinar papel). Sem esse registro, **não ligue o compartilhamento**. Você precisa ser maior de 18 anos. Você pode desistir a qualquer hora (botão **Parar** no app, ou mensagem ao Luciano).
2. **Aparelho.** Use o celular que já tem o app 0.1.8 (o ASUS). Se o app pedir para atualizar, **não atualize**.
3. **Horário automático.** Configurações > Data e hora > "Data e hora automáticas" ligado. *Print.*
4. **Localização "sempre".** Configurações > Apps > Malha Viva > Permissões > Localização > "Permitir o tempo todo" e "Localização precisa" ligada. *Print.*
5. **Bateria.** Configurações > Apps > Malha Viva > Bateria > "Sem restrições" (fora da otimização). *Print.* Carregue o celular a mais de 80%.
6. **Dados móveis.** Desligue o Wi-Fi e use só o 4G. *Print da barra de status mostrando 4G e sem Wi-Fi.*
7. **Versão e endereço.** No app, segure o dedo no título da tela "Entrar" (ou da aba "Conta") até abrir o menu "Servidor". Ele mostra versão, URL em uso, origem e último health. **Não toque em "Salvar" nem em "Restaurar padrão".** Esperado: versão **0.1.8 (código 9)** e origem **GIST**. **Atenção: as telas de login são protegidas e o print pode sair preto.** Faça um **print de teste agora, antes de sair.** Se sair preto, **não insista**: tire uma **foto do celular com outro aparelho** ou **dite a versão e a URL** por mensagem. Feche o menu.
8. **Conta de teste (a sua própria).** Crie **a sua conta** no app, com **uma senha que você não usa em nenhum outro lugar** (anote só no seu gerenciador; **não mande a senha a ninguém**). O código (OTP) do cadastro **vai para o log do servidor** (é assim neste teste) e será apagado no expurgo. Se já existir sessão de antes, saia dela antes de criar a conta. Você precisa ser maior de 18 anos.
9. **Consentimento.** Na tela de consentimento de localização, **leia e aceite** e tire um **print da tela de consentimento** (é evidência do aceite).
10. **Aviso ao Heimdall (mensagem no chat do projeto):** "Terminei os passos 1 a 9" com os prints. Só saia depois que o Heimdall responder **"LIBERADO"**.

### Durante o teste
1. Anote a **hora (relógio do celular) de cada coisa** na tabela da Parte 3 ou mande por mensagem na hora.
2. **Dentro da estação de embarque** (Realengo, antes de o trem partir), **abra o app**, toque em **Compartilhar / "Estou no trem"** e **anote a hora**. *Print da tela já compartilhando.* Inicie e pare **sempre dentro da estação**, para não gravar trecho fora do trem.
3. Mande a mensagem **"INICIEI hh:mm, estação X"**. O Heimdall confirma se chegou dado em até 1 minuto (se não chegar, ele avisa; **não tente consertar**: não reinstale, não mexa em configuração).
4. Viaje normalmente. Em **cada estação onde o trem parar**, anote a hora (ou mande "ESTAÇÃO nome hh:mm" se der).
5. Se o celular **ficar sem sinal** (barra sem 4G, "sem serviço", túnel): anote "SEM SINAL das hh:mm às hh:mm, onde" e, se der, *print da barra de sinal*. Isso evita culpar o app por falha da operadora.
6. Se a **tela apagar** ou o celular **travar**, anote a hora. Pode deixar o celular no bolso, com a tela apagada, em parte da viagem (o Heimdall avisa em qual).
7. **Não force-feche o app**, não ative modo avião, não troque de rede, a não ser que o Heimdall peça.
8. Quando o Heimdall pedir ("agora"), faça o **teste de saúde em 4G**: no navegador do celular abra o endereço de health que ele mandar. Tire *print inteiro com o relógio*. Faça isso uma vez no começo e uma no fim.
9. Pode haver um **reinício do túnel** (se o Luciano autorizar, ver Parte 2, item G6). Se acontecer, o Heimdall avisa "reiniciei". **Não faça nada**; só anote se o app mostrou erro ou travou, e a hora.

### Ao chegar
1. **Dentro da estação de chegada** (Santa Cruz), toque em **Parar** e **anote a hora**. *Print da tela parada.*
2. Mande **"TERMINEI hh:mm, estação Y"**.
3. Tire *print* do menu "Servidor" de novo (mesmo procedimento do passo 7, sem tocar em "Salvar"/"Restaurar").
4. Responda: houve queda de sinal? A tela apagou? O app fechou sozinho? Bateria no início e no fim (%).
5. **Aguarde o expurgo** (Parte 5), que tem **ordem**: (1) o Hefesto **exporta** os números; (2) **só quando o Heimdall disser "pode apagar a conta"**, você mesmo apaga a conta de teste no app (Conta/Privacidade > Excluir conta, com a sua senha: **o app precisa estar logado**, então não saia da conta antes); a exclusão leva junto dispositivo e sessões; (3) depois o Hefesto apaga o que sobrou da janela. Não apague a conta antes do aviso: os números ainda são necessários. Depois mande "CONTA APAGADA hh:mm" e um print.

---

## PARTE 2. Portões "pode sair?" (Heimdall confere antes de dizer LIBERADO)

Todos precisam estar **OK com evidência**. Um só **NÃO** = **ninguém sai** (o teste é adiado, não reprovado).

| # | Portão | Quem confirma | Evidência aceita | Fonte da exigência |
|---|---|---|---|---|
| G1 | **ACEITO PELO LUCIANO** (02/12 02:11Z): termo `beta-interno-0.2` **no estado atual, risco aceito, sem nova revisão** e sem exigir mais ajustes de redação ou hospedagem. O Vinicius é o único testador e cofundador. Passo simples que se mantém: o Vinicius registra **"visto hh:mm"** (mensagem no chat); sem PDF e sem dado pessoal no repositório. Maioridade confirmada | Luciano | declaração do Luciano; mensagem "visto hh:mm" do Vinicius | D-036, decisão do Luciano |
| G2 | **2FA ligado** na conta dona do Gist e **escopo do token = só `gist`** | Luciano | print das configurações (sem mostrar o valor do token) | D-029 (a, b), TÊMIS I4 |
| G3 | **Conta própria do Vinicius**, criada por ele, com senha exclusiva (não é conta criada pelo Luciano); maioridade confirmada. O OTP do cadastro vai para o log do `oracle-backend` e entra no expurgo (ou é aceito) | Vinicius/Luciano | declaração do Vinicius; o Heimdall confere na janela que há **uma** `accounts` nova e o login do dia (contagem) | D-036, TÊMIS B-3 |
| G4 | **`da1558d` implantado e V14 aplicada** nos `oracle-*` | **Hefesto** (o Heimdall não toca nos `oracle-*`) | saída de `flyway_schema_history` (versão 14 com sucesso), hash da imagem/commit em execução, `SELECT to_regclass('session_audit')` não nulo, health 200 pela URL pública | TÊMIS 4, S-026 |
| G5 | **Log de telemetria ativo**: uma requisição de teste a `POST /v1/telemetry/tokens` aparece em `br.malhaviva.telemetry.access`, sem coordenadas nem token | Hefesto + Heimdall (leitura do trecho do log) | linha `ts=… endpoint=… status=… latency_ms=… token_ref=…` | S-017.1 |
| G6 | **Túnel e Gist**: a URL no Gist é a do túnel que serve o `oracle-backend`; `tunnel.ps1`/`mv-tunnel` do PC desligados ou publicando a mesma URL; `GET {url}/v1/health` = 200 | Hefesto/Luciano; Heimdall mede | resposta do Gist + health 200 pela URL pública (PC) e do celular (print) | 01/12: o Gist apontava para o `mv-tunnel` local, **não** para o `oracle-tunnel-1` |
| G7 | **Linha de base** registrada (contagens antes do teste, para provar o expurgo depois) | Hefesto (consulta), Heimdall registra | contagens de `accounts`, `devices`, `consents`, `refresh_tokens`, `session_audit`, `train_events`, `telemetry_points` | Parte 4 |
| G8 | **Relógios**: horário automático no celular (print do Vini) e PC em BRT sincronizado | Vinicius/Heimdall | print; `w32tm /query /status` | C1/C3 por horário |
| G9 | **Expurgo combinado**, **na ordem da Parte 5** (E1 exportar → Vinicius apaga a conta → `purge-window -To` depois da exclusão), **sem dump prévio do banco inteiro** (ver E0) | Luciano/Hefesto | "OK, expurgo logo após" + decisão sobre o dump | D-036, TÊMIS B-3 |
| G11 | **Print de teste do menu Servidor** feito antes de sair; se sair preto (telas protegidas), o plano é foto de outro aparelho ou ditado de versão e URL | Vinicius | print ou foto/mensagem | TÊMIS (SecureScreen) |
| G12 | **Ensaio do expurgo de `train_events`**: o Hefesto demonstra o `purge-window` (incluindo `train_events`) numa **pilha descartável/local**, nunca nos `oracle-*`, e mostra contagem antes e depois | Hefesto | saída do ensaio (só contagens) | decisão do Luciano (02:11Z) |
| G10 | **DISPENSADO como pré-requisito de saída** (D-045, coordenação, modo automático do Luciano): a divergência de `policy_version` (`2026-11-25` no app × `beta-interno-0.2` no termo) **não bloqueia** e **a linha extra no termo foi dispensada**. Heimdall registra no relatório como **anomalia aberta** | Heimdall registra após o aceite | `SELECT policy_version FROM consents` | D-045, TÊMIS |

**Observação (G10).** Dispensado como pré-requisito (D-045). A divergência vai no relatório como **anomalia aberta** (aceita pela TÊMIS); não há linha extra no termo.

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
- **Lacuna** = intervalo entre envios aceitos > 10 s (registrar). **Classes (D-048, 02/12, aprovada pelo Luciano; antes: leve 10 a 30 s e relevante > 30 s):** **leve 10 a 60 s** (só registrar); **relevante > 60 s com o trem em movimento** (correlacionar com tela apagada, túnel, 4G, GPS). **Lacunas curtas perto de estação:** intervalos de 10 a 60 s **perto de estação, confirmados por `train_events` de parada** (`STATION_ARRIVAL`/`PAUSE_START` etc.), são **"parado por estação"** e não reprovam: o corte de 300 m do app retém os últimos 300 m e gera atraso natural de 25 a 40 s (CRITERIOS-ACEITE-v2, Mímir). **Não alterar o corte de 300 m por causa da métrica.** Não há `speed` no log: "provável parado" = lacuna ≤ 20 s que cai numa parada anotada pelo Vinicius (estação) ou num `PAUSE_START/PAUSE_END` de `train_events`.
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
| **C3-T** | Lacunas (temporal) | **(D-048)** Excluir os primeiros e últimos 2 min de cada viagem; **lacunas relevantes (> 60 s com o trem em movimento) sem causa externa comprovada = 0**; lacuna com falha de 4G ou de túnel **comprovada** fica como "4G"/"túnel" e não reprova; lacunas de 10 a 60 s perto de estação confirmada por `train_events` = "parado por estação" | log |
| **C3-E** | Lacunas (espacial) | **NÃO AVALIÁVEL** por padrão (sem geometria validada e `telemetry_points` sem uso). Só entra se o Luciano/Hefesto validarem as 3 condições do CRITERIOS v2 antes | CRITERIOS v2 |
| **C4** | Sessão | Em `session_audit`: `RESTORE`/`REFRESH` com `OK`; **nenhum** `REUSE`, `UNKNOWN`, `REVOKED`, `EXPIRED` não explicado; contagem coerente com `refresh_tokens`; **a tabela não tem IP nem token** (conferir colunas: `audit_id, event, device_id, result, occurred_at`) | `session_audit`, `refresh_tokens` |
| **C5** | Consentimento | 1 linha em `consents` (purpose `location`, não revogada durante a viagem), `consent_events` coerente, `policy_version` registrada (comparar com `beta-interno-0.2`, G10) | `consents` |
| **C6** | Privacidade do log | Amostra do log da janela **sem coordenadas, sem token, sem corpo**; só `token_ref` (8 hex) | log |
| **C7** | Eventos de trem | `train_events` seguem a ordem das estações do trajeto, no sentido certo, com tempos compatíveis com as paradas anotadas; registrar anomalias conhecidas (ARRIVAL e DEPARTURE no mesmo instante, `train_id` trocando, cluster no sentido oposto, estação sem evento) sem reprovar o teste | `train_events` |
| **C9** | Isolamento | Na janela, `accounts` e `devices` **só do Vinicius** (contagem = 1 conta nova, 1 dispositivo novo). Se aparecer outra conta/dispositivo (o `oracle-backend` roda com `MALHAVIVA_DEV_CAPTCHA=true` e o Gist é público, então qualquer um pode se cadastrar), o resultado é **INCONCLUSIVO**, não passa nem falha | `accounts`, `devices` (contagens) |
| **C9b** | Tokens efêmeros | Na janela, `POST /v1/telemetry/tokens` com 201 e `token_ref` distintos em `batches` 2xx (via `campo-consultas.ps1 -Modo log`): **esperado 1 ou 2**; excedente = **INCONCLUSIVO** | log |
| **C8** | Expurgo (abaixo) | Contagens pós-expurgo = linha de base; Gist reapontado/esvaziado; conta de teste, dispositivo e linhas de `session_audit` da janela removidos; evidência em arquivo | consultas pós |

**Abortar o teste se:** G2 a G9, G11 e G12 não estiverem todos OK (**G1 e G10 dispensados**, D-045); C0 falhar (sem dado em 10 min após "INICIEI") sem causa externa comprovada; health falhar > 10 min ou túnel não voltar em 10 min após reinício; qualquer pedido para mexer em `oracle-backend`/`oracle-db` fora do que o Luciano autorizou; o Vinicius pedir para parar (**revogação vale na hora**). Não improvisar correções: registrar a causa e encerrar.

---

## PARTE 5. Expurgo manual logo após o teste (S-027, executa o HEFESTO com o Luciano)

> **ATUALIZAÇÃO 02/12 08:20 BRT (decisão do Luciano, via coordenação): a conta do piloto de 25/11 é PRESERVADA.** O Vinicius entrou na conta antiga (nenhuma conta nova foi criada, **G3 NÃO ATENDIDO**). Portanto: **o Vinicius NÃO apaga a conta** (E5 cancelado); no expurgo **só se revoga o dispositivo novo da janela e se apaga a janela do teste** (`session_audit`, `train_events`, `telemetry_*` da janela). **Não há cadastro novo, então o E4b (OTP) não se aplica.** Ordem: E1 exportar → revogar o dispositivo novo (Hefesto, só o criado na janela) → `purge-window` (sem flag, padrão sem dump). O consentimento da conta do piloto não é apagado.


**O Heimdall não executa o expurgo nos `oracle-*`.** Ele (1) cobra a linha de base antes, (2) confere os resultados depois, com consultas só de leitura feitas pelo Hefesto ou autorizadas. O expurgo é da janela de tempo do teste (de "LIBERADO" até "TERMINEI" + 5 min), com **log** do que foi apagado (só contagens).

| Passo | O que | Quem | Evidência |
|---|---|---|---|
| **E0** | **Dump prévio**: **não** fazer `pg_dump` do banco inteiro antes do expurgo (contradiz o termo: retém dado pessoal). Usar `purge-window` **sem flag (padrão sem dump)**, depois do E1; se um dump for inevitável, **apagá-lo em até 24 h** e registrar a hora de criação e de exclusão | Hefesto/Luciano | decisão + registro |
| E1 | **(1º)** Exportar o que o relatório precisa (consultas 3.2 e log da janela, sem coordenadas, sem IP) para `docs/testes/evidencias-2026-12-02/` **antes** de apagar qualquer coisa | Hefesto entrega, Heimdall guarda | arquivos |
| E5 | ~~Conta de teste apagada pelo Vinicius~~ **CANCELADO** (decisão do Luciano, 08:20 BRT): a conta é a do piloto de 25/11 e é preservada. Em vez disso: **revogar o dispositivo novo da janela** (Hefesto), depois do E1 e antes do `purge-window` | Hefesto | contagem de `devices` antes × depois |
| E2/E3 | **(3º)** `purge-window` com **`-To` depois da exclusão da conta**: apagar `session_audit`, `telemetry_points`, `telemetry_nonces` e outros dados de posição da janela, e **`train_events` da janela** (decidido apagar; são derivados, sem identidade), com log (só contagens) | Hefesto | contagem antes/depois |
| E4 | ~~Revogar/apagar o dispositivo manualmente~~ **REMOVIDO** (a exclusão da conta já leva o dispositivo e as sessões; revogar antes quebraria o `DELETE /v1/me`) | , | , |
| E4b | **OTP do cadastro** no log do `oracle-backend`: o código vai para o log na criação da conta. **Entra no expurgo** (limpar/rotacionar o trecho do log da janela) **ou é aceito e registrado** com a data em que o log é descartado | Hefesto/Luciano | decisão + registro |
| E6 | **Gist**: reapontar para a URL definitiva ou **esvaziar** (D-029 d); confirmar com `GET` do raw | Luciano | resposta do raw |
| E7 | Confirmar a **retenção de 7 dias** nas variáveis do backend onde existirem (S-027) e **registrar a data limite** de quem sobrou | Hefesto | variável/valor, sem segredo |
| E8 | Conferir que **backups** e **logs do túnel** não retêm dado da janela além do prazo, ou registrar o prazo | Hefesto/TÊMIS | registro |
| E9 | Heimdall refaz as contagens (somente leitura) e compara com a linha de base | Heimdall (via Hefesto) | tabela antes × depois |

O arquivo de evidências só guarda **tempos e contagens**. Nenhum IP, nenhuma coordenada, nenhum nome, nenhum token.

---

## Relatório final (modelo)
1. Resultado por critério (C0 a C9) com PASSOU/FALHOU/INCONCLUSIVO/NÃO AVALIÁVEL e a causa.
2. Linha do tempo preenchida (3.1) e lista de **todos** os intervalos entre envios aceitos (dados brutos, só tempos).
3. Lacunas com causa provável (rotulada).
4. Anomalias, divergência de `policy_version`, achados de segurança/privacidade.
5. Expurgo: tabela antes × depois.
6. Recomendações para a ATENA. Termina com DECISÕES PENDENTES e PRÓXIMO PASSO.

## ESTADO DOS PORTÕES (atualizado 02/12 01:50 UTC = 22:50 BRT, a partir das respostas do Hefesto, commit `d1b0242`)
| Portão | Estado | Observação do Heimdall |
|---|---|---|
| G1 termo | **ACEITO PELO LUCIANO** | termo `beta-interno-0.2` como está, risco aceito, sem nova revisão (02:11Z). Maioridade confirmada. Falta só o "visto hh:mm" do Vinicius (passo simples). O texto ainda traz placeholders; **registrado como risco aceito, não como termo revisado** |
| G2 2FA e escopo do token do Gist | **ATENDIDO COM RISCO ACEITO** | **2FA: CONFIRMADO** (declaração do Luciano, sem print). **Escopo do token: é AMPLO (não só `gist`)**; a D-029(b) exigia só `gist`, e o Luciano **aceitou o risco por escrito** (02/12 02:03Z, repassado pelo coordenador). Registro: o risco é o Gist público poder ser reescrito por quem tenha o token (redirecionamento de dados); mitigação: expurgo do Gist (E6) e o host fixo do app (`*.trycloudflare.com`) |
| G3 conta própria do Vinicius, senha exclusiva | NÃO VERIFICADO | o Vinicius cria no app (TÊMIS B-3); ver nota "login" abaixo |
| G4 `da1558d` + V14 nos `oracle-*` | **OK** (Hefesto) | imagem do commit `b770f23` com `backend/` idêntico ao `da1558d`; Flyway 14 sem falhas; `session_audit` existe; health 200 pela URL pública |
| G5 log de telemetria | **OK** (Hefesto) | linha de teste de `POST /v1/telemetry/tokens`, 201, sem coordenada nem token |
| G6 túnel e Gist | **OK no PC; falta o print do health no celular** | Gist repontado às 01:41:08Z para o `oracle-tunnel-1` (`pharmaceutical-scale-stylish-class.trycloudflare.com`), health 200; `tunnel.ps1` e `mv-tunnel` parados; URL antiga responde 530. O print do Vinicius deve ser da **URL atual do Gist** (o Heimdall manda o endereço na hora) |
| G7 linha de base | **FEITA 01:38Z, REFAZER na hora** | contagens: `accounts` 2 (1 ativa, 1 excluída), `devices` 5 (1 revogado), `consents` 1, `consent_events` 3, `refresh_tokens` 23, `session_audit` 3, `train_events` 72, `telemetry_points` 0, `telemetry_nonces` 0, `access_logs` 8, Flyway 14. **O Hefesto refaz imediatamente antes do LIBERADO** (`campo-consultas.ps1 -Modo baseline`) |
| G8 relógios | NÃO VERIFICADO | Vinicius (print) e PC |
| G9 expurgo combinado | PARCIAL | S-027 pronta para `telemetry_points`, `train_events` e `session_audit`; conta: o Vinicius apaga pelo app; **ordem corrigida (Parte 5) e dump prévio proibido (E0)**; falta o Hefesto confirmar sem flag (padrão sem dump) |
| G10 `policy_version` | **DISPENSADO como pré-requisito (D-045)** | divergência (`2026-11-25` no app × termo `beta-interno-0.2`) segue como **anomalia aberta**, só no relatório; sem linha extra no termo |

**Notas.**
- **Login.** O app do Vinicius guarda a sessão do servidor local de 01/12 (refresh que o `oracle-backend` não conhece). Ao falar com o `oracle-backend`, o esperado é o **primeiro refresh dar `UNKNOWN` em `session_audit` e o app pedir login**. Isso **não é falha**: o Vinicius entra com a conta de teste (passo 8 da Parte 1). O `oracle-db` já tem dados do piloto de 25 e 26/11 (1 conta ativa, 72 `train_events`): o relatório deve **separar** o que é da janela do teste.
- **Reinício do túnel (C1).** O Hefesto tem `oracle-tunnel-gist.ps1 -Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL` (reinicia só o `oracle-tunnel-1`, confere health pela URL pública e republica o Gist). **Regra de T0 (conservadora): a marca `gist_raw_estavel_3_leituras_seguidas`**, porque o raw do Gist fica até ~25 s com leituras antigas depois de publicar (esperado até ~70 s do reinício até o Gist estável). Só reinicia **depois do teste iniciado e do aviso do Heimdall**. O G6b fica **atendido** (o script republica o Gist).
- **Ferramenta de consulta:** `scripts/pilot/campo-consultas.ps1` (somente leitura; o Hefesto executa): `-Modo baseline`, `-Modo janela -Ini -Fim`, `-Modo log -Ini -Fim` (já lista os intervalos brutos, lacunas leves e relevantes e a verificação de privacidade). Horários em UTC.

## DECIDIDO (Luciano, via Dantas, 02/12 01:34 UTC = 01/12 22:34 BRT)
1. **Reinício do túnel do `oracle`: autorizado uma vez**, só para o C1. Quem reinicia é o **Hefesto/Luciano**, não o Heimdall (o Heimdall só mede T0). *Ressalva G6b abaixo.*
2. **Consultas e log nos `oracle-*`: HEFESTO executa** e entrega os resultados (sem coordenadas, sem IP).
3. **Trajeto de 02/12: o Vinicius vem de Realengo, sentido Santa Cruz** (K = 1). *(Corrige a proposta anterior, que era o sentido inverso.)* O reteste completo Santa Cruz → Central fica para depois de 10/12.
4. **TÊMIS revisa** este roteiro (hash do commit enviado).

**G6b (novo portão, alerta do Heimdall).** O `oracle-tunnel-1` é túnel rápido: a URL **muda a cada reinício**, e o `tunnel.ps1` só vigia o `mv-tunnel` do PC. Se o Hefesto reiniciar o `oracle-tunnel-1`, **ninguém republica o Gist** e o app não tem como achar a URL nova, e o C1 falharia **por desenho**, não por culpa do app. Antes de autorizar o reinício, o Hefesto/Luciano precisam dizer **como o Gist será atualizado** (script ou passo manual) e em quanto tempo; esse tempo entra em T0 ("o Gist já tem a URL nova"). Sem esse mecanismo, o C1 fica NÃO AVALIÁVEL (adiado, não reprova).

## DECIDIDO PELO HEIMDALL (delegação do Dantas, 02/12 01:48 UTC; revogável pelo Luciano/TÊMIS)
1. **Conta de teste: NOVA e própria do Vinicius** (ele cria, com a senha dele; não é conta criada pelo Luciano), distinta da do piloto de 25/26/11, para o expurgo não apagar histórico do piloto. (TÊMIS B-3)
2. **Expurgo da conta: o Vinicius apaga pelo app** (E5), **depois do E1 e antes do `purge-window`** (DELETE /me exige refresh ativo; a cascata leva dispositivo e refresh). Não há E4 manual. Motivo: a senha não sai da mão dele, usa função que o app 0.1.8 já tem e que é o direito do titular; evita SQL novo em produção.
3. **`train_events` da janela: apagar** (E3), depois de exportados os agregados (E1). Linha de base e de saída mostram a diferença.
4. **`policy_version`: divergência só como anomalia aberta** (aceita pela TÊMIS); **G1 e G10 fora dos pré-requisitos** (D-045): não há linha extra no termo e o G1 não bloqueia a saída.
5. **Trajeto:** Realengo → Santa Cruz (decisão do Luciano, item acima). Tolerância: se o Vinicius não completar, vale até onde for.

## DECISÕES PENDENTES
1. ~~G6b~~ **Atendida:** `oracle-tunnel-gist.ps1` republica o Gist; T0 = marca `gist_raw_estavel_3_leituras_seguidas`.
2. **Luciano:** G1, G2 e G3 (termo com a linha da `policy_version`, 2FA e escopo do token, conta de teste nova): sem eles **ninguém sai**.
3. **TÊMIS/Luciano:** veto ou aceite das decisões 1 a 4 acima (conta nova, Vinicius apaga, `train_events` apagados, divergência com nota no termo).
4. **TÊMIS:** revisão do roteiro e do termo (controlador, contato, prazo preenchidos).

## PRÓXIMO PASSO
Hefesto refaz a linha de base (G7) imediatamente antes do LIBERADO; Luciano fecha G1 a G3 e as decisões 2 e 3; Vinicius manda o print do health em 4G da URL atual do Gist (G6); só então o Heimdall diz **LIBERADO**.
