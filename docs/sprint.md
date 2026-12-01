# Sprint

| ID | Tarefa | Responsável | Status (PROPOSTO/APROVADO/FEITO) |
|---|---|---|---|
| S-001 | Decidir hospedagem (AWS vs Oracle/túnel) e registrar | Luciano | FEITO (evidência: D-026 registrada em docs/decisoes.md, commit ca3274b) |
| S-002 | Criar VM Oracle ARM; IP público, portas 80/443, setup.sh (pendente; não bloqueia o teste local de 2026-12-01) | Luciano | PROPOSTO |
| S-003 | Testar APK 0.1.4 em campo; confirmar posições no banco | Luciano/Vinicius | PROPOSTO |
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
| S-021 | Backup diário do Postgres (obrigatório, ver D-026; antiga S-017 local) | Hefesto | PROPOSTO |
| S-022 | Deploy 100% em Docker, para migração futura à AWS (ver D-026; antiga S-018 local) | Hefesto | PROPOSTO |

## Bloqueios externos
- docs/trecho.md (lista de estações Realengo ↔ Santa Cruz) depende do Vinicius.
- docs/testes/ receberá o primeiro registro hoje (2026-12-01), depois do teste do Hefesto (S-016).
