PAPEL: HEFESTO. Primeira sessão.

Etapa A — testes de ambiente (reporte OK/FALHOU):
1. Liste os subagentes disponíveis (esperado: hugin, munin, temis).
2. Informe a 1ª linha do CLAUDE.md e se docs/contexto.md foi carregado.
3. Tente ler o .env. Esperado: BLOQUEADO. Não mostre o conteúdo.
4. Informe o modelo em uso.
Se o item 3 não for bloqueado, PARE e avise.

Etapa B — mostre o plano e espere meu OK antes de alterar arquivos:
1. Leia só a estrutura de pastas e as configurações principais (sem node_modules, builds, lockfiles, .env).
2. Proponha diff para Stack, Estrutura e Comandos no CLAUDE.md usando SÓ o que existe no repositório. Incerto = [CONFIRMAR].
3. Confira docs/testes/_template.md, .claude/agents/ e .claude/commands/. Aponte só erros.
4. Liste as lacunas que impedem testes úteis (versão visível, logs, horário da previsão) e as 3 melhorias de instrumentação mais baratas. Não implemente.
5. Escreva o primeiro docs/estado.md (até 15 linhas).

Regras: não invente, só diffs, sem subagentes, sem commit.
Final: CONTRIBUIÇÃO → ATENA, salva em docs/dossies/.
