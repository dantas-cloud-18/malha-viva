# Runbook do teste de campo: Realengo para Santa Cruz

Piloto: APK 0.1.5, backend no PC (Docker) exposto por tunel rapido Cloudflare. Teste anterior: `docs/relatorios/CAMPO-2026-11-25.md`. Modelo de relatorio: `docs/relatorios/CAMPO-MODELO.md`.

Scripts (PowerShell, na raiz do repositorio): `scripts/campo/iniciar.ps1`, `verificar.ps1`, `coletar.ps1`. Arquivos gerados ficam em `%USERPROFILE%\malha-viva-campo\` (fora do git).

## 1. Antes de sair (no PC, ~10 min)

1. Ligar o PC na tomada, desligar suspensao (Configuracoes > Energia: "Nunca" ao ligado na tomada) e abrir o Docker Desktop.
2. `.\scripts\campo\iniciar.ps1` (sobe banco, backend e tunel; imprime e copia a URL `https://....trycloudflare.com`).
3. `.\scripts\campo\verificar.ps1`: tudo deve dar PASSOU (Docker, health, versao, tunel, URL salva = URL atual, hora do PC, migracoes, 23 estacoes, ingestao aberta). Se falhar `Hora do PC`: `w32tm /resync` como administrador.
4. Celular: instalar o APK 0.1.5 (Configuracoes > Sobre confirma a versao), abrir o app, menu **Servidor**, digitar a URL (ou colar), salvar. Conferir que o mapa carrega as 23 estacoes.
5. Celular carregado (>80%), dados moveis ativos e com franquia, modo economia de energia desligado.
6. Permissoes: Localizacao **"Permitir o tempo todo"** (ou, no minimo, "Permitir durante o uso"); Notificacoes permitidas; app **sem restricao de bateria** (Configuracoes > Apps > Malha Viva > Bateria > Sem restricoes; o app oferece o atalho "Ajustar bateria").
7. Papel e caneta (ou notas do celular) para a secao 4.
8. Deixar o PC ligado, na tomada e com internet durante todo o trajeto. Nao feche a tampa do notebook.

## 2. No trem

1. Na estacao, antes do embarque: abrir o app, aba de compartilhamento ("Compartilhar minha viagem"), aceitar o aviso de localizacao, tocar para iniciar. A notificacao "Compartilhando sua viagem" deve aparecer e ficar fixa.
2. Aguardar o estado sair de "Preparando" para "Compartilhando". Embarcar. Anotar a hora do embarque.
3. Durante a viagem, a tela pode apagar. Nao force-feche o app nem remova das recentes.
4. Ao chegar ao destino: **Parar** (botao no app ou na notificacao). Anotar a hora.

O que NAO fazer: nao fechar o app deslizando das recentes, nao ativar economia de bateria, nao trocar de rede Wi-Fi/dados varias vezes, nao desinstalar/reinstalar durante o teste (cria outra conta/ID), nao divulgar a URL do tunel (qualquer pessoa com ela cria conta no piloto), nao reiniciar o Docker nem o PC (a URL muda).

## 3. O que observar em Realengo para Santa Cruz

Sentido: Realengo, Magalhaes Bastos, Deodoro... ate Santa Cruz (ver lista das 23 estacoes no app; Realengo esta no trecho final do ramal, Santa Cruz e o terminal). Observe e anote:

- O trem aparece no mapa/lista com posicao proxima da real? Ele "anda" ao longo da linha sem pular?
- Em cada estacao: o app marca chegada/parada? Quanto tempo o trem ficou parado de fato (cronometro).
- Parada fora de estacao: o alerta de "parado entre estacoes" aparece? (a persistencia em `train_events` dessas paradas ainda e pendencia conhecida).
- Estacao anterior/proxima e ETA coerentes com o que voce ve.
- No terminal (Santa Cruz): o trem some, inverte o sentido ou fica "parado"? Anotar o que o app mostra apos o desembarque.
- Trechos de tunel/viaduto/sombra: o GPS perde sinal? Em que km/estacao.
- Consumo de bateria no fim (%) e dados usados.

## 4. O que anotar

Preencher `docs/relatorios/CAMPO-MODELO.md` (copie para `CAMPO-AAAA-MM-DD.md`): versao do APK, aparelho/Android, URL do tunel, hora embarque/desembarque, hora e local de cada parada fora de estacao, horario real de chegada/saida de cada estacao (se der), falhas, prints do app. Nao registrar nome, telefone nem dados pessoais de passageiros.

## 5. Conferir no PC se chegam pontos (enquanto viaja, por outra pessoa ou ao chegar)

Na pasta `infra\oracle`:

```powershell
$dc = "docker compose -f docker-compose.yml -f docker-compose.tunnel.yml"
iex "$dc exec -T db psql -U malhaviva -d malhaviva -c ""SELECT count(*) AS pontos, max(received_at) AS ultimo FROM telemetry_points WHERE received_at > now() - interval '5 minutes'"""
iex "$dc logs --tail 30 backend"
iex "$dc logs --tail 5 tunnel"
```

`pontos` deve crescer a cada minuto. Pelo celular (qualquer navegador): `<URL>/v1/corridors/RAMAL_SANTA_CRUZ/trains?direction=CENTRAL_TO_SANTA_CRUZ` (ou `SANTA_CRUZ_TO_CENTRAL`) deve listar o trem.

