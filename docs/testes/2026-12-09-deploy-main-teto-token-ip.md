# Deploy da main no stack oracle e teto de tokens por IP (2026-12-09)

## Deploy
- Commit implantado: `a081fd6` (main com PRs #20 e #21). Só o serviço `backend` foi recriado; `db` e `tunnel` ficaram intactos.
- Antes: dump `pg_dump -Fc` do banco (legível por `pg_restore -l`, 777 itens) e tag de rollback da imagem anterior (`oracle-backend:pre-main-a081fd6`).
- Migrações: 15 validadas, schema já na versão 16, nada a aplicar.
- `GET /v1/health` responde 200 (dentro da rede do compose). O caminho `/health` sem prefixo dá 404.
- Variáveis de segurança presentes no contêiner (só tamanhos conferidos): segredo do piloto e código de convite; `DEV_INTEGRITY` = false.
- Log de subida: único ERROR é o aviso conhecido de `DEV_CAPTCHA=true` (captcha de piloto; não usar em produção aberta).

## Teto de 3 tokens por IP em 6 h
Regra: `POST /v1/telemetry/tokens` só gasta cota após atestação válida; o IP vem do **último** item de `X-Forwarded-For`.

Teste direto no backend (rede interna), com IPs de documentação (RFC 5737) e atestação HMAC válida:

| Passo | Resultado |
|---|---|
| Atestação inválida | 401, sem gastar cota |
| IP A, 4 chamadas, prefixo do XFF forjado diferente a cada uma | 201, 201, 201, **429** |
| IP B (outro último item) | 201 |

Conclusão: o teto de 3 por 6 h funciona e o prefixo forjado do XFF é ignorado (usa o último item).

## Atrás de um quick tunnel real (cloudflared descartável, derrubado ao fim)
Rodada via script do usuário, com atestação HMAC válida e prefixo de `X-Forwarded-For` forjado e diferente a cada chamada.

| Rodada | Resultado | Leitura |
|---|---|---|
| 1 | falhou antes de chamar | stderr do cloudflared abortou o script (PowerShell 5.1) |
| 2 | 401, 401, 401, 401 | timestamp em hora local, fora da janela de 5 min da atestação |
| 3 | 201, 201, 429, 429 | ver análise abaixo |

**Análise da rodada 3 (por contagem nos logs de acesso; o teto é em memória, não há tabela no banco):** o 429 da 3ª chamada veio do limitador de **emissão** (capacidade 5, reposição de 1 por minuto), não do teto de concedidos. Os 4 pedidos recusados (401) da rodada 2 gastaram esse limitador cerca de 100 s antes; sobraram ~2,7 pedidos, o que dá exatamente 201, 201 e depois 429, 429. O 401 não gasta o teto de concedidos (3 por 6 h), mas **conta** no limitador de emissão. Nenhum dos testes diretos entrou nesse balde: usaram IPs fictícios (RFC 5737).

Conclusão: **PASSOU com ressalva.**
- Provado atrás do túnel real: o backend usa o último item de `X-Forwarded-For` (o IP real); os prefixos forjados são ignorados, pois as chamadas 3 e 4 foram limitadas por IP apesar de prefixos diferentes.
- O teto de 3 por 6 h (4ª chamada = 429) foi provado direto no backend (seção acima), não atrás do túnel, porque a rodada 3 foi limitada antes pela emissão.
- Para um PASSOU limpo atrás do túnel: recriar o backend (zera os limitadores em memória) e rodar o script de novo, esperado 201, 201, 201, 429.

Tokens de teste: ficam só em memória (TTL curto) e somem ao recriar o backend; nada a limpar no banco. O túnel descartável foi removido pelo próprio script.
