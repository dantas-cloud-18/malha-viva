PAPEL: ATENA

# Briefing para a TÊMIS: revisão da S-017 (branch `feat/s-017-observabilidade`)

Escopo: commits `0bec954..52fca14` (S-017.1 a S-017.4). Revisão de leitura; ninguém rodou `ktlintCheck`, `detekt` nem testes nesta checagem.

## O que revisar
1. Log de `POST /v1/telemetry/*` (`TelemetryAccessLog.kt`, `IngestRoutes.kt`, `TokenRoutes.kt`): confirmar que não há coordenada, corpo, token ou chave. O `token_ref` é prefixo de 8 caracteres do SHA-256 do bearer: avaliar se basta como pseudônimo.
2. Auditoria de sessão (`V14__session_audit.sql`, `SessionAudit.kt`, `SessionService.kt`): sem IP e sem token. `device_id` vem de `current?.familyId` (igual a `devices.device_id`); o app só envia `X-Auth-Reason: restore`. Confirmar que isso cobre o P2 anterior.
3. Retenção: `sessionAuditDays = 90` (`Retention.kt`), acima dos 30 dias dos demais registros fechados e fora do plano. Recomendação da ATENA: **30 dias**, alinhado a `closedRecordDays`, salvo justificativa. Decisão da TÊMIS/MÍMIR.
4. Diagnóstico no app (`ServerDialog.kt`, `HealthProbe.kt`, `ApiBaseUrl.kt`): o dialog agora mostra URL e origem. O P0 (menu sem trava no release) segue aberto para a S-019. Avaliar se a exposição extra agrava o P0.
5. P1 `*.trycloudflare.com` (`AppModule.kt`, lista passada ao `ServerDiscovery`): continua aberto, S-019.
6. Contrato: `contracts/openapi.yaml` descreve a auditoria; conferir.

## Saída esperada
Parecer com: aprovado / aprovado com ressalvas / reprovado; itens P0, P1, P2; decisão sobre os 90 dias; o que deve entrar no RIPD.

## Fora do escopo
S-019, S-020, infra do domínio. Não mexer nos containers `oracle-*`.
