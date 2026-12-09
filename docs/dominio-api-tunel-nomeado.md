# api.malhaviva.com.br por tunel Cloudflare nomeado (PREPARADO, NAO APLICADO)

Base: D-074 (dominio `malhaviva.com.br`, ativo desde 2026-12-08, DNS no Registro.br). `api.malhaviva.com.br` ainda nao existe.
Arquivos: `infra/oracle/cloudflared/config.example.yml` e `infra/oracle/docker-compose.tunnel-nomeado.yml`.

## 1. Passo a passo (iniciante)

**Voce faz (conta e credenciais; nunca cole credencial no chat nem no repo):**
1. Crie uma conta gratis em cloudflare.com e escolha "Add a site" com `malhaviva.com.br` (plano Free).
2. Na Cloudflare, confira se ela copiou os registros DNS atuais (site, e-mail). Se algo faltar, adicione antes de trocar.
3. No Registro.br: se o DNSSEC estiver ligado para o dominio, desligue-o primeiro (senao o dominio some ao trocar os servidores).
4. No Registro.br, troque os servidores DNS (nameservers) pelos 2 que a Cloudflare mostrou. Espere ate a Cloudflare dizer "Active" (minutos a horas).
5. Na Cloudflare: Zero Trust > Networks > Tunnels > Create tunnel (tipo Cloudflared), nome `malhaviva-api`.
6. Baixe o arquivo de credencial do tunel (JSON) e guarde FORA da pasta do projeto (ex.: pasta de segredos do PC). Anote so o ID do tunel.
7. No tunel, adicione o hostname publico `api.malhaviva.com.br` apontando para o servico (a Cloudflare cria o CNAME sozinha).
8. Defina no PC os caminhos `CF_CREDENTIALS_FILE` (o JSON) e `CF_CONFIG_FILE` (o config.yml local).

**A automacao faz (depois do seu OK, em sessao separada):**
9. Copia `cloudflared/config.example.yml` para `config.yml` local e troca `<ID-DO-TUNEL>` pelo ID que voce informou.
10. Roda o checklist da secao 3 e sobe o tunel: `docker compose -f docker-compose.yml -f docker-compose.tunnel-nomeado.yml up -d db backend tunnel-nomeado`.
11. Roda o plano de teste da secao 4.
12. Registra o resultado em `docs/ESTADO.md`; so entao troca a URL do app (`ServerDiscovery`, S-019).

## 2. Configuracao
- O tunel aponta direto para `http://backend:8080` (sem Caddy), igual ao teste da Etapa 8. O backend le o IP do cliente pelo ultimo item de `X-Forwarded-For` (`useLastProxy`); com o Caddy no meio o IP seria outro.
- O compose novo NAO substitui os existentes: e um arquivo a mais, usado no lugar do `docker-compose.tunnel.yml`. Nunca suba os dois juntos.
- Credencial e config local ficam fora do git (`.gitignore` cobre `cloudflared/config.yml` e `*.json`).

## 3. Checklist de seguranca antes de abrir ao publico
- [ ] `MALHAVIVA_DEV_INTEGRITY=false` e `MALHAVIVA_DEV_CAPTCHA=false` no `.env` (com `true` qualquer um cria conta/token sem atestacao).
- [ ] `MALHAVIVA_PILOT_SECRET` definido, longo e aleatorio, so no `.env`; rotacionar se o APK vazar ou um testador sair.
- [ ] Teto de tokens por IP ativo (3 a cada 6 h) e limite de emissao (rajada 5, recarga 1/min): confirmados no teste da secao 4.
- [ ] Rate limits de cadastro/recuperacao e tetos diarios (`MALHAVIVA_SIGNUP_DAILY_CEILING`, SMS/e-mail) com valores conscientes; `MALHAVIVA_INVITE_CODE` definido (piloto fechado).
- [ ] HTTPS: so pelo hostname `api.malhaviva.com.br` (certificado da Cloudflare); backend e banco sem `ports` no host.
- [ ] `MALHAVIVA_MESSAGE_SENDER` e `MALHAVIVA_DEV_SHOW_OTP` conforme o piloto (OTP nao vaza em resposta).
- [ ] A URL do quick tunnel (`*.trycloudflare.com`) NAO deve ser usada, divulgada nem gravada no app/repo: muda a cada reinicio e nao tem controle de conta.
- [ ] Credencial do tunel fora do repo e do chat; permissao so de leitura para o seu usuario.

## 4. Teste pos-ativacao
Use um aparelho/rede de teste; faca pausa de 60 s entre chamadas de emissao para nao bater no limitador (rajada 5, 1/min).
1. `GET https://api.malhaviva.com.br/health` devolve `{"status":"ok"}`; `http://` redireciona ou falha (nunca serve em claro).
2. `GET /v1/network/corridors/RAMAL_SANTA_CRUZ` devolve JSON.
3. Emissao de token: pedir ate o teto (3 por IP / 6 h) com 60 s entre pedidos; o 4o deve voltar 429 com `Retry-After`. Nao repetir antes de 6 h.
4. Pedido sem atestacao valida: recusado e sem gastar o teto.
5. Logs do backend: IP de cliente correto (nao o do tunel) nos acessos.

## 5. Rollback
1. `docker compose -f docker-compose.yml -f docker-compose.tunnel-nomeado.yml stop tunnel-nomeado` (a API publica sai do ar; db/backend seguem).
2. Cloudflare: apague o hostname/CNAME `api` (ou pause o tunel). Se quiser sair da Cloudflare: devolva os nameservers antigos no Registro.br.
3. Se a credencial vazou: apague o tunel na Cloudflare e crie outro.
4. App: manter/voltar a URL anterior no config remoto (S-019); quick tunnel NAO e fallback aceitavel.
