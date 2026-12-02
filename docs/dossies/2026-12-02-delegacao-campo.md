PAPEL: ATENA. Delegação para o campo de 02/12 (Vinicius, Realengo → Santa Cruz).
Origem: pedido do Luciano em 2026-12-02 02:41 UTC ("delegue tudo que falta para os respectivos agentes para termos uma estrutura onde testar amanhã"). Fonte do estado: `docs/testes/2026-12-02-roteiro-campo-vini.md` (portões G1 a G12) e os branches em 2026-12-02 02:40 UTC.
Regras que valem para todos: não tocar nos `oracle-*` sem a autorização já dada (reinício único do `oracle-tunnel` para o C1, feito pelo Hefesto); sem merge em `main` nem em `feat/mapa-3d-motion`; cada agente commita só os seus arquivos; nada com coordenadas, IP, token ou senha em documento; termine cada resposta com DECISÕES PENDENTES e PRÓXIMO PASSO.

## Ordem
1. **Esta noite** (sem dependência do campo): Hefesto G9 e G12; MÍMIR D-044; TÊMIS parecer da S-017; todos os commits atrasados.
2. **Amanhã cedo, antes do Vini sair:** Heimdall G3, G6, G8, G11; Hefesto G7 (linha de base na hora) e URL atual do Gist.
3. **Durante o campo:** Heimdall mede; Hefesto roda as consultas e o reinício do túnel uma vez (C1).
4. **Depois do campo:** expurgo na ordem da Parte 5 do roteiro; Hugin analisa; Atena consolida.

## HEFESTO
| Tarefa | Portão | Aceite |
|---|---|---|
| Confirmar `-NoDump` como padrão do expurgo e que nenhum dump prévio do banco é feito (E0) | G9 | Registro curto no roteiro ou na sessão dele, com o comando exato |
| Ensaio do expurgo de `train_events` com `purge-window` numa pilha descartável/local, nunca nos `oracle-*` | G12 | Contagens antes e depois, sem coordenadas, em `docs/testes/` |
| Refazer a linha de base na hora (`campo-consultas.ps1 -Modo baseline`) e entregar ao Heimdall | G7 | Contagens de `accounts`, `devices`, `consents`, `consent_events`, `session_audit`, `train_events`, `telemetry_points` |
| Entregar ao Heimdall a **URL atual do Gist** e manter pronto `oracle-tunnel-gist.ps1 -Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL` | G6, G6b | Health 200 pela URL pública; Gist com a mesma URL; se o túnel reiniciar, o Gist é republicado (D-043, login do `gh`) |
| Apagar o dump `oracle-pre-s026` em até 24 h depois do campo (D-043) | pós-campo | Registro com a hora |
| **Só depois do campo, se houver tempo:** S-034 (retenção de `train_events`, 30 dias, D-044) e S-035 (`LgpdRoutesTest`); ambas APROVADAS pelo Luciano | S-034, S-035 | Testes verdes; não bloqueiam o campo |
| Fazer commit do estado dele no próprio branch | todos | Estado em `docs/sessoes/` |

## HEIMDALL
| Tarefa | Portão | Aceite |
|---|---|---|
| Conta própria do Vini, criada por ele, com senha exclusiva (G3) | G3 | Confirmação do Vini; o primeiro refresh `UNKNOWN` e o pedido de login são esperados, não falha |
| Relógios: horário automático no celular (print do Vini) e PC em BRT (`w32tm /query /status`) | G8 | Print e saída do comando |
| Print do health no celular, **da URL atual do Gist** que o Hefesto passa | G6 | Print com a URL e o status 200 |
| Print do menu Servidor antes de sair; se sair preto, foto de outro aparelho ou ditado de versão e URL | G11 | Imagem ou texto registrado |
| Conduzir o roteiro, registrar T0 pela regra `gist_raw_estavel_3_leituras_seguidas` e o trajeto Realengo → Santa Cruz (K = 1) | campo | Registro em `docs/testes/` com horários UTC |
| Registrar a divergência de `policy_version` como anomalia aberta (aceita pela TÊMIS) | G10 | Anomalia no relatório |

## MÍMIR
| Tarefa | Aceite |
|---|---|
| Alinhar RIPD v0.2, `RETENCAO.md` e o texto de consentimento à D-044: **30 dias para `train_events`, 7 dias para telemetria bruta** | Os três textos dizem o mesmo; `policy_version` coerente com o termo |
| Se o Luciano aprovar a linha do termo sobre a `policy_version` (decisão pendente abaixo), incluí-la no termo `beta-interno-0.2` | Linha: "o aplicativo registra internamente a versão `2026-11-25`; este termo é a versão `beta-interno-0.2`" |
| Commitar os arquivos que ainda estão só no disco: RIPD v0.2, termo, critérios C1/C3 v2 e os três de `docs/design/` | Commit próprio, sem tocar nos de outros agentes |

## TÊMIS
| Tarefa | Aceite |
|---|---|
| Parecer final da S-017 (branch `feat/s-017-observabilidade`) | Aprovado, com ressalvas ou reprovado; P0/P1/P2; decisão sobre os 30 dias de `session_audit` (D-031) |
| Confirmar a revisão do roteiro de campo, já feita para G1 e G10 | Registro no roteiro |
| Revisão de E8 e E9 (UI): **não bloqueia o campo** | Depois do campo |

## HUGIN
| Tarefa | Aceite |
|---|---|
| Completar o texto sobre os segredos do Gist | Texto fechado; o token amplo segue com risco aceito (D-041) |
| Commitar o parecer do campo abortado | Arquivo versionado |
| Depois do campo: análise somente leitura do log, de `train_events` e de `session_audit`, contra `CRITERIOS-ACEITE-v2.md` | Relatório sem coordenadas nem IP |

## ÍRIS
| Tarefa | Aceite |
|---|---|
| Corrigir a frase "E1 a E4 e E10 cabem antes do reteste" para refletir o APK 0.1.8 congelado (D-037) | Documento coerente com D-037 |
| Commitar `docs/design/` | Versionado; nenhum código |

## ARGOS
| Tarefa | Aceite |
|---|---|
| Explicar o escopo de `docs/auditoria/2026-12-02-argos-compactacao.md` e commitá-lo | Escopo em uma frase no próprio arquivo |

## LUCIANO (decisões pendentes)
1. **Linha do termo sobre a `policy_version` (G10):** o HEIMDALL diz que, sem ela, o G1 não fecha; você aceitou o termo "como está". Aceitar a linha extra ou dispensá-la também.
2. Marcar APROVADO as etapas de UI (S-028 a S-033) só depois da S-018 verde. Não faz parte do campo.
3. Autorizar o campo ("pode sair") depois que o Heimdall fechar os portões da manhã.

## ATENA
- Atualizar `docs/sprint.md` com o estado real depois de confirmar o que cada commit do Hefesto entregou.
- Registrar a decisão sobre o G10 quando o Luciano responder.
- Consolidar o campo depois do relatório do Heimdall e da análise do Hugin.
