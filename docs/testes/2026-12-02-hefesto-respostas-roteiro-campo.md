# Respostas do Hefesto ao roteiro de campo de 02/12 (Heimdall, `b308620`)

Responsável: Hefesto. 2026-12-01, 22:40 BRT (2026-12-02 01:40 UTC). Só aferição e preparo: **não reiniciei o túnel, não executei expurgo e não alterei o Gist.** Dado real não foi copiado: só contagens e horários.

## ATUALIZAÇÃO 2026-12-02 01:41 UTC (22:41 BRT): Gist repontado para o oracle (autorizado pelo Luciano)
Executado na ordem pedida, sem reiniciar o `oracle-tunnel-1`, sem apagar nada e sem tocar no `oracle-db`:
1. **Conteúdo do Gist ANTES (guardado para reversão):** `{"updatedAt":"2026-12-01T18:37:43Z","baseUrl":"https://transcript-nails-shoe-years.trycloudflare.com"}`
2. **Gist repontado** (`scripts/pilot/oracle-tunnel-gist.ps1`, health 200 validado antes de publicar). **Conteúdo agora:** `{"updatedAt":"2026-12-02T01:41:08Z","baseUrl":"https://pharmaceutical-scale-stylish-class.trycloudflare.com"}`. Para voltar atrás: gravar o conteúdo de "ANTES" no `config.json` do Gist.
3. **Health pela URL lida do Gist:** `GET https://pharmaceutical-scale-stylish-class.trycloudflare.com/v1/health` = 200 `{"status":"ok"}`.
4. **Só depois:** parei o `tunnel.ps1` (PID 10492) e o container `mv-tunnel` (`docker stop`; o container continua existindo, parado). A URL antiga (`transcript-nails-shoe-years`) agora responde 530. O servidor antigo da 8080 e a pilha S-025 (8081) seguem de pé e intactos (health 200); `oracle-tunnel-1` e `oracle-db-1` sem reinício (`StartedAt` de 2026-12-01T18:08:02Z, 0 reinícios).

**Achado que muda a estimativa de T0 do C1:** o raw do Gist é **eventualmente consistente**. Publiquei às 01:41:09Z; a primeira leitura já trazia a URL nova, mas as leituras seguintes ainda trouxeram a **antiga até 01:41:34Z** (cerca de 25 s), mesmo com um parâmetro novo a cada tentativa; a partir de 01:41:36Z, 7 de 7 leituras trouxeram a nova. Então o tempo "reinício até o Gist ter a URL nova" é **20 a 40 s para publicar mais até cerca de 30 s para o raw estabilizar: esperado até cerca de 70 s**. Corrigi o `oracle-tunnel-gist.ps1`: o T0 agora só vale depois de **3 leituras seguidas** com a URL nova (marca `gist_raw_estavel_3_leituras_seguidas`), e a primeira leitura nova é registrada à parte. Para o C1 o Heimdall deve usar essa marca como T0 conservador.

**G6 agora:** Gist aponta para o oracle e `GET /v1/health` = 200 pela URL pública, lido do PC: **OK**. Os `tunnel.ps1`/`mv-tunnel` estão parados: **OK**. **Falta o print do health no celular do Vinicius** (item do portão) e o Luciano confirmar a decisão sobre a conta de teste e a `policy_version`, que continuam com ele.

## ATUALIZAÇÃO 2026-12-02 02:15 UTC (23:15 BRT): parecer da TÊMIS e decisões delegadas
- **G2 (token do Gist), divulgação:** o `oracle-tunnel-gist.ps1` que repontou o Gist às 01:41Z usou o **token do login do `gh`** (escopos `gist`, `read:org`, `repo`, `workflow`), não um token só de `gist` como pede a D-029 (b). O mesmo vale para o `tunnel.ps1` que rodou até 01:41Z (recebia o token do `gh` por variável de ambiente só do processo) e para a criação do Gist. **Corrigi o script:** agora ele exige `GH_TOKEN` só com escopo `gist` e só usa o login do `gh` com `-UseGhLogin` (exceção consciente). **Não criei nem ampliei token.** **Resolvido às 02:17 UTC (D-041):** o Luciano aceitou por escrito o risco do token do login do `gh`; o script usa `GH_TOKEN` (só `gist`) com prioridade e, sem ele, o login do `gh` apenas com o parâmetro explícito `-AceitarTokenAmplo`, registrando o risco aceito em log. O C1 deixa de ficar sem credencial.
- **Expurgo (ordem nova):** exportar, o Vinicius apagar a conta no app, depois `purge-window.ps1` com `-To` após a exclusão; **sem E4 manual**. **Sem dump prévio por padrão** (`-WithDump` só com prazo de 24 h para apagar o arquivo, registrado). A conta por SQL (`purge-account.ps1`) é só o plano B, testado e não executado. Detalhes e testes (inclusive o ensaio B-4 de `train_events`): `2026-12-02-s027-retencao-7d.md`.
- **`policy_version`:** divergência aceita como anomalia registrada (decisão do coordenador por delegação do Luciano), sem mexer no servidor do oracle. Por pedido da TÊMIS, o backend da branch passou a aceitar uma lista de versões anteriores na transição (`MALHAVIVA_POLICY_VERSIONS_ACCEPTED`, vazia por padrão), com teste; **não foi implantado no oracle**.

