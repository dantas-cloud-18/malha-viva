# S-026: deploy do backend da S-017 no piloto (`oracle-*`)

Responsável: Hefesto. Executado em 2026-12-01, 22:30 a 22:35 BRT (2026-12-02 01:30 UTC). Autorização: S-026 aprovada pelo Luciano, repassada pela ATENA (a ordem anterior de parar o túnel e esvaziar o Gist foi **cancelada**: túnel e Gist ficam como estão para o campo de amanhã). Sem merge. Só dados sintéticos criados por mim e removidos; nenhum dado real foi lido ou copiado para este arquivo.

## Resultado
**O backend do piloto agora roda o código `da1558d` (S-017), com a V14 aplicada, e a URL pública do túnel não mudou.** Nada falhou; não houve rollback. Ressalva importante sobre o caminho do APK 0.1.8 logo abaixo.

## Antes
- Containers: `oracle-backend-1` (imagem `oracle-backend`, criada em 2026-11-26), `oracle-tunnel-1` (`cloudflare/cloudflared:2025.11.1`) e `oracle-db-1` (`imresamu/postgis:17-3.5`, healthy), todos de pé há 7 h.
- Banco (só contagens): Flyway na versão 13; `accounts` 1; `devices` 5; `telemetry_points` 0; `train_events` 72; `access_logs` 6; `session_audit` inexistente.
- Baseline: `GET https://pharmaceutical-scale-stylish-class.trycloudflare.com/v1/health` = 200.

## Backup e rollback
- **pg_dump completo** do `oracle-db-1` (formato custom), guardado **fora do repositório**: `C:\Users\Usuario\malhaviva-backups\oracle-pre-s026-20261201-222958.dump`, 117,7 KB, SHA-256 `E3C3BE56C5FC3262716CFED351FAF45D6005608F3F97647ADA51B0B427990ABE`. O sumário foi lido com `pg_restore -l` (212 itens). **Não fiz restauração desse dump**; só provei que o arquivo é legível. Contém dado real do piloto: **nunca commitar**. O arquivo temporário dentro do container foi apagado.
- **Rollback da imagem:** a imagem anterior ficou tagueada como `oracle-backend:pre-s026` (id `sha256:b1b447f1af1c155e5e415f103529d31a7b4a4fb78f0b99b410f3add17ae1dd9a`).
- **Rollback testado em banco já na V14:** subi a imagem antiga (`pre-s026`) num container descartável contra um banco com a V14 (o da pilha S-025, não o do piloto). Ela iniciou normalmente: "Schema public has a version (14) that is newer than the latest available migration (13)" como aviso, "No migration necessary", "Application started". Ou seja, voltar o código não exige desfazer a V14 (tabela aditiva).
- **Procedimento de rollback (se for preciso):**
  1. `docker tag oracle-backend:pre-s026 oracle-backend:latest`
  2. recriar só o backend, **sem** `--build`: `docker compose -p oracle -f <infra\oracle\docker-compose.yml> -f <infra\oracle\docker-compose.tunnel.yml> --env-file <infra\oracle\.env do checkout principal> up -d --no-deps backend`
  3. conferir `GET /v1/health`. Restaurar o dump só se o banco corromper (não esperado: a V14 só cria uma tabela).

## Deploy
- Comando: `docker compose -p oracle -f <worktree>\infra\oracle\docker-compose.yml -f <worktree>\infra\oracle\docker-compose.tunnel.yml --env-file C:\dev\malha-viva\infra\oracle\.env up -d --no-deps --build backend` (o `.env` do piloto foi só referenciado pelo caminho; não li nem imprimi seu conteúdo).
- Código: commit `b770f23` da `feat/s-017-observabilidade`. O diretório `backend/` é **idêntico** ao `da1558d` (`git diff da1558d HEAD -- backend` vazio); o `b770f23` só acrescenta a variável de retenção da S-027 ao compose do piloto.
- **Só o `oracle-backend-1` foi recriado.** `oracle-tunnel-1` e `oracle-db-1` não reiniciaram (`StartedAt` de 2026-12-01T18:08:02Z e 0 reinícios nos dois). A URL do túnel continua `https://pharmaceutical-scale-stylish-class.trycloudflare.com`. A pilha S-025 (8081), o servidor antigo da 8080, o `mv-tunnel` e o Gist ficaram intactos (8081 e 8080 seguem com health 200).
- Os nomes das variáveis do container antigo (DB_*, `MALHAVIVA_DEV_CAPTCHA`, `MALHAVIVA_DEV_INTEGRITY`, `MALHAVIVA_JWT_SECRET`, `MALHAVIVA_MESSAGE_SENDER`, `MALHAVIVA_OTP_KEY`, `MALHAVIVA_PEPPER`, `PORT`) batem com as do compose; só a de retenção é nova.

