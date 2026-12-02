# Decisões

Fonte: consolidação Atena 2026-12-01 (`docs/dossies/2026-12-01-atena-consolidacao.md`). Datas das decisões originais ausentes nas extrações.

| ID | Data | Decisão | Motivo |
|---|---|---|---|
| D-001 | [DATA AUSENTE] | Backend próprio Kotlin + Ktor, AWS sa-east-1 (ECS/Fargate, RDS PostgreSQL/PostGIS, ElastiCache) | Escolha do Luciano. Pendente: C-1 (Oracle/túnel) (AWS = destino futuro, ver D-026) |
| D-002 | [DATA AUSENTE] | Supabase segue no ar para o PWA até paridade comprovada | Validar antes de trocar |
| D-003 | [DATA AUSENTE] | @handle público; senha/telefone/e-mail ocultos, só recuperação | Privacidade |
| D-004 | [DATA AUSENTE] | Compartilhamento de viagem após a V1, com RIPD próprio, bloqueado para menores | LGPD |
| D-005 | [DATA AUSENTE] | Ingestão HTTPS em lote no Ktor; MQTT só se a medição exigir | Simplicidade |
| D-006 | [DATA AUSENTE] | Retenção de telemetria bruta 24 h no backend novo (Supabase 30 d) | Escolha do Luciano; máx. real 25 h |
| D-007 | [DATA AUSENTE] | Partições por hora (UTC) mantidas pelo backend; sem pg_cron/pg_partman/TimescaleDB | RDS não oferece |
| D-008 | [DATA AUSENTE] | Redis/Valkey só cache; `expires_at` no Postgres é a verdade | Consistência |
| D-009 | 2026-12-01 | Monorepo oficial em `C:\dev\malha-viva`, fora do Drive | Evitar sincronização; confirmado pelo Luciano |
| D-010 | [DATA AUSENTE] | Plano da Fase 1 e instalações aprovados (JDK 21, Docker, Android Studio, gh, Terraform, AWS CLI, Gradle 9.9.2) | — |
| D-011 | [DATA AUSENTE] | Mediana ponderada ou média aparada, no lugar da média ponderada | Robustez a outliers |
| D-012 | [DATA AUSENTE] | Critério da BRIEF 3.5 no lugar de "96% / zero gaps" | — |
| D-013 | [DATA AUSENTE] | Tempos da viagem v-08d8e02a como asset JSON no APK | Simples, sem backend |
| D-014 | [DATA AUSENTE] | Piloto: Oracle Always Free (SP) + fallback PC via túnel Cloudflare. [CONFLITO C-1] | Custo zero (vigente, ver D-026) |
| D-015 | [DATA AUSENTE] | Tela escondida "Servidor" para trocar endereço | Evitar novo APK |
| D-016 | [DATA AUSENTE] | Build de piloto com integridade de teste; Play Integrity real só na loja | Piloto sem Play |
| D-017 | [DATA AUSENTE] | Polling 5 s atrás de trycloudflare (sem SSE) | Túnel não entrega SSE |
| D-018 | [DATA AUSENTE] | Máscaras de data/celular e mostrar senha | Pedido do Luciano |
| D-019 | [DATA AUSENTE] | Envio ao vivo a cada 5 s | Pedido do Luciano |
| D-020 | [DATA AUSENTE] | Mapa OSM, silhueta de trem, toggle Lista/Mapa, traçado real | Pedido do Luciano |
| D-021 | [DATA AUSENTE] | Trem parado não é descartado; MAX_AGE 180 s | Trem sumia em campo |
| D-022 | [DATA AUSENTE] | APK direto, sem release no GitHub | Escolha do Luciano |
| D-023 | [DATA AUSENTE] | K=1 para publicar trens | Decisão de produto |
| D-024 | [DATA AUSENTE] | Gênero em stand-by (`GENDER_ENABLED=false`) | Escolha do Luciano |
| D-025 | [DATA AUSENTE] | Limite lateral 60 m (app) / 150 m (servidor) [INCERTO] | — |
| D-026 | 2026-12-01 | DECIDIDA: Hospedagem = Oracle Cloud Always Free (ARM) + Cloudflare Tunnel. Deploy 100% em Docker para permitir migração futura para a AWS. Backup diário do Postgres é OBRIGATÓRIO. Revisar quando houver tráfego real ou receita. Resolve C-1: D-014 passa a vigorar; D-001 (AWS) fica como destino de migração futura | Escolha do Luciano; custo zero (orçamento R$ 100) |
| D-027 | 2026-12-01 | DECIDIDA: commits feitos pelos agentes mantêm o trailer "Co-Authored-By: Claude <noreply@anthropic.com>". Commits manuais ficam sem o trailer. Resolve C-2 (substitui a regra 8 do BRIEF para commits de agentes) | Escolha do Luciano |
| D-028 | 2026-12-01 | DECIDIDA (beta interno): telemetria bruta (`telemetry_points`) com opt-in e retenção de 7 dias, só se houver consentimento de localização; log de refresh com IP e user-agent por 30 dias; `train_events` por 30 dias; exclusão por titular manual, por janela de tempo, enquanto houver 1 testador; `segment_stats`/V15 adiado até 5 ou mais testadores. Substitui D-006 (24 h) só no beta; reavaliar antes de abrir ao público. Detalhes: `docs/lgpd/RIPD-v0.2-beta-interno.md`. Critérios C1/C3: `docs/testes/CRITERIOS-ACEITE-v2.md` | Opção C reduzida, aprovada por Luciano |
| D-029 | 2026-12-01 | RISCO ACEITO pelo Luciano: token do Gist NÃO será revogado agora. Condições obrigatórias antes do reteste: (a) 2FA ligado na conta dona do Gist, confirmado pelo Luciano; (b) escopo do token verificado = só `gist`; se for maior, gerar novo token só `gist` e trocar, sem revogar o antigo antes de o novo funcionar; (c) conta de teste com senha exclusiva; (d) após a migração, Gist aponta para api.malhaviva.com.br ou fica vazio. Sem (a) e (b) confirmados não há reteste. Decidido pela ATENA por delegação do Luciano | Evita pôr o piloto em risco sem fechar a porta do Gist; parecer da TÊMIS |
| D-030 | 2026-12-01 | IP no log de refresh: a S-017 NÃO grava IP. Na S-019, IP só em eventos FAIL e REUSE, truncado (/24 IPv4, /48 IPv6), 30 dias; prazo e base legal sujeitos ao Encarregado (Marco Civil art. 15). Decidido pela ATENA por delegação | Minimização LGPD; detecção de reuso não precisa de IP |
| D-031 | 2026-12-01 | `session_audit`: retenção 30 dias (não 90); CHECK de `result` alargado (OK, FAIL, REUSE, EXPIRED, REVOKED, UNKNOWN) na V14 antes do merge; TrackingTest (4 falhas) fica na S-018, fora da S-017, e o PR só entra com o check android verde. Decidido pela ATENA por delegação | Alinhado à D-028 e ao parecer da TÊMIS |
| D-032 | 2026-12-01 | CONFIRMADAS pelo Luciano, por escrito no chat (2026-12-01 21:20 UTC): M1 telemetria "C reduzida"; M2 TTL de 7 dias no beta (reavaliar 72 h antes do público); M3 termo escrito do Vini antes do reteste; T1 sem assinatura do Gist, migração direta para o domínio; T2 prazo de 08/12; T3 entrada manual só no flavor dev; T4 refresh vinculado ao `device_id`. Registro das decisões enviadas pela ATENA externa em 2026-12-01 18:00 BRT | Confirmação explícita do Luciano; as condições da D-029 continuam valendo |
| D-033 | 2026-12-01 | O teste de amanhã cedo (02/12) é TÉCNICO: servidor local + 2º computador, GPS simulado. NÃO há teste de campo com o Vinicius antes de M3 (termo), S-019, S-020, domínio e condições da D-029. Decidido pela ATENA por delegação do Luciano | Evita coletar dado pessoal sem consentimento e sem TTL |
| D-034 | 2026-12-01 | Backup diário do Postgres EXCLUI telemetry_points e telemetry_nonces (compatível com TTL de 7 dias da D-028). Teste de restauração obrigatório. Decidido pela ATENA por delegação | Resolve o conflito D-026 × D-028 |
| D-035 | 2026-12-01 | A branch feat/s-017-observabilidade não é mergeada agora; testes rodam a partir da branch. Merge só via PR para main, com checks verdes (incl. android, após a S-018) e aprovação do Luciano | CLAUDE.md: nunca commitar na main; PR só com checks verdes |
| D-036 | 2026-12-01 | Luciano decidiu (22:24 e 22:26 BRT) fazer teste de campo com o celular do Vinicius em 02/12, revogando a D-033 só para esse teste. Luciano AUTORIZOU subir o backend da1558d (S-017) nos oracle-* com backup completo do oracle-db e rollback, sem tocar no túnel nem no APK 0.1.8. Luciano SE COMPROMETEU a cumprir ANTES de o Vini sair: termo aceito por escrito com controlador preenchido, maioridade, 2FA e escopo do token do Gist (D-029 a,b) e conta de teste com senha exclusiva; o cumprimento AINDA NÃO FOI VERIFICADO por ninguém. Luciano NÃO aceita sair sem expurgo; mitigação provisória da ATENA em S-027 | Sem a S-020 não há TTL automático nem opt-in novo. Fonte: respostas "Sim, não e sim" do Luciano às 3 perguntas da ATENA (mensagem cmsg_01Xq4q2sVdNcLy6xvVzArHroRgKKjNBGHqiHqZMpLG2jVD) e mensagem das 22:24 |
| D-037 | 2026-12-02 | O APK 0.1.8 fica CONGELADO para o campo de 02/12; a UI nova é gerada em build separado e não vai ao campo antes de: S-018 verde, E9 corrigido (sem os trechos "Anônimo" e "300 m" enquanto não forem verdadeiros no beta) e revisão final da TÊMIS. Decidido pela ATENA por delegação do Luciano; E5 e o aceite "mapa ≥ 45% em 360×640" aguardam o Luciano | Mistura de efeitos de UI com os critérios C1/C3 do campo (plano do MÍMIR); consentimento tem de bater com a prática. Etapas propostas: S-028 a S-032 |
| D-038 | 2026-12-02 | Prazo de retenção declarado no consentimento do beta: 7 dias. Luciano respondeu "7 dias então" (2026-12-02 01:50 UTC, 2026-12-01 22:50 BRT). O prazo para a versão pública NÃO foi decidido por ele nesta mensagem; reavaliar 72 h antes do público (M2/D-032) | Consistente com D-028 e M2 |
| D-039 | 2026-12-02 | Luciano disse "Liberado" (2026-12-02 01:56 UTC, 2026-12-01 22:56 BRT) à pergunta da ATENA "dizer liberado para a E1 e, se quiser, a E5 (Bloco 3)": trava de nível Bloco 3 do CLAUDE.md LIBERADA para E1 (S-028) e E5. Isso NÃO aprova a implementação: S-028 e a etapa E5 continuam PROPOSTO até o Luciano marcar APROVADO e até o Portão 0 (S-018 verde). Critério de aceite da S-028: não altera nada do iOS (pausado) | CLAUDE.md Bloco 3 |
