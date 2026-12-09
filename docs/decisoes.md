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
| D-067 | 2026-12-04 | Reabre D-065: rastreamento nos 8 ramais do modelo multi-ramal. Ramais com rastreio ativo em neon; sem rastreio, mesma cor da malha mais escura (apagado). Aprovado pelo Luciano ("Sim", 2026-12-04) e "liberado" para o Bloco 3 (S-054), em 2026-12-04 14:01 BRT | Pedido do Luciano; reversível |
| D-068 | 2026-12-04 | Estações do Deodoro passam a constar no Santa Cruz como estações atendidas; baseline de 23 estações e 22 trechos preservada. Aprovado pelo Luciano ("Sim", 2026-12-04) | Pertencimento em tabela própria; reversível |
| D-069 | 2026-12-04 | Ramais sem rastreio usam a cor da malha (sem cinza). Aprovado pelo Luciano ("Cor da malha", 2026-12-04) | Cores da imagem da malha de 03/12; reversível |
| D-070 | 2026-12-04 | Ramal declarado pelo usuário no seletor, com conferência no servidor (alternativa A da MÍMIR). Aprovado pelo Luciano ("1. Sim", 2026-12-04 14:07 UTC) | Reversível |
| D-071 | 2026-12-04 | As 13 estações do Deodoro fora do Santa Cruz aparecem no Santa Cruz como "parada depende do trem", sem ETA, até haver observação (`stop_status` NAO_CONFIRMADA). Aprovado pelo Luciano ("2. Ok", 2026-12-04 14:07 UTC) | Reversível |
| D-072 | 2026-12-04 | Lotação e check-in por (ramal, sentido, estação); nada é somado entre ramais. Aprovado pelo Luciano ("3. Separados por ramal", 2026-12-04 14:07 UTC) | Reversível |
| D-073 | 2026-12-04 | Corrigir a escala km × along antes da S-054 (etapa 1, sem migração). Aprovado pelo Luciano ("4. Sim", 2026-12-04 14:07 UTC) | Reversível |
| D-074 | 2026-12-08 | DECIDIDA: o domínio do projeto é `malhaviva.com.br`, informado pelo Luciano como registrado e ativo em 2026-12-08. Substitui a D-050 SOMENTE quanto ao domínio (compra/registro de `malhaviva.com.br`, ativo em 2026-12-08); o restante da D-050 permanece como estava. Destrava a S-019 na dependência do domínio. Situação em 2026-12-08: DNS no Registro.br; `api.malhaviva.com.br` ainda não existe (túnel não configurado) | Informação do Luciano |

D-028 a D-066 ainda não estão neste arquivo na main. A D-050 (domínio: "ainda não") fica **SUBSTITUÍDA pela D-074 somente quanto ao domínio** (`malhaviva.com.br`, ativo em 2026-12-08); marcar na própria linha quando ela entrar na main.
