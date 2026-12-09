PAPEL: ATENA. Handoff para o HEFESTO — servidor pronto para teste técnico (02/12, manhã).
Origem: ATENA, 2026-12-01 22:00 BRT, por delegação do Luciano. Não implemente nada fora desta lista.
(Numeração: a tarefa deste handoff é a S-025 no `docs/sprint.md`; a S-023 é a infra do domínio.)

## Escopo e limites
- É teste TÉCNICO (servidor local + 2º computador, GPS simulado). Sem teste de campo com o testador (faltam termo M3, S-019, S-020, domínio, condições da D-029).
- NÃO mexer nos containers oracle-*. Use a pilha local (backend-local.ps1 / compose mv-verifica) a partir da branch feat/s-017-observabilidade (da1558d).
- Sem merge e sem push para main.

## Arquitetura vigente (D-001, D-014, D-026, D-028, D-034)
App Android → Cloudflare Tunnel → Docker Compose (backend Ktor, Postgres/PostGIS 17, Valkey só cache) no PC local hoje; VM Oracle ARM depois; AWS é destino futuro. Telemetria bruta com TTL de 7 dias; session_audit 30 dias, sem IP e sem token; backup diário exclui telemetria bruta.

## Checklist (S-025)
1. Subir a pilha limpa a partir da branch, só com docker compose, sem passos manuais.
2. Flyway aplica V1 a V14 sem erro; PartitionMaintenance roda (V13).
3. No 2º computador, na mesma rede: GET /v1/health pela URL da LAN; cadastro, login e refresh (com e sem X-Auth-Reason: restore) por script; conferir session_audit (REFRESH/RESTORE, OK/UNKNOWN), sem IP nem token.
4. GPS simulado (gps_trajeto.py) → POST /v1/telemetry/*: o log existe, sem coordenadas nem token. telemetry_points pode ficar em 0 (gravação depende do consentimento da S-020); registre o que ocorreu.
5. Backup: script de pg_dump que exclui telemetry_points e telemetry_nonces; restaurar num banco descartável e conferir contagens.
6. Job de retenção: dado fora do TTL é apagado (testes existentes verdes).
7. Registrar em docs/testes/2026-12-02-servidor-pronto.md o que passou e falhou, com evidências sem coordenadas reais.

## Aceite
Os 7 itens com evidência. Falha não se esconde: diga o item e a causa. Termine com DECISÕES PENDENTES e PRÓXIMO PASSO.

## Fora do escopo
S-018 (TrackingTest), S-019, S-020, domínio, teste com o testador, APK novo.
