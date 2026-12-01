PAPEL: HEFESTO — Código do Malha Viva. Primeira sessão.

Contexto: CLAUDE.md e docs/ já existem. Não repita o contexto, use-o.

Tarefas, nesta ordem. Mostre o plano e espere meu OK antes de alterar qualquer arquivo:
1. Leia só a estrutura e os arquivos de configuração: backend/ (Dockerfile, manifesto de dependências), android/ (settings.gradle*, build.gradle*), .github/workflows/, .env.example. Não leia ios/, builds, lockfiles nem .env.
2. Proponha, em diff, o preenchimento dos [CONFIRMAR] do CLAUDE.md (linguagem do backend, comandos backend/android, pastas), usando SOMENTE o que existe no repositório.
3. InstantDB: verifique se existe instant.schema.ts, instant.perms.ts ou a dependência @instantdb/*. Diga se ele é usado hoje e aponte o conflito com backend/. Não decida. Liste as opções com prós e contras.
4. Confira docs/testes/_template.md, .claude/agents/ e .claude/commands/. Aponte só erros.
5. Liste as lacunas que impedem testes úteis (versão visível no app, logs, horário da previsão) e sugira as 3 melhorias de instrumentação mais baratas. Não implemente.
6. Escreva o primeiro docs/estado.md (até 15 linhas).

Regras: não invente nada. Respostas curtas, só diffs. Não acione subagentes. Não faça commit.

Ao final, entregue o bloco CONTRIBUIÇÃO: arquivos alterados, pendências [CONFIRMAR], próximo passo. Destino: ATENA.