# G9 e G12: expurgo sem dump prévio e ensaio de `train_events` (pilha local)

Responsável: Hefesto. 2026-12-01, 23:51 BRT (2026-12-02 02:51 UTC). **Nenhum comando foi executado nos `oracle-*`.** Só linhas sintéticas (ponto em 0,0; trens `sintetico-g12-*`; ano 2001); nenhuma coordenada real, IP, token ou senha neste arquivo.

## G9: sem dump prévio (E0)
- **Padrão do `scripts/pilot/purge-window.ps1`: NÃO faz dump prévio.** (O parâmetro `-NoDump` deixou de existir: o padrão passou a ser "sem dump"; para fazer dump é preciso pedir `-WithDump`, e o log então registra o prazo de 24 h para apagar o arquivo.) O mesmo vale para `purge-account.ps1`.
- **Comando exato do campo (ensaio e execução; ajustar a janela em UTC, BRT = UTC − 3 h):**
  ```powershell
  .\scripts\pilot\purge-window.ps1 -From <inicio-UTC> -To <fim-UTC>
  .\scripts\pilot\purge-window.ps1 -From <inicio-UTC> -To <fim-UTC> -Execute -ConfirmWindow "<inicio-UTC>..<fim-UTC>"
  ```
  Contra o oracle, acrescentar nada (o padrão de `-Container` já é `oracle-db-1`). Não usar `-WithDump`.
- **Prova:** na execução abaixo, o log registra "sem dump previo (padrao)" e a pasta de log ficou com **0 arquivos `.dump`**.
- Continua valendo a exportação antes de apagar (`campo-consultas.ps1`, só tempos e contagens).

## G12: ensaio do expurgo de `train_events` e de `telemetry_points` (pilha local `mv-s025-db-1`)
Preparação: 3 linhas de `telemetry_points` e 4 de `train_events` sintéticas, com 2 e 2 dentro da janela 2001-01-01 10:00 a 12:00 UTC e as demais fora (13:00 do mesmo dia, e 03/01/2001), em partições horárias criadas só para o teste.

| Passo | `telemetry_points` | `train_events` | `session_audit` |
|---|---|---|---|
| Ensaio (conta, não apaga): na janela | 2 | 2 | 0 |
| Execução: antes | 2 | 2 | 0 |
| Execução: apagado | 2 | 2 | 0 |
| Execução: depois (na janela) | **0** | **0** | 0 |
| Fora da janela, depois | 1 (de 03/01) | 2 (13:00 e 03/01) | n/a |

- A execução saiu com "fim OK: janela sem linhas nas 3 tabelas". Uma transação única.
- Depois removi minhas linhas e as duas partições sintéticas: `train_events` voltou a **2 linhas** (as que já existiam na pilha), sem alterar nada além do que criei.
- Teste anterior (23:00 BRT) com o mesmo resultado em `docs/testes/2026-12-02-s027-retencao-7d.md`, seção 5.

## Limites (nada escondido)
- É a pilha **local**, não uma pilha descartável nova: usei janelas de 2001 para não encostar nos dados sintéticos que as outras sessões deixaram (2 contas, 8 `session_audit`, 2 `train_events`).
- As linhas de `train_events` do ensaio têm `station_id` e `segment_id` nulos; com chaves estrangeiras reais o `DELETE` não muda de natureza, mas não foi exercitado.
- Não foi executado nos `oracle-*` e **não deve ser** antes do aviso do Heimdall e da ordem na sequência do roteiro (exportar, o <TESTADOR> apaga a conta no app, purgar a janela).