## 6. Depois do teste

1. No mesmo dia (a telemetria bruta expira em ~24 h): `.\scripts\campo\coletar.ps1` (use `-Data AAAA-MM-DD` se for outro dia; `-Feriados arquivo.txt` opcional). Gera em `%USERPROFILE%\malha-viva-campo\AAAA-MM-DD\`: `eventos.csv`, `estacoes.csv`, `telemetria-resumo.csv` e `calibracao\segment_times.json` + `relatorio.md`. Os CSV nao tem identidade de pessoa.
2. Ler `calibracao\relatorio.md`. Com 1 contribuinte (K=1) quase tudo sai `poucos_dados: true`; nao use esses valores como tempo calibrado. So vale apontar quando houver amostras suficientes.
3. Para usar os tempos: `MALHAVIVA_SEGMENT_TIMES` e o **caminho de um arquivo** lido pelo backend (`SegmentTimes.fromEnv`; ausente ou invalido = ETA sem tempos historicos, so um aviso no log). Duas pendencias antes de funcionar no piloto:
   - **Incompatibilidade de esquema**: `calibrar.py` grava `estacoes[].mediana_s`, mas o backend exige `estacoes[].parado_s`. Com o campo faltando o arquivo inteiro e rejeitado. Converta antes (ou corrija um dos lados): `(Get-Content segment_times.json -Raw) -replace '("estacao":[^}]*?)"mediana_s"','$1"parado_s"' | Set-Content segment_times.backend.json` (confira o resultado; so `estacoes`, nunca `trechos`, deve mudar).
   - `infra/oracle/docker-compose.yml` nao repassa a variavel nem monta o arquivo. Seria preciso adicionar ao servico `backend` `MALHAVIVA_SEGMENT_TIMES: /dados/segment_times.json` e um volume `- ${USERPROFILE}/malha-viva-campo/segment_times.backend.json:/dados/segment_times.json:ro`, depois `docker compose ... up -d backend`. Nao alterado ainda; decidir apos ver se ha amostras (K>=3) suficientes.
4. Parar o piloto: `cd infra\oracle; docker compose -f docker-compose.yml -f docker-compose.tunnel.yml stop` (os dados ficam no volume; nao use `down -v`).
5. Preencher e salvar o relatorio em `docs/relatorios/`.

## 7. Falhas conhecidas e diagnostico

| Sintoma | Causa provavel | O que fazer |
|---|---|---|
| Sem trens no mapa | App apontando para URL antiga; tunel caiu; nenhum contribuinte enviando; trem fora de movimento | Menu Servidor: conferir a URL com `type $env:USERPROFILE\malha-viva-campo\url-servidor.txt`; abrir `<URL>/v1/health` no navegador do celular; rodar `verificar.ps1`; confirmar que alguem esta com o compartilhamento ativo (K minimo e 1, `MALHAVIVA_TRAIN_MIN_CONTRIBUTORS`). |
| 0 pontos no servidor | Ingestao fechada (`MALHAVIVA_DEV_INTEGRITY` nao e `true`): token recusado com 401; ou app sem rede; ou localizacao negada/economia de bateria | `verificar.ps1` item "Ingestao aberta"; corrigir `infra\oracle\.env` e rodar `iniciar.ps1`; no celular: dados moveis, permissao de localizacao e bateria sem restricao. Release sem Play Integrity usa token de teste (`dev-integrity`), so aceito com a flag. |
| Tunel caiu e a URL mudou | Reinicio do container `tunnel`, queda de internet, PC dormiu. A URL trycloudflare e nova a cada start | `iniciar.ps1` (reaproveita ou cria URL), digitar a nova URL no menu Servidor do celular. Sem o app em foco, o app mantem a URL antiga ate trocar. |
| Tempo real nao atualiza (lista parada) | Tunel rapido nao entrega SSE; o app usa polling de 5 s atras de trycloudflare | Normal; esperar ate 5 s. Se nao atualiza nunca: ver "Sem trens". |
| Compartilhamento para sozinho | Economia de bateria matou o servico | Bateria "Sem restricoes"; fixar o app nas recentes. |
| Backend "degraded" / 503 em `/v1/health` | Banco fora | `docker compose ... ps`; `logs db`; reiniciar `db` (sem `-v`). |
| `train_events` vazio apos o teste | Eventos de estacao exigem consenso do clusterer; paradas fora de estacao so geram alerta em memoria (pendencia conhecida) | `telemetria-resumo.csv` mostra se houve pontos; sem eventos nao ha calibracao. |
| `429` ao verificar | Limite por IP para emissao de token (5 por IP, 1 por minuto) | Esperar 1 min. |
| Hora do PC fora da tolerancia | Relogio do Windows desajustado | `w32tm /resync` (administrador); lotes com hora errada podem ser descartados. |

## 8. Seguranca do piloto

- `MALHAVIVA_DEV_CAPTCHA=true` e `MALHAVIVA_DEV_INTEGRITY=true` valem so para o piloto; o servidor aceita captcha e integridade de teste. Nao compartilhe a URL fora do grupo.
- Encerrar o tunel ao terminar (passo 6.4). `infra\oracle\.env` contem segredos: nunca versionar, nunca colar em chat.
