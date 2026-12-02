# Checklist da manhã, campo de 02/12 (Heimdall)

Base: roteiro `docs/testes/2026-12-02-roteiro-campo-vini.md` (portões, critérios C0 a C9, expurgo). Este arquivo só ordena a manhã. Sem dado pessoal, sem PDF.
**Âncora de tempo:** `H` = hora combinada em que o Vinicius estará **dentro da estação de Realengo**, pronto para iniciar. Todos os horários abaixo são relativos a `H`. Scripts do Hefesto usam **UTC** (BRT = UTC − 3 h).
**Regra de ouro:** medir só por `train_events`, `consents`, `refresh_tokens`, `session_audit` e log `br.malhaviva.telemetry.access`. Nunca por `telemetry_points`.

## 0. Quem faz o quê (resumo)
| Depende do **Luciano** | Depende do **Vinicius** |
|---|---|
| Combinar `H`; estar disponível para veto/decisão; confirmar que o Gist e o token estão como aceitos (G2) | Estar com o APK 0.1.8 e 4G; criar a **própria** conta com senha exclusiva; print do health em 4G pela URL atual; (opcional) "visto hh:mm" do termo |
| Autorizar o **único** reinício do túnel no momento certo (já autorizado; confirmar na hora) | Ir a Realengo; iniciar e parar o compartilhamento **dentro da estação**; anotar horários e quedas de sinal |
| Decidir se aceita o resultado "amostra única" do C1 (1 reinício) | Apagar a conta no app **só quando o Heimdall mandar** |

## 1. H − 90 min: preflight do servidor (Hefesto; eu leio)
Responsável: **Hefesto**, com `scripts/pilot/preflight-campo.ps1` (somente leitura; em criação). Eu confiro o resultado, não rodo nada nos `oracle-*`.
- [ ] Containers `oracle-backend`, `oracle-tunnel`, `oracle-db` de pé (sem reinício inesperado).
- [ ] Flyway na versão **14**, 0 falhas; `session_audit` existe; imagem em execução é a do `da1558d` (G4).
- [ ] `GET {URL do Gist}/v1/health` = 200 (G6, lado do PC).
- [ ] **Gist aponta para a URL do `oracle-tunnel-1`**; `tunnel.ps1` e `mv-tunnel` parados (G6).
- [ ] Log `br.malhaviva.telemetry.access` ativo (G5).
- [ ] **Preflight do Gist/túnel com `-DryRun -AceitarTokenAmplo`** (`oracle-tunnel-gist.ps1`): ensaia a achada da URL e o health, **sem gravar nada**; manter essa flag no preflight da manhã.
- [ ] **G12:** ensaio do expurgo de `train_events` (`purge-window`) numa pilha descartável, com contagem antes e depois.
- [ ] **Gist, linha de base do histórico (eu mesmo, API pública, somente leitura):** hoje (02/12 ~02:45Z) são **5 revisões, todas de `dantas-cloud-18`** (a última, 01:41:03Z). Registrar a contagem na hora.
  ```powershell
  Invoke-RestMethod 'https://api.github.com/gists/b204155adf4433c663783be8396100d0/commits' -Headers @{'User-Agent'='heimdall-teste'} | % { "{0} {1}" -f $_.committed_at, $_.user.login }
  ```
- [ ] **Eu inicio o monitor de health** (PC, somente leitura), que também marca o T0 do C1:
  ```powershell
  powershell -NoProfile -File docs\testes\ferramentas\health-monitor.ps1 -Out <pasta-fora-do-repo>\health-campo.csv
  ```
- [ ] Relógio do PC em BRT sincronizado (`w32tm /query /status`) (G8).

**Se qualquer item falhar:** o Vinicius não sai (teste adiado, não reprovado). Registrar o item e a causa.

