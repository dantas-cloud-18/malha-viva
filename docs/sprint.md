# Sprint

| ID | Tarefa | Responsável | Status (PROPOSTO/APROVADO/FEITO) |
|---|---|---|---|
| S-001 | Decidir hospedagem (AWS vs Oracle/túnel) e registrar | Luciano | FEITO (evidência: D-026 registrada em docs/decisoes.md, commit ca3274b) |
| S-002 | Criar VM Oracle ARM; IP público, portas 80/443, setup.sh (pendente; não bloqueia o teste local de 2026-12-01) | Luciano | PROPOSTO |
| S-003 | Testar APK 0.1.4 em campo; confirmar posições no banco | Luciano/<TESTADOR> | PROPOSTO |
| S-004 | Gravar paradas em train_events | Hefesto | PROPOSTO |
| S-005 | Atualizar PARIDADE.md (15 s → 5 s) | Hefesto | PROPOSTO |
| S-006 | Backup do .jks e da senha | Luciano | PROPOSTO |
| S-007 | Fase 7: P2, P3, corte e revogação de credenciais | Hefesto | PROPOSTO |
| S-008 | RIPD R1/R2: revisão do Encarregado | Luciano | PROPOSTO |
| S-009 | Investigar CI: PR #1 (check, trivy-config), 31fef38, de337b4 | Hefesto | PROPOSTO |
| S-010 | Fase 4: recuperação de conta (4.2) + THREAT-MODEL.md | Hefesto | PROPOSTO |
| S-011 | Fase 3 Android: Play Integrity real, estado persistente, teste Docker, texto jurídico, teste em aparelho/backend real | Hefesto | PROPOSTO |
| S-012 | Componentes Android faltantes + testes visuais | Íris/Hefesto | PROPOSTO |
| S-013 | App ler viagens-medidas.json; conferir viagem v-08d8e02a | Hefesto | PROPOSTO |
| S-014 | Telefone sem `+`; bloquear menores também no servidor | Hefesto | PROPOSTO |
| S-015 | Endurecer piloto (cadastro aberto, OTP em log, senha em gradle.properties) | Hefesto | PROPOSTO |
| S-016 | Meta: Primeiro teste do servidor hoje (local + 2º computador) | Hefesto | APROVADO (Luciano, 2026-12-01) |
| S-017 | Backup diário do Postgres (obrigatório, ver D-026) | Hefesto | PROPOSTO |
| S-018 | Deploy 100% em Docker, para migração futura à AWS (ver D-026) | Hefesto | PROPOSTO |
| S-051 | Cores dos ramais: cor da malha; neon com rastreio, apagado sem rastreio (D-067, D-069). Contraste conferido pelo HUGIN | ÍRIS, Hefesto | APROVADO (Luciano, 2026-12-04); no PR #16, aberto, não testado em aparelho |
| S-052 | Estações do Deodoro fora do Santa Cruz como "parada depende do trem", sem ETA (D-071); baseline 23/22 preservada (D-068); tabela corridor_service_stations; V18. Etapa 2, depois da S-055 | MÍMIR, MÍMIR-DADOS | APROVADO (Luciano, 2026-12-04 14:07 UTC) |
| S-053 | Seletor de ramal como no artefato "Malha Viva em 3D" (depende de S-051) | ÍRIS, Hefesto-ANDROID | APROVADO (Luciano, 2026-12-04); no PR #16, aberto, não testado em aparelho |
| S-054 | Backend do rastreio em todos os ramais (D-067), ramal declarado no seletor com conferência no servidor (D-070), lotação e check-in por ramal (D-072). Etapa 3; etapa 4 (ligar ramais) só com ordem do Luciano. Bloco 3 liberado em 2026-12-04 14:01 BRT; modelo Opus, troca feita pelo Luciano | MÍMIR, Hefesto | APROVADO (liberado, 2026-12-04) |
| S-055 | Correção da escala km × along no backend (D-073): conversão por trecho, sem migração; teste de escala ≤ 50 m nas 23 estações do Santa Cruz. Etapa 1, pré-requisito da S-054 | MÍMIR, Hefesto | APROVADO (Luciano, 2026-12-04 14:07 UTC); código mesclado na main pelo PR #15 (72784e1), não publicado no servidor |

## Bloqueios externos
- docs/trecho.md (lista de estações Realengo ↔ Santa Cruz) depende do <TESTADOR>.
- docs/testes/ receberá o primeiro registro hoje (2026-12-01), depois do teste do Hefesto (S-016).

## Numeração de migrações
- S-020 (telemetria "C reduzida"): a migração passa de V15 para **V17**, a próxima versão livre, porque a V16 é a malha multi-ramal (PR #14). Aprovado pelo Luciano em 2026-12-04, a pedido da Têmis. A linha completa da S-020 está em `feat/mapa-3d-motion` e precisa da mesma correção lá.

## Atualizações de status (2026-12-08)
- S-019 (segurança; linha completa ainda fora da main): PLANEJADA (handoff pendente). Dependência do domínio atendida (D-074); segue dependendo da S-017. Não iniciada por este registro: `api.malhaviva.com.br` ainda não existe (túnel não configurado).