## Verificação
- [FATO] Log do backend novo: "Successfully applied 1 migration ... now at version v14" (de 13 para 14); "Application started". Flyway: última versão 14, 0 falhas.
- [FATO] `GET /v1/health` pela URL pública do oracle: **200** `{"status":"ok"}`.
- [FATO] Teste pela URL pública do oracle com uma conta **sintética** (`@s026_...`, senha aleatória, não registrada): cadastro 201; login 200 (a mesma chamada `POST /auth/token` com `device_label` que o APK faz); refresh 200; refresh com `X-Auth-Reason: restore` 200; refresh de token desconhecido 401; `GET /me` 200; `DELETE /me` 204 (a conta sintética foi excluída).
- [FATO] `session_audit` no piloto: 3 linhas, todas desse teste: REFRESH OK, RESTORE OK, REFRESH UNKNOWN (`device_id` nulo); sem IP e sem token.
- [FATO] Dado real intacto (contagens): `devices` 5, `train_events` 72, `telemetry_points` 0. `accounts` passou de 1 para 2: a nova é o túmulo anônimo da minha conta sintética (a retenção de contas excluídas é de 30 dias). `access_logs` passou de 6 para 8: o cadastro e o login sintéticos (registro de acesso por obrigação legal; ficam pelo prazo).
- [FATO] O log do backend não tem erro novo; a única linha `ERROR` é o aviso esperado do captcha de teste.
- [FATO] Retenção: `MALHAVIVA_POSITION_TTL_HOURS=168` está no container (ver `2026-12-02-s027-retencao-7d.md`).

## Ressalva: o APK 0.1.8 NÃO usa o túnel do oracle hoje
- **[FATO] O caminho do APK 0.1.8 é: Gist → `https://transcript-nails-shoe-years.trycloudflare.com` (container `mv-tunnel`) → servidor antigo da porta 8080 do PC.** Esse servidor é o build da V13, com o banco local `malha-viva-db-1`, e **não é o `oracle-backend`**. Chamei o health por essa URL do Gist: 200. Este deploy não alterou esse caminho.
- Por isso **não consegui confirmar o login do APK 0.1.8 no oracle**: o APK não fala com ele. O que confirmei foi a mesma chamada de login contra a URL pública do oracle, por script. Login com o aparelho real **não foi verificado**.
- Consequência para o teste de campo de amanhã: do jeito que está, o celular do Vinicius gravaria no servidor antigo da 8080 e no banco local, não no piloto atualizado.

## O que NÃO foi verificado (não afirmar)
Termo de consentimento (M3), maioridade do testador, 2FA das contas e escopo do token do Gist (condições da D-029): **nenhum foi verificado por mim**.

## Riscos que seguem
1. O `oracle-backend` roda com `MALHAVIVA_DEV_CAPTCHA=true` (captcha de mentira) e acessível pela URL pública do túnel: igual a antes do deploy; é o risco da S-015.
2. O dump `oracle-pre-s026-...` tem dado real; precisa de prazo de guarda e de expurgo (decisão abaixo).
3. A URL do `oracle-tunnel` é um túnel rápido: muda se o container do túnel reiniciar. Não reiniciou.

## DECISÕES PENDENTES
1. **Para qual servidor o APK deve apontar amanhã?** Opção A: repontar o Gist (`config.json`) para a URL do oracle (`pharmaceutical-scale-stylish-class`), para o campo gravar no piloto com a S-017. Opção B: manter como está (servidor antigo da 8080). Não mexi no Gist (ordem do Luciano). Recomendo A, depois de confirmar as condições da D-029 e o termo M3.
2. **Prazo do dump `pre-s026`** (e do `pre-purge` que o script de exclusão gera): ele guarda dado real e contraria um expurgo se ficar para sempre. Sugiro apagar após o teste e a exclusão por janela, com confirmação do Luciano.
3. Se o `oracle-tunnel` reiniciar, a URL muda e o Gist (ou o APK) precisa apontar para a nova; definir quem confere isso antes do campo.

## PRÓXIMO PASSO
1. Luciano decide a decisão 1; se A, atualizar o Gist (a mesma ferramenta `scripts/tunnel.ps1` publica; para um túnel externo basta gravar o `baseUrl`).
2. Depois do campo: rodar o procedimento de exclusão por janela (`scripts/pilot/purge-window.ps1`, ver `2026-12-02-s027-retencao-7d.md`).