## 2. H − 75 min: mensagem pronta para o Vinicius (copiar e enviar)
> Bom dia, Vini! Hoje é o teste do app. Siga na ordem e **me mande um print em cada passo**:
> 1. Confirme que o app é a versão **0.1.8** (segure o dedo no título da tela "Entrar" até abrir o menu "Servidor"; **não toque em "Salvar" nem em "Restaurar padrão"**). Se o print sair preto, tire uma foto do celular com outro aparelho ou me diga a versão e o endereço por escrito.
> 2. Ligue a **hora automática**, a **localização "o tempo todo"** (precisa) e deixe o app **sem restrição de bateria**. Desligue o Wi-Fi e use só o **4G**. Carregue o celular.
> 3. **Crie a sua própria conta** no app, com uma senha que você não usa em nenhum outro lugar (não me mande a senha). O código de cadastro vai para o servidor, é normal.
> 4. Leia o termo e, se quiser, me mande **"visto hh:mm"** (opcional). Na tela de consentimento de localização, aceite e **tire um print**.
> 5. No navegador do celular, abra o endereço que eu vou te mandar (health) e tire um **print inteiro com o relógio**.
> 6. Vá para **Realengo**. **Só saia depois que eu responder "LIBERADO".**
> 7. **Dentro da estação de Realengo**, antes do trem partir, abra o app, toque em **Compartilhar** e me mande **"INICIEI hh:mm"**.
> 8. Durante a viagem: anote a hora de cada estação onde o trem parar e qualquer **queda de sinal** ("sem sinal das hh:mm às hh:mm"). Não force-feche o app nem mexa em configuração. Se algo der errado, **me avise, não tente consertar**.
> 9. **Dentro da estação de Santa Cruz**, toque em **Parar** e me mande **"TERMINEI hh:mm"**, com um print.
> 10. **Não apague a conta ainda.** Eu aviso quando for a hora.

## 3. H − 60 a H − 45 min: portões e LIBERADO
- [ ] Recebi os prints e as mensagens do Vinicius: versão 0.1.8 (ou foto/ditado), 4G sem Wi-Fi, horário automático, localização, bateria, **consentimento**, **"visto hh:mm"**, **health em 4G da URL atual do Gist** (G6, G8, G11).
- [ ] **G3:** o Hefesto confirma (contagem) que há **uma** conta nova e um dispositivo novo do Vinicius.
- [ ] **Mando o endereço de health atual ao Vinicius** (ele já pediu o print, passo 5).
- [ ] **Pedido ao Hefesto (imediatamente antes do LIBERADO):** *"Hefesto, refaça a baseline G7 agora (`campo-consultas.ps1 -Modo baseline`) e me mande as contagens."* Só depois da baseline eu digo LIBERADO. Qualquer cadastro ou login muda os números.
- [ ] Conferir G2 (aceito com risco), G9 e G12 no roteiro. **G1 e G10 estão dispensados como pré-requisito (D-045)**; a divergência de `policy_version` vai só como anomalia aberta no relatório.
- [ ] **LIBERADO** ao Vinicius (mensagem curta). Anoto a hora.

## 4. H − 15 a H + fim da viagem: coleta
- **H:** Vinicius inicia dentro da estação. **H + 1 min:** peço ao Hefesto `campo-consultas.ps1 -Modo log` (janela curta) para confirmar o **primeiro `POST /v1/telemetry/batches` 2xx em até 60 s** (C0). Sem dado em 10 min = abortar.
- **A cada estação:** o Vinicius manda "ESTAÇÃO nome hh:mm" (ou anota). Eu confronto depois com `train_events`.
- **Health 4G:** pedir ao Vinicius mais um print do health com o relógio **no meio** e **no fim** (C2).
- **Queda de sinal / tela apagada:** ele avisa com horário; eu registro (evidência para C1 e C3).
- **Reinício único do túnel (C1), por volta de `H + 15 min`, num trecho estável (trem em movimento, sem queda de sinal nos últimos 5 min):**
  1. Eu aviso o **Vinicius**: *"Vou reiniciar o servidor de teste agora; não faça nada, só anote se o app mostrar erro."*
  2. Eu aviso o **Hefesto/Luciano** e anoto a hora do pedido.
  3. **Hefesto executa** `oracle-tunnel-gist.ps1 -Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL -AceitarTokenAmplo` (**obrigatório**: não há `GH_TOKEN` de escopo `gist`, só o token amplo, cujo risco foi aceito, D-041) (reinicia só o `oracle-tunnel-1`, confere o health pela URL pública e republica o Gist).
  4. **T0** = marca `gist_novo_estavel_3` (do meu monitor) e a `gist_raw_estavel_3_leituras_seguidas` (do script do Hefesto); usar a mais tardia. **T1** = primeiro `batches` 2xx depois (log). **T4G** = fim de qualquer queda de 4G **comprovada** que cubra o T0.
  5. Resultado do C1: tempo = T1 − máx(T0, T4G); ≤ 3 min = PASSA. **Com um só reinício, o C1 sai como "amostra única": indicativo, não aprovação definitiva** (a regra v2 pede 2 de 3).
