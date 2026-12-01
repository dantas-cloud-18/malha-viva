# Malha Viva
App de rastreamento de trens (RJ). Fase 1: Ramal Santa Cruz. Testes de campo: Realengo ↔ Santa Cruz (Vinicius).
Dados 100% coletados por nós. Nenhuma fonte de empresa.

## Stack
- Backend: serviço próprio em backend/ (Docker). Linguagem/framework: [CONFIRMAR]
- Android: android/ (Gradle)
- iOS: ios/ PAUSADO (workflow desativado). Não alterar.
- InstantDB: [CONFIRMAR: substitui ou complementa backend/]. Schema: instant.schema.ts · perms: instant.perms.ts
- CI: GitHub Actions (.github/workflows)

## Estrutura
- backend/ · android/ · ios/ (pausado) · docs/ · .github/workflows/
- Demais pastas: [CONFIRMAR]

## Comandos
- backend (rodar/testar/lint): [CONFIRMAR]
- android (build/testar/lint): [CONFIRMAR: tasks do .\gradlew.bat]

## Fluxo
- Nunca commitar na main. Sempre branch + PR.
- O PR só entra com os checks verdes: backend, android, repo/contracts, repo/env-example, security (gitleaks, semgrep, trivy, osv-scanner).
- Variável de ambiente nova: adicionar em .env.example (sem valor real).
- Mudança em contrato de API: atualizar backend e android no mesmo PR.

## Regras InstantDB (se adotado; detalhes em docs/instantdb.md)
- Ler docs/instantdb.md SÓ em tarefas de schema, queries, permissões, auth ou storage.
- NUNCA rodar `instant-cli push` sem mostrar o diff e receber meu OK. Campo removido = dado apagado.
- Campo usado em filtro ou ordenação precisa estar indexado.
- `init` sempre com `schema`; criar entidades com `id()`.
- Arquivos via $files, nunca URL em string.

## Regras gerais
- Não ler .env. Segredos só em variáveis de ambiente; se faltar, pergunte.
- Respostas curtas. Mostrar diffs, não arquivos inteiros.
- Implementar só itens APROVADOS em docs/sprint.md.
- Editar só os arquivos necessários. Rodar testes só do módulo alterado.
- Ao terminar: atualizar docs/estado.md (até 5 linhas).

## Ler só quando relevante
docs/contexto.md · docs/decisoes.md · docs/sprint.md · docs/testes/ · docs/design.md · docs/instantdb.md