## Respostas diretas (texto das 22:40 BRT; o item 1 foi superado pela atualização acima)
1. **Qual backend o APK 0.1.8 alcança amanhã?** **Antes da atualização acima: o servidor antigo da porta 8080 do PC (build da V13, banco local), não o `oracle-backend`.** Caminho: Gist → `https://transcript-nails-shoe-years.trycloudflare.com` (container `mv-tunnel`) → `localhost:8080`. A URL embutida no APK (`unwrap-vampire...`) já morreu; o app só acha servidor pelo Gist. Para cair no `oracle-backend` (onde está o deploy da S-026), o Gist precisa ser repontado para `https://pharmaceutical-scale-stylish-class.trycloudflare.com` (a URL atual do `oracle-tunnel-1`). **Não fiz isso:** a ordem anterior foi manter túnel e Gist como estão. Preciso de autorização explícita (portão G6 abaixo).
2. **Reinício do `oracle-tunnel-1` e republicação do Gist.** Script pronto: `scripts/pilot/oracle-tunnel-gist.ps1`. Com `-Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL` ele reinicia só o `oracle-tunnel-1`, espera a URL nova no log, confirma `GET /v1/health` = 200 pela URL pública, republica o Gist e confere que o raw já mostra a URL nova, imprimindo cada marca de horário. Essa última marca é o **T0 do C1** ("Gist já tem a URL nova"). Sem `-Restart` publica a URL atual (usado uma vez para apontar o Gist ao oracle); com `-DryRun` só ensaia (ensaiei agora: URL achada e health 200 em cerca de 0,7 s, sem gravar nada).
   - **Tempo esperado** do comando de reinício até o Gist ter a URL: **cerca de 20 a 40 s**. Medida real só existe para o `mv-tunnel` (23 s em 01/12); para o `oracle-tunnel-1` **não medi** porque não posso reiniciá-lo antes do aviso.
   - **No app:** a recuperação depende da próxima chamada que falhar (o envio é a cada 5 s) e do intervalo mínimo de 5 s entre buscas do Gist: **esperado alguns segundos depois do T0**, por leitura do código e testes unitários; **não medido em aparelho**. O SSE de trens só pega a URL nova na reconexão.
   - Quem roda: eu ou o Luciano, no PC, com a credencial `gh` já logada (nunca impressa).
3. **`policy_version` que o app 0.1.8 grava: `2026-11-25`** (`AuthInput.kt:35`, constante `POLICY_VERSION`, igual na tag `v0.1.8`). O backend também usa `2026-11-25` por padrão (`AuthConfig.kt:27`), e as linhas de `consents` e `consent_events` do piloto (de 25/11) têm `2026-11-25`. O termo diz `beta-interno-0.1`: **divergência confirmada (G10)**. Atenção: **não dá para alinhar mudando só o servidor**: se `MALHAVIVA_POLICY_VERSION` do backend virar `beta-interno-0.1`, o app 0.1.8 (que manda `2026-11-25`) recebe 409 `policy_version_mismatch` e **não consegue dar o consentimento**. Alinhar exige novo APK; fora do escopo.

