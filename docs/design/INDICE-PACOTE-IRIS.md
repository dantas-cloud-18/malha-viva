# Índice do pacote para a ÍRIS

PAPEL: ATENA. Só lista arquivos existentes; não copia conteúdo. Estado em 2026-12-02 (12:20 UTC).

## Em `docs/design/` (arquivos da ÍRIS e da MÍMIR)
Estes três arquivos **não estão nesta branch (`feat/mapa-3d-motion`)**. Em 2026-12-02 12:35 UTC a análise e o pacote da ÍRIS estão commitados na branch local `docs/iris-design-ui` (`0cb72d5`, sem push); o plano da MÍMIR aparece como arquivo não versionado na pasta principal [DADO AUSENTE: não está commitado em nenhuma branch que eu tenha conferido]. Foram lidos pela ATENA e não são alterados aqui.
- `docs/design/2026-12-02-iris-analise-ui.md`: análise de UI da ÍRIS (achados e especificações).
- `docs/design/2026-12-02-iris-pacote-aprovavel-mimir.md`: pacote da ÍRIS para a MÍMIR (decisões do Luciano, tokens, etapas E1 a E11, strings).
- `docs/design/2026-12-02-mimir-plano-implementacao-ui.md`: plano de implementação da MÍMIR (ordem, dependências, esforço, riscos).

## Em `docs/dossies/` e `docs/`
- `docs/dossies/2026-12-02-delegacao-campo.md`: delegação por agente, inclui as tarefas da ÍRIS.
- `docs/dossies/2026-12-02-fechamento-campo.md`: fechamento do campo de 02/12, útil para as correções de UI e de diagnóstico.
- `docs/decisoes.md`: D-037 (APK 0.1.8 congelado), D-039 (Bloco 3 liberado para E1 e E5), D-045, D-049 (S-037 fundida no E8) e D-051.
- `docs/sprint.md`: S-028 a S-033 (etapas de UI, PROPOSTO) e S-037 (diagnóstico, fundido no E8).
- `docs/testes/2026-12-02-resultado-campo.md`: achados técnicos e candidatos a correção do campo.

## Contrato e código de referência
- `contracts/brand-tokens.json`: fonte dos tokens de cor; qualquer mudança é primeiro aqui (CLAUDE.md: contratos mandam).

## Regras que valem para a etapa da ÍRIS
- A UI nova vai em build separado; o APK 0.1.8 fica congelado (D-037).
- As etapas S-028 a S-033 só começam depois da S-018 verde e da aprovação do Luciano.
- O iOS segue pausado; a E1 não altera nada do iOS (D-039).
