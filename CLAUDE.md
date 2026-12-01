# Malha Viva

Monorepo: `backend/` (Ktor), `android/`, `ios/`, `contracts/`, `infra/`. Português do Brasil.

- Antes de commitar: `ktlintCheck` e `detekt` no módulo alterado; testes verdes.
- Conventional Commits, commits pequenos, uma branch por fase. Sem segredos, sem `.env`.
- Código de produção sem rastros de ferramentas de IA; este arquivo e `.claude/` ficam fora dos releases.
- Contratos mandam: altere `contracts/*.yaml` antes do código.
- Versões: consulte Maven Central / Google Maven, não a memória.
- Android/Gradle: chame `.\gradlew.bat` pelo PowerShell.

## Modelos por tipo de tarefa

### Bloco 1: raciocínio simples (Haiku 5.5)
- Criar pasta ou arquivo vazio/esqueleto (ex.: novo módulo em `android/feature/`, nova pasta em `contracts/`).
- Organizar material do projeto, renomear e mover arquivos (só com aprovação).
- Rodar `ktlintCheck` ou `detekt` e relatar o resultado, sem corrigir.
- Ajustar texto, comentário, README, typo.

### Bloco 2: raciocínio intermediário (Sonnet 5.5)
- Ler arquivos e entender o contexto (`ARCHITECTURE.md`, `contracts/*.yaml`).
- Montar plano de uma fase ou de uma alteração.
- Revisar uma entrega (diff, PR, fase concluída).
- Implementar alteração delimitada: um endpoint Ktor, uma tela Compose ou SwiftUI, uma migração Flyway, um teste.
- Alterar `contracts/*.yaml` e o código que depende dele, num módulo só.

### Bloco 3: raciocínio complexo (Opus 5.5)
- Programação pesada: tempo real e rastreamento colaborativo (backend + `asyncapi.yaml` + apps).
- Investigar problema que cruza backend, Android, iOS e contratos.
- Arquitetura, modelo de ameaças, privacidade e RIPD (dados de localização).
- Repensar o visual de uma interface inteira ou o design system.
- Infra AWS (`infra/`) e mudanças de modelo de dados no PostGIS.

## Trava de aprovação de nível
1. Antes de cada tarefa, classifique em Bloco 1, 2 ou 3 e diga a classificação em uma linha.
2. Se uma etapa pedir um nível acima do modelo atual, PARE. Diga exatamente qual parte da tarefa precisa do modelo mais forte e por quê, em até três linhas.
3. Espere eu escrever "liberado". Sem esse aviso, siga só com as partes que o modelo atual resolve, ou aguarde.
4. Nunca suba de nível por conta própria (nem por subagente, nem trocando o modelo da sessão).
5. Para liberar: escrevo "liberado" e troco o modelo da sessão pelo `/model`, ou peço que delegue só aquela parte a um subagente do modelo mais forte.

## Ferramentas
Em uso: Ktor, PostgreSQL/PostGIS, Flyway, Compose, SwiftUI, XcodeGen, ktlint, detekt, OpenAPI/AsyncAPI.
Novas, a consultar antes de implementar:
- Expo skills (`expo:*`: expo-overview, expo-router, expo-native-ui, expo-data-fetching, eas-*): [A PREENCHER] onde entram, pois o app atual é Compose + SwiftUI nativo, não Expo.
- Instant (InstantDB): [A PREENCHER] papel (tempo real/sync?) e se convive com o backend Ktor.
- Nhost: [A PREENCHER] papel (auth, Postgres/Hasura, storage?) e relação com o PostgreSQL/PostGIS e Flyway atuais.
- Regra: ao usar qualquer uma, consultar a doc oficial atual (Context7) e registrar a decisão em `ARCHITECTURE.md`. Nunca colocar chaves ou segredos neste arquivo.
- Classificação: só configuração ou leitura = Bloco 2; mudança de arquitetura ou de dados = Bloco 3 (aciona a trava).