## Portões G4 a G7
| Portão | Estado | Evidência |
|---|---|---|
| **G4** `da1558d` implantado e V14 aplicada | **OK** | Imagem em execução `sha256:19d2485122ea12917814dd34b2caca7ae6576256bb4ee7541e2af7501ef051f4` (criada 2026-12-02T01:31:01Z), construída do commit `b770f23` com `backend/` idêntico ao `da1558d`. `flyway_schema_history`: última versão **14**, 0 falhas; `session_audit` existe; `GET /v1/health` pela URL pública = 200. Detalhes em `2026-12-02-s026-deploy-oracle.md` |
| **G5** log de telemetria ativo | **OK** | Uma chamada de teste a `POST /v1/telemetry/tokens` pela URL pública (HTTP 201) gerou: `ts=2026-12-02T01:38:27.791195963Z endpoint="POST /v1/telemetry/tokens" status=201 latency_ms=45 token_ref=null reason=""`. Sem coordenada e sem token (verificação automática: 0 e 0). `token_ref=null` é normal no endpoint de tokens (não há bearer) |
| **G6** túnel e Gist | **OK no PC; falta o print do celular** (ver a atualização no topo: Gist repontado para o oracle às 01:41Z, health 200 lido do Gist, `tunnel.ps1` e `mv-tunnel` parados) | (Texto das 22:40, superado:) O Gist apontava para o `mv-tunnel` (servidor da 8080), não para o `oracle-tunnel-1`. Para ficar OK: (1) autorizar repontar o Gist para a URL do oracle (`.\scripts\pilot\oracle-tunnel-gist.ps1`); (2) autorizar parar o `tunnel.ps1` e o `mv-tunnel` (senão o `tunnel.ps1` pode sobrescrever o Gist se o `mv-tunnel` reiniciar); (3) conferir health 200 pela URL pública no PC e no celular (print). Nada disso foi feito |
| **G7** linha de base | **OK (refazer na hora)** | `docs/testes/evidencias-2026-12-02/baseline-20261202-013826.txt` (só contagens): `accounts` 2 (1 ativa e 1 excluída, o túmulo da minha conta sintética), `devices` 5 (1 revogado), `consents` 1, `consent_events` 3, `refresh_tokens` 23, `session_audit` 3 (as minhas do teste do deploy), `train_events` 72, `telemetry_points` 0, `telemetry_nonces` 0, `access_logs` 8, Flyway 14. **Refazer imediatamente antes do "LIBERADO"**, porque qualquer cadastro ou login muda os números |

## Consultas prontas
`scripts/pilot/campo-consultas.ps1` (**somente leitura**, no `oracle-db` e nos logs do `oracle-backend`; testado hoje nos três modos):
- `-Modo baseline`: contagens do G7.
- `-Modo janela -Ini <UTC> -Fim <UTC>`: as consultas (a) a (e) da Parte 3.2 do roteiro, mais a contagem de `session_audit` por evento e resultado e a conferência de que a tabela não tem IP nem token. Nada com IP: `access_logs` não é consultado.
- `-Modo log -Ini <UTC> -Fim <UTC>`: extrai `br.malhaviva.telemetry.access` da janela; conta por endpoint e status, por motivo; calcula os intervalos entre envios aceitos (`batches` 2xx) com lacunas leves (10 a 30 s) e relevantes (acima de 30 s) e lista os intervalos brutos (só horário BRT, intervalo e `token_ref`); confere privacidade (coordenadas, token, cabeçalhos: esperado 0 e 0).
- `-OutDir docs\testes\evidencias-2026-12-02` grava o resultado em arquivo.
- Horários em UTC (BRT = UTC − 3 h).

## Expurgo (Luciano decidiu: apagar `train_events` da janela e a conta de teste)
- `scripts/pilot/purge-window.ps1` (S-027) já apaga `telemetry_points`, `train_events` e `session_audit` da janela, com log e dump prévio. **Falta cobrir a conta de teste** (e seu dispositivo, `refresh_tokens` e `consents`): o script não faz isso, porque exclusão de conta é do titular (`DELETE /v1/me`). Opções: o Vinicius ou o Luciano apagar pelo app; ou eu rodar `DELETE /v1/me` com a senha da conta de teste (a senha é do Luciano/Vinicius; **eu preciso que ela me seja passada na hora**); ou uma etapa SQL de exclusão da conta, que eu escreveria e testaria só na pilha local.
- **Não executei expurgo nenhum.** Só executo depois do teste e do aviso do Heimdall.

## O que não foi verificado
G1 (termo), G2 (2FA e escopo do token do Gist), G3, G8, G9: **não verificados por mim**.

## DECISÕES PENDENTES
1. ~~Autorizar repontar o Gist e parar o `tunnel.ps1`/`mv-tunnel`~~ **Feito (autorizado pelo Luciano, 22:40 BRT).** Falta só o print do health no celular do Vinicius.
2. **Luciano:** como apagar a conta de teste no expurgo (pelo app, por `DELETE /v1/me` com a senha, ou por SQL que eu escrevo)?
3. **TÊMIS/ATENA:** aceitar a divergência de `policy_version` (`2026-11-25` no app 0.1.8 contra `beta-interno-0.1` no termo), já que só um novo APK a corrige?

## PRÓXIMO PASSO
Com a autorização da decisão 1, eu repontar o Gist para o oracle, conferir o health pelo PC, refazer a linha de base e avisar o Heimdall para o "LIBERADO". O reinício do túnel (C1) só depois do teste iniciado e do aviso do Heimdall.
