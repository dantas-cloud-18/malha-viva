# ÍRIS: redação final dos textos de consentimento para o 0.1.9 (2026-12-02, 17:40 BRT)

PAPEL: ÍRIS → HEFESTO (aplicar), TÊMIS (revisar), MÍMIR (conferir o termo), ATENA (registrar). Só textos em pt-BR; nenhum código. Escopo pedido: só os textos (a UI de 3 blocos da S-043 fica fora). Base: `origin/main` (`strings.xml` de `feature/tracking`, `feature/trains`, `feature/auth`) e `docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md` (rascunho `beta-interno-0.2`, ainda não versionado).

## 1. Textos prontos (chave → texto)
Substituir o valor de cada `<string>` existente, sem mudar a chave nem os argumentos de formato. Sem a palavra "anônimo".

**`android/feature/tracking/src/main/res/values/strings.xml`**
```xml
<string name="tracking_notification_text">Compartilhando sua posição, sem login e sem ligação com sua conta.</string>
<string name="tracking_disclosure_anonymous">Os dados vão com um código da viagem, sem login e sem ligação com sua conta. Com poucos testadores, a equipe pode reconhecer quem está no trem. A Cloudflare, que leva o tráfego até nós, vê o IP de toda conexão.</string>
<string name="tracking_disclosure_delete">Neste teste, as posições ficam só na memória do servidor e não são gravadas no banco. Se isso mudar, o prazo máximo será de 7 dias, e só depois de você aceitar de novo. Os eventos do trem que saem da sua viagem (trem, estação e horário) ficam até 30 dias.</string>
<string name="tracking_disclosure_trim">Estamos testando um corte do começo e do fim da viagem. Ainda não garantimos esse corte: comece e pare o compartilhamento dentro da estação.</string>
```

**`android/feature/trains/src/main/res/values/strings.xml`**
```xml
<string name="trains_checkin_picked">Estação escolhida: %1$s. O aviso vale por 10 minutos, sem login e sem ligação com sua conta, e ajuda a mostrar a lotação.</string>
<string name="trains_checkin_active">Presença avisada por 10 minutos, sem login e sem ligação com sua conta.</string>
```

**`android/feature/auth/src/main/res/values/strings.xml`**
```xml
<string name="auth_gender_hint">Só para estatísticas agregadas, sem mostrar dados individuais. Nunca aparece para outras pessoas e não é usado junto com a sua localização nem com as suas viagens. Você pode mudar ou apagar depois em Privacidade e meus dados.</string>
```

**Status:** TÊMIS aprovou os textos (02/12, via coordenação) com 1 ajuste obrigatório, já aplicado em `tracking_disclosure_delete`: eventos do trem derivados da viagem (`train_events`) ficam até 30 dias (D-044; o termo já lista). Para `tracking_disclosure_trim` vale a versão **sem promessa** (sem 300 m e sem exceção de 250 m); a variante com 250 m abaixo fica descartada.

## 2. Por que cada texto ficou assim (evidência)
| Chave | Mudança | Base |
|---|---|---|
| `tracking_notification_text` | tira "anônima"; usa a fórmula pedida | Termo: "Não é anônimo" (linha 10). A notificação só comporta o essencial; a ressalva dos poucos testadores fica na divulgação |
| `tracking_disclosure_anonymous` | tira "anônima"; acrescenta a ressalva dos poucos testadores e a Cloudflare | Texto proposto pela TÊMIS no termo (linha 54); RIPD v0.2 N1 e N3 |
| `tracking_disclosure_delete` (a frase de "24 horas") | de "apagadas em até 24 horas" para "só na memória; se mudar, até 7 dias, com novo aceite" | Termo, tabela de dados: "hoje o servidor usa só na memória e não guarda no banco; se guardar, até 7 dias e só depois de novo aceite" (D-038, D-028). [VERIFICADO no termo; o fato de a posição não ser gravada vem do relatório do Hefesto no `ESTADO.md` de 02/12: `telemetry_points` = 0 por desenho]. **Depende de a S-020 não estar gravando no 0.1.9**; se a S-020 entrar antes, trocar por "As posições brutas são apagadas em até 7 dias." (nota do próprio termo, linha 54) |
| `tracking_disclosure_trim` | escolhi **tirar a promessa** (e não a opção "300 m exceto até 250 m de estações") | O termo diz que o corte "está em teste, não é garantia" e manda iniciar e parar dentro da estação. A exceção de 250 m eu não vi em código nem em documento: [DESCONHECIDO]; prometer um número sem verificar repetiria o erro dos 300 m. Se a TÊMIS/HEFESTO confirmarem a regra no `TripPipeline` com teste verde, a variante é: "O começo e o fim da viagem são cortados (cerca de 300 m, exceto até 250 m de estações), para ajudar a proteger sua casa e seu trabalho." |
| `trains_checkin_picked`, `trains_checkin_active` | tira "anônimo/anônima"; "sem login e sem ligação com sua conta" | [VERIFICADO] `StationCheckins.kt`: rota sem autenticação, só um UUID aleatório efêmero no aparelho, em memória, validade de 10 minutos; o IP serve ao limite de taxa e não é guardado com o check-in. A frase é verdadeira para o check-in |
| `auth_gender_hint` | tira "anônimas"; troca "nunca se liga" por "não é usado junto com" | Com poucos testadores, agregado pode identificar; "anônimas" é promessa que não fazemos no beta. A ligação entre posição e conta não existe por desenho (sem FK), mas "não é usado junto" é a afirmação que a equipe controla. Mudança mínima, defensável |

