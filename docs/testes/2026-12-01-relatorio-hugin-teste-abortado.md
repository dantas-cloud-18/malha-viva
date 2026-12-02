# Relatório para HUGIN: teste de campo 0.1.8 abortado (2026-12-01)

> **SUBSTITUÍDO (17:55 BRT).** O parecer do Hugin (`2026-12-01-parecer-hugin-teste-abortado.md`) mostrou que a causa e a severidade abaixo estavam erradas: o celular chegou ao servidor local (24 `train_events`, consentimento, 9 refresh tokens) e `telemetry_points` nunca recebe linhas. A correção está na seção "CORREÇÃO do registro" de `2026-12-01-servidor-local.md`. Este texto fica só como histórico.

De: HEIMDALL. Para: HUGIN. Registro analisado: **o teste de campo das 17h (APK 0.1.8, tag `v0.1.8` = `0bec954`), abortado por decisão do Luciano às 17:03 BRT.** Evidência bruta: `docs/testes/evidencias-2026-12-01/`. Registro completo: `docs/testes/2026-12-01-servidor-local.md` (seção "Teste de campo 0.1.8").

## Resumo
O Vinicius iniciou o compartilhamento às 16:44 BRT (hora informada por ele; sem print). Em 19 minutos nenhum ponto de telemetria nem evento de login/cadastro do celular chegou ao servidor local, apesar de o health pelo túnel estar 200 do PC. O Vinicius relatou o app logado, na versão certa e funcionando, e refez o login (~16:59), sem efeito no servidor. O teste foi abortado sem reinício do túnel, sem T0/T1 e sem trajeto medido.

## Esperado × observado
| Item | Esperado | Observado |
|---|---|---|
| Envios após o início | ao menos 1 lote em até 60 s (pré-condição trocada em 16:45); lotes de ~5 s | `telemetry_points` = **0** às 16:49, 16:53, 16:56, 17:00 e 17:03 (BRT) |
| Cadastro/login do celular | `signup`/`login` em `access_logs` com IP do 4G | só `signup` 15:51:26 e `login` 15:51:36, **com o IP público do PC** (da validação do Hefesto); nada do celular, nem após o novo login |
| Health pelo túnel (PC) | 200 | 292 de 294 leituras = 200 (19:13Z–20:03Z); 2 falhas em 16:17:24 e 16:17:42 BRT (queda do `mv-tunnel` de ~17–27 s, mesma URL, antes do teste); latência 68–318 ms (mediana 90) |
| Health em 4G (celular) | 200 | `{"status":"ok"}`, print 16:29 BRT (relato: 16:24); endereço truncado no print |
| Servidor/túnel | estáveis | `mv-tunnel` e servidor sem erro desde 16:17; processo do servidor não reiniciou |
| Critérios C1 (≤ 3 min), C3 (lacunas) | avaliados | **não avaliáveis** (sem T0, sem T1, 0 pontos); C2 (health) 200 só na visão do PC |

## Causa provável (todas inferência; o backend não tem log de requisições)
O app **não está alcançando este servidor** (ou nem chega a chamar `/v1/...` aqui), embora a rede PC→túnel→servidor esteja sadia. Hipóteses, da mais à menos provável:
1. O app usa outro endereço: o `oracle-tunnel-1` (também `*.trycloudflare.com`, aceito pela trava de host) ou o endereço embutido (túnel extinto `unwrap-vampire-alexander-elected`), porque a descoberta pelo Gist não ocorreu ou falhou.
2. Login e telemetria falham antes de chegar aqui (cache de sessão/URL antigo de um build anterior, ex.: o 0.1.8 código 8 de 26/11).
3. O compartilhamento não está ativo de fato (consentimento, localização, segundo plano).
4. Envio rejeitado (integridade/captcha de dev, 401): indistinguível de "não enviou" sem log.
Contra a hipótese "app logado neste servidor": um login feito aqui apareceria em `access_logs` (o servidor registrou o das 15:51).

## Severidade
**P1.** O objetivo do dia (teste em campo com 4G) não pôde ser feito e a causa não está identificada; não há perda de dados nem falha de segurança comprovada. Sobe para P0 se ficar confirmado que o app em campo fala com outro backend (dados de localização indo para onde não se espera).

## Papel responsável
- **HEFESTO**: investigar a descoberta do servidor no app (qual URL o app usou, falha do Gist/CONFIG_URL, sessão herdada) e adicionar **log de acesso/rejeição de `POST` de telemetria e de requisições** no backend (item de sprint futura já registrado, junto com o descarte pelo `sanitize`).
- **ATENA**: decidir se há reteste, e sob qual plano reserva (URL fixa do túnel; sem novo APK nesta janela).
- Dantas/Luciano: levantar o estado do `oracle-backend-1`/`oracle-tunnel-1` sem alterá-los, para descartar a hipótese 1.

## Dado que faltou coletar
- Print/versão do app (Configurações > Sobre), tela do compartilhamento e hora de início com print (o teste começou "sem prints").
- URL de fato usada pelo app (log do celular via adb/logcat, ou tela de diagnóstico; o release não tem menu "Servidor").
- Registro de requisições do backend e do túnel (hoje só há `received_at` no banco e o health do PC).
- Contagem de requisições no `oracle-backend-1`/`oracle-tunnel-1` (não consultados: proibido mexer) para testar a hipótese 1.
- Health de 4G durante toda a janela (só há um ponto, 16:29); o monitor mede o PC, não o celular.
- Confirmação item a item do celular (localização "sempre", bateria, horário automático): ficou "declarada, sem print".

## Anomalias secundárias (não causa do aborto)
- Duas microquedas do `mv-tunnel` no dia (15:48 e 16:17 BRT), sem troca de URL (QUIC `no recent network activity`).
- 4 testes falhando em `core:domain` `TrackingTest` (limite lateral/precisão e `sanitize`), antigos, fora do escopo do teste.
- Risco S-015: túnel público expõe o servidor local com `MALHAVIVA_DEV_INTEGRITY`/`MALHAVIVA_DEV_CAPTCHA`; Gist público.

## DECISÕES PENDENTES
1. ATENA/Luciano: reteste (quando e com qual plano reserva) ou adiar.
2. HEFESTO: priorizar log de requisições e diagnóstico da URL usada pelo app antes de qualquer reteste.

## PRÓXIMO PASSO
HUGIN analisa este registro; Dantas/Luciano levantam, só em leitura, a URL e o estado do `oracle-*` para confirmar ou descartar a hipótese 1.