- Abortar se: health falhar > 10 min; túnel não voltar em 10 min após o reinício; qualquer pedido para mexer em `oracle-backend`/`oracle-db` fora do combinado; o Vinicius pedir para parar (vale na hora).

## 5. Fim do teste (ordem obrigatória)
1. Vinicius **para dentro da estação** de Santa Cruz e manda "TERMINEI hh:mm" com print.
2. **E1, exportar primeiro (Hefesto):** `campo-consultas.ps1 -Modo janela -Ini <UTC> -Fim <UTC> -OutDir docs\testes\evidencias-2026-12-02` e `-Modo log` na mesma janela (de **LIBERADO** até **TERMINEI + 5 min**). Eu guardo os arquivos (só tempos e contagens, sem IP nem coordenadas).
3. **Eu confiro** o que preciso para o relatório (C0 a C9) **antes** de apagar nada.
   **C9b (conferir agora):** com `campo-consultas.ps1 -Modo log` na janela, contar `POST /v1/telemetry/tokens` com **201** e os **`token_ref` distintos** em `batches` 2xx. **Esperado: 1 ou 2.** Excedente = **INCONCLUSIVO** (indica outro cliente ou reuso inesperado; o `oracle` roda com captcha de dev e o Gist é público).
4. **Conta do piloto de 25/11 PRESERVADA (decisão do Luciano, 08:20 BRT): o Vinicius NÃO apaga a conta.** O Hefesto **revoga só o dispositivo novo da janela** (depois do E1, antes do `purge-window`) e confere por contagem. Sem cadastro novo, não há OTP a limpar (E4b não se aplica).
5. **`purge-window` (Hefesto), depois da revogação do dispositivo:** com `-To` (fim da janela) e **sem flag (padrão sem dump)** (E0: sem dump do banco inteiro; se houver dump, apagar em até 24 h e registrar). Apaga `session_audit`, `telemetry_points`, `telemetry_nonces` e **`train_events` da janela**, com log (só contagens).
6. **OTP do cadastro no log do `oracle-backend`** (E4b): limpar o trecho da janela ou aceitar e registrar a data de descarte do log.
7. **Gist (E6, Luciano/Hefesto):** reapontar para a URL definitiva ou esvaziar; conferir o raw.
8. **Histórico do Gist (eu, somente leitura):** rodar o mesmo comando do item 1 e comparar com a linha de base (5 revisões, todas de `dantas-cloud-18`). Esperado: **+1** pelo reinício do túnel (republicação) e **+1** pelo E6. **Qualquer revisão de outro autor, ou fora desses horários, torna o resultado INCONCLUSIVO** (o Gist é público e o `oracle` roda com captcha de dev).
9. **E9, contagens finais (Hefesto → eu):** comparar com a baseline G7. Divergência = registrar e pedir explicação.
10. Parar o monitor de health e guardar o CSV (sem IP).

## 6. Relatório e fechamento
- Resultado por critério C0 a C9 (PASSOU / FALHOU / INCONCLUSIVO / NÃO AVALIÁVEL), linha do tempo, **todos** os intervalos entre envios aceitos, lacunas com causa rotulada, anomalias (divergência de `policy_version`, token de escopo amplo, dados do piloto na mesma base), expurgo antes × depois.
- Salvar em `docs/testes/2026-12-02-resultado-campo.md`, com commit e push em `feat/mapa-3d-motion`, sem dado pessoal.

## DECISÕES PENDENTES
1. **Luciano:** combinar `H` e confirmar a disponibilidade dele para a manhã (reinício do túnel e vetos).
2. **Luciano:** aceitar que o C1 saia como "amostra única" (1 reinício) ou autorizar até 3.
3. **Hefesto:** entregar `preflight-campo.ps1` e o ensaio G12; confirmar que o padrão é sem dump e o tratamento do log do OTP.
4. **Vinicius:** confirmar o horário `H` e que terá 4G e o APK 0.1.8.
5. **TÊMIS:** revisar este checklist e o roteiro.

## PRÓXIMO PASSO
Luciano e Vinicius combinam `H`; o Hefesto roda o preflight em `H − 90 min`; eu mando a mensagem ao Vinicius em `H − 75 min` e só digo LIBERADO depois da baseline G7.