## 3. Alinhamento com o termo (`docs/lgpd/TERMO-CONSENTIMENTO-TESTADORES.md`)
O arquivo é rascunho da MÍMIR ainda não versionado e aguarda a TÊMIS: **não o editei**. Itens para a MÍMIR conferir e aplicar:
1. **Linha da localização na tabela** (já diz "só na memória; se guardar, até 7 dias e só depois de aceitar nova versão"): coincide com `tracking_disclosure_delete`. Manter e acrescentar nota: "Coincide com o texto do app 0.1.9".
2. **Bloco "Atenção: o app instalado (0.1.8) diz coisas que não podemos garantir"** (linhas 9 a 12): só vale para o 0.1.8. Para o 0.1.9 propor: "O app 0.1.9 diz o mesmo que este termo: a posição vai sem login e sem ligação com a sua conta, mas não é anônima; o corte do começo e do fim está em teste e não é garantido; hoje a posição fica só na memória do servidor." Manter o bloco antigo só para quem ainda tiver o 0.1.8.
3. **"Não é anônimo"** e **"inicie e pare dentro da estação"**: já coerentes com as strings novas.
4. **`policy_version`:** o 0.1.8 grava `2026-11-25`. Se os textos mudam, uma versão nova do aceite deveria ser gravada (MÍMIR, plano seção 5, item 4; o termo já avisa na nota da linha 52). A D-045 dispensou a G10 só para o campo de 02/12. [DECISÃO] da TÊMIS/ATENA: subir `policy_version` para `beta-interno-0.2` no 0.1.9 ou aceitar a divergência registrada.
5. Prazo de 24 h segue válido apenas como meta da versão pública futura; não aparece mais em nenhuma string do app.

## 4. Aceite (para o HEFESTO verificar)
1. `git grep -niE "an[ôo]nim" -- 'android/*/src/main/res/values/*.xml'` não encontra nada nos textos listados (resta a revisão de outros idiomas, se existirem).
2. `git grep -n "24 horas" -- 'android/feature/tracking/src/main/res/values/strings.xml'` vazio. Os `24 horas` de `feature/auth` (troca de contato) são outro assunto e **não** mudam.
3. `trains_checkin_picked` mantém `%1$s`; nenhum outro argumento muda; `lintDebug`, `ktlintCheck` e os testes de string/semântica verdes.
4. TalkBack lê a notificação inteira (texto longo cabe porque a notificação expande).

## DECISÕES PENDENTES
1. **TÊMIS:** aprovar os 6 textos e a frase de retenção; confirmar se `policy_version` sobe no 0.1.9.
2. **TÊMIS/HEFESTO:** a regra "exceto até 250 m de estações" existe e passa em teste? Se sim, usar a variante de `tracking_disclosure_trim` da seção 2; se não, vale o texto sem promessa.
3. **MÍMIR:** conferir e aplicar os itens 1 e 2 da seção 3 no termo.
4. **ATENA:** confirmar que a S-020 não grava posição antes do 0.1.9 (senão `tracking_disclosure_delete` muda para "até 7 dias").

## PRÓXIMO PASSO
TÊMIS revisa; HEFESTO aplica as 7 strings numa só alteração e roda `lintDebug` e `ktlintCheck`; MÍMIR atualiza o termo.
