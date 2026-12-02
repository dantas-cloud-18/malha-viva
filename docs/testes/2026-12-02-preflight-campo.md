# Preflight do campo de 02/12 (somente leitura)

Responsável: Hefesto. Rodada em 2026-12-01 23:48 BRT (hora do PC). Script: `scripts/pilot/preflight-campo.ps1`. **Somente leitura:** não reinicia nada, não grava no Gist, não altera banco nem container, não imprime segredo (do container lê só a variável do TTL e a versão do Flyway por `SELECT`).

## Como executar de manhã (um comando)
No PowerShell, em qualquer pasta (leva cerca de 30 s):
```powershell
powershell -ExecutionPolicy Bypass -File C:\dev\malha-viva\.worktrees\s-017\scripts\pilot\preflight-campo.ps1
```
- Saída em português, uma linha por item: `OK`, `FALHA` ou `AVISO`, e no fim `RESULTADO: PRONTO` (código de saída 0) ou `RESULTADO: NAO PRONTO` (código 1).
- Para guardar o relatório: acrescentar `-OutFile "$env:TEMP\preflight.txt"`.
- Se o backend for implantado de novo, a imagem esperada muda: passar `-ImagemEsperada sha256:<id novo>` (hoje: a da S-026).

## Resultado (2026-12-01 23:48 BRT): PRONTO (0 falhas, 1 aviso)
| Estado | Item | Detalhe |
|---|---|---|
| OK | PC sem suspensão agendada (na tomada) | suspensão automática na tomada: nunca; ligado há 8 h |
| OK | PC sem hibernação agendada (na tomada) | hibernação automática: nunca |
| OK | Docker Desktop de pé | `docker info` respondeu |
| OK | Container `oracle-db-1` | running, healthy, 0 reinícios, iniciado em 2026-12-01T18:08:02Z |
| OK | Container `oracle-backend-1` | running, 0 reinícios, iniciado em 2026-12-02T01:31:04Z (o deploy da S-026) |
| OK | Container `oracle-tunnel-1` | running, 0 reinícios, iniciado em 2026-12-01T18:08:02Z |
| OK | URL atual lida do Gist | `https://pharmaceutical-scale-stylish-class.trycloudflare.com` (atualizado em 2026-12-02T01:41:08Z) |
| OK | Gist = URL do `oracle-tunnel-1` | o Gist aponta para a URL que o túnel do oracle usa agora |
| OK | `GET /v1/health` pela URL do Gist | 200 |
| OK | `GET /v1/health` no IP da LAN (`192.168.0.208:8081`, pilha local) | 200; só prova que a pilha local escuta fora do loopback, não o firewall nem outro aparelho |
| OK | Imagem do backend = a esperada (S-017) | `sha256:19d2485122ea12917814dd34b2caca7ae6576256bb4ee7541e2af7501ef051f4` |
| OK | Banco na V14 com `session_audit` | Flyway 14, `session_audit` existe |
| OK | TTL da telemetria bruta = 168 h | `MALHAVIVA_POSITION_TTL_HOURS=168` |
| OK | Espaço livre em `C:` | 183,2 GB (mínimo 10 GB) |
| OK | `tunnel.ps1` parado | nenhum processo |
| OK | Container `mv-tunnel` parado | não está rodando |
| OK | Relógio do PC em BRT | fuso `E. South America Standard Time`; fonte `Local CMOS Clock` |
| AVISO | Credencial para republicar o Gist (C1) | sem `GH_TOKEN`; há login do `gh`: o reinício do túnel usa `-AceitarTokenAmplo` (risco aceito, D-041) |

## Antes do reinício do túnel (parecer da TÊMIS, corrigido em 02/12 00:00 BRT)
O `oracle-tunnel-gist.ps1 -Restart` reiniciava o túnel **antes** de checar a credencial do Gist: sem credencial, o túnel reiniciava, a URL mudava e a publicação abortava, deixando o Gist com a URL velha. **Corrigido:** a credencial agora é resolvida e **validada antes de qualquer reinício** (e o `-DryRun` faz a mesma checagem). A validação é só leitura: `gh auth status` (no caso do login do `gh`), `GET /gists/{id}` e `GET /user`, conferindo que a credencial é do usuário dono do Gist e que o arquivo `config.json` existe. Se falhar, sai com "Nada foi reiniciado".
- **Conferência de manhã, antes de liberar o reinício:** `scripts\pilot\oracle-tunnel-gist.ps1 -DryRun -AceitarTokenAmplo` (ou só `-DryRun` se houver `GH_TOKEN`). Deve terminar em "DRY-RUN: credencial validada".
- Se mesmo assim o reinício acontecer e a publicação falhar (rede, GitHub fora), o script avisa em letras claras que o Gist pode estar com a URL velha e manda rodar `.\oracle-tunnel-gist.ps1 -AceitarTokenAmplo`.
- **Testes** (a ordem foi provada com um container descartável, `mv-s025-cache-1`, nunca o `oracle-tunnel-1`): `-Restart` sem credencial abortou sem reiniciar; `-Restart` com `GH_TOKEN` inválido (HTTP 401) abortou sem reiniciar; `-DryRun` sem credencial falhou; `-DryRun -AceitarTokenAmplo` validou o login do `gh`, não gravou no Gist e não escreveu o log de risco. O `oracle-tunnel-1` seguiu com 0 reinícios.

## O que ele NÃO prova (para ninguém tomar "PRONTO" por mais do que é)
- **Celular do Vinicius:** health em 4G, horário automático, permissões, bateria, versão do app (prints do roteiro, com o Heimdall).
- **Termo, maioridade, 2FA e escopo do token do Gist** (G1, G2): não verificados por mim.
- **Firewall e outro aparelho na LAN:** o `oracle-backend` não publica porta; só o túnel o alcança. O teste do IP da LAN usa a pilha local S-025 e só indica que ela escuta fora do loopback.
- **Sincronização de relógio:** o PC usa o relógio local (`Local CMOS Clock`), sem servidor de horário; o item confere o fuso, não a precisão. Conferir `w32tm /query /status` se o G8 exigir mais.
- **Telemetria real:** o log de acesso do backend só existe depois de chegar um envio; a linha de base G7 é outro comando (`campo-consultas.ps1 -Modo baseline`) e só deve ser refeita quando o Heimdall pedir.

## Defeitos meus achados ao escrever o script (corrigidos antes desta rodada)
A primeira rodada deu 4 falhas falsas (3 containers "não encontrados" e o TTL "ausente"): o formato de saída do `docker inspect` continha `|`, que o `cmd /c` tratava como pipe. Passei a chamar o `docker` direto pelo PowerShell. Rodei de novo: sem falsas falhas, em cerca de 31 s.

## Fontes e riscos
- URL do Gist e do túnel mudam se o `oracle-tunnel-1` reiniciar; o item "Gist = URL do `oracle-tunnel-1`" falha nesse caso e indica republicar com `oracle-tunnel-gist.ps1`.
- O raw do Gist leva até cerca de 25 s para ficar consistente depois de publicar: rodar o preflight de novo depois de 30 s antes de concluir que o Gist está errado.
