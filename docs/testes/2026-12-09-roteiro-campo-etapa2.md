# Roteiro de campo, Etapa 2 (para o TESTADOR)

Versão do roteiro: 2026-12-09. Para usar **depois** do APK final (PR 16).
Este arquivo é público: **não escreva aqui** nome, horário exato de viagem, coordenadas, endereço de servidor, senha nem código de acesso. Use só a palavra **TESTADOR**. Guarde as respostas preenchidas fora do repositório.

## Como usar (leia primeiro)

- Siga os cenários na ordem. Cada passo tem **o que fazer** e **o que deve acontecer**.
- Em cada passo marque **uma** opção: `OK`, `FALHOU` ou `OBS` (observação). Escreva a observação em poucas palavras.
- Se algo falhar, **não tente consertar**: não reinstale, não mude configuração do app. Anote e siga.
- Sem sinal de 4G ou tela apagada? Anote "sem sinal" ou "tela apagou" na observação. Isso evita culpar o app por problema da operadora.
- Tire print da tela quando o passo pedir. Não mostre senha nem dados pessoais no print.
- Você pode parar quando quiser (botão **Parar** no app).

Legenda do campo de resposta: `[ ] OK   [ ] FALHOU   Obs: ________`

## Antes de começar (preparação)

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| P1 | Horário automático ligado (Configurações > Data e hora). | Opção ligada. | `[ ] OK [ ] FALHOU Obs:` |
| P2 | Localização do app: "Permitir o tempo todo" e "Localização precisa" ligadas. | As duas opções ligadas. | `[ ] OK [ ] FALHOU Obs:` |
| P3 | Bateria do app em "Sem restrições". Celular com mais de 80% de carga. | Opção marcada; carga acima de 80%. | `[ ] OK [ ] FALHOU Obs:` |
| P4 | Anote o modelo do celular e a versão do Android (ex.: 8.1). | Modelo e versão anotados. | Modelo: ____ Android: ____ |
| P5 | Anote a versão do app (aba Conta ou tela Sobre). | Versão igual à informada pela equipe. | Versão: ____ `[ ] OK [ ] FALHOU` |
| P6 | Aceite o consentimento de localização. | Tela de consentimento aparece e o aceite é registrado. | `[ ] OK [ ] FALHOU Obs:` |

---

## Cenário 1. Japeri: tocar na estação e afastar o mapa

Objetivo: ver que o app mostra **só o ramal da estação tocada** e apaga os outros.

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 1.1 | Abra o mapa e toque na estação **Japeri**. | A estação fica destacada. | `[ ] OK [ ] FALHOU Obs:` |
| 1.2 | Espere **5 segundos** sem mexer. | O ramal de Japeri continua visível e colorido. Os **outros ramais ficam apagados** (bem fracos ou escondidos). | `[ ] OK [ ] FALHOU Obs:` |
| 1.3 | Sem tocar em outra coisa, **afaste o mapa** (zoom para fora, dois dedos). | O mapa afasta com fluidez. Os outros ramais **continuam apagados**; o destaque de Japeri não some nem pisca. | `[ ] OK [ ] FALHOU Obs:` |
| 1.4 | Toque num espaço vazio do mapa. | O destaque sai e os ramais voltam ao normal. | `[ ] OK [ ] FALHOU Obs:` |

## Cenário 2. Deodoro: "parada depende do trem" (D-071)

Objetivo: ver que o app **não inventa horário** onde a parada não é certa.

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 2.1 | Abra o ramal **Santa Cruz** e toque numa estação **dele**. | A estação mostra a previsão de chegada (ETA) normalmente. | `[ ] OK [ ] FALHOU Obs:` |
| 2.2 | Toque em uma estação que está **fora do ramal Santa Cruz**, mas na região de Deodoro. | Aparece o texto **"parada depende do trem"**. **Não** aparece minuto de espera (sem ETA). | `[ ] OK [ ] FALHOU Obs:` |
| 2.3 | Repita o 2.2 em uma segunda estação fora do Santa Cruz. | Mesmo resultado: "parada depende do trem", sem ETA. | `[ ] OK [ ] FALHOU Obs:` |
| 2.4 | Confira se o texto cabe inteiro na tela. | Nada cortado, nada sobreposto. | `[ ] OK [ ] FALHOU Obs:` |

## Cenário 3. Fonte do sistema a 130% sem cortar texto

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 3.1 | Configurações do celular > Tela > Tamanho da fonte: coloque no **maior** (cerca de 130%). Anote o que escolheu. | Fonte maior em todo o celular. | Escolhi: ____ |
| 3.2 | Volte ao app e abra o mapa e a tela de uma estação. | Textos maiores, **nenhuma palavra cortada** nem escondida atrás de botão. | `[ ] OK [ ] FALHOU Obs:` |
| 3.3 | Abra as telas de Conta, Consentimento e Ajustes. | Todos os textos legíveis; botões continuam tocáveis. | `[ ] OK [ ] FALHOU Obs:` |
| 3.4 | Anote **qual tela** cortou texto (se alguma). Print da tela. | Nenhuma tela com corte. | Tela: ____ |
| 3.5 | Volte a fonte ao tamanho normal. | Fonte normal. | `[ ] OK` |

## Cenário 4. Contraste das estações e cores por ramal

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 4.1 | Em ambiente **claro** (ao ar livre ou perto da janela), olhe o mapa com brilho médio. | Dá para ler o nome das estações sem esforço. | `[ ] OK [ ] FALHOU Obs:` |
| 4.2 | Compare as cores de **cada ramal**. | Cada ramal tem cor própria e **dá para distinguir um do outro**. Anote os dois ramais mais parecidos, se houver. | Parecidos: ____ |
| 4.3 | Olhe as estações em cima da linha. | Marcador da estação se separa bem da linha (borda ou contraste visível). | `[ ] OK [ ] FALHOU Obs:` |
| 4.4 | Se enxerga cores com dificuldade (daltonismo), diga se as cores bastam. | Ramais continuam distinguíveis (cor + nome). | `[ ] OK [ ] FALHOU Obs:` |
| 4.5 | Print do mapa inteiro. | Print guardado. | `[ ] OK` |

## Cenário 5. Trem fantasma (sumido ou duplicado)

Objetivo: o mesmo trem não pode aparecer duas vezes, nem sumir sem motivo.

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 5.1 | Fique 10 minutos olhando o mapa com o ramal de interesse aberto. Conte os trens que você vê. | Cada trem aparece **uma vez só**. | Vi ____ trens. `[ ] OK [ ] FALHOU` |
| 5.2 | Procure **dois trens no mesmo lugar** ou muito juntos, andando juntos. | Não deve acontecer. Se acontecer, anote a estação e a hora aproximada. | `[ ] OK [ ] FALHOU Obs:` |
| 5.3 | Procure um trem que **some do nada** no meio da linha e volta depois. | Não deve sumir sem motivo. Se sumir, anote a estação e quantos segundos ficou sumido. | `[ ] OK [ ] FALHOU Obs:` |
| 5.4 | Procure trem **parado** no mapa que você sabe que está andando (ou o contrário). | Posição do mapa combina com o que você vê da janela. | `[ ] OK [ ] FALHOU Obs:` |
| 5.5 | Se estiver **dentro do trem** com o compartilhamento ligado, confira se o **seu** trem aparece uma vez só. | Um único ícone para o seu trem. | `[ ] OK [ ] FALHOU Obs:` |

## Cenário 6. Fluidez de pan e zoom no Android 8.1

Faça este cenário no celular com **Android 8.1** (ou o mais antigo que você tiver).

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 6.1 | Arraste o mapa (pan) por 15 segundos em várias direções. | Segue o dedo sem travar nem "pular". | `[ ] OK [ ] FALHOU Obs:` |
| 6.2 | Dê zoom (aproximar e afastar com dois dedos) 5 vezes seguidas. | Zoom acompanha os dedos, sem demora para desenhar. | `[ ] OK [ ] FALHOU Obs:` |
| 6.3 | Com trens em movimento, repita o pan por mais 15 segundos. | Continua fluido, sem atraso notável. | `[ ] OK [ ] FALHOU Obs:` |
| 6.4 | Use o app por 5 minutos seguidos. | O app não fecha sozinho, o celular não esquenta demais. | `[ ] OK [ ] FALHOU Obs:` |
| 6.5 | Dê uma nota de 1 a 5 para a fluidez (5 = perfeita). | Nota 4 ou 5. | Nota: ____ |

## Cenário 7. Parada confirmada: 200 m e 30 s (não guardar posição bruta)

Regra do app: o trem só conta como "parado na estação" quando ficou **a até 200 m da estação por 30 s**. Posição bruta (GPS) **não é guardada**.
Faça com o compartilhamento ligado, **dentro do trem**, e só com o seu consentimento.

| # | O que fazer | Resultado esperado | Resposta |
|---|---|---|---|
| 7.1 | Dentro da estação de embarque, toque em **Compartilhar / "Estou no trem"**. Anote a hora do relógio. | Compartilhamento ligado, indicador visível. | Hora: ____ `[ ] OK [ ] FALHOU` |
| 7.2 | Viaje. Em cada estação onde o trem **parar mais de 30 s**, anote nome e hora. | Parada longa aparece como **parada confirmada** no app (pode levar alguns segundos). | `[ ] OK [ ] FALHOU Obs:` |
| 7.3 | Se o trem **passar direto** ou parar menos de 30 s, anote. | **Não** aparece parada confirmada. | `[ ] OK [ ] FALHOU Obs:` |
| 7.4 | Se o trem parar **longe da estação** (mais de 200 m, ex.: sinal fechado no meio da linha). | **Não** vira parada de estação. | `[ ] OK [ ] FALHOU Obs:` |
| 7.5 | Abra Ajustes/Privacidade e veja o que o app diz guardar. | Texto fala de parada confirmada, **não** de trajeto ou posição por segundo. | `[ ] OK [ ] FALHOU Obs:` |
| 7.6 | Na estação de chegada, toque em **Parar**. Anote a hora. | Compartilhamento desligado. | Hora: ____ `[ ] OK [ ] FALHOU` |
| 7.7 | Depois de parar, olhe o histórico do app (se existir). | Só aparecem paradas confirmadas, **nenhuma lista de pontos de GPS**. | `[ ] OK [ ] FALHOU Obs:` |

A equipe confere depois, no servidor, que só entraram paradas confirmadas e nenhuma posição bruta. Isso **não** é tarefa do TESTADOR.

---

## Resumo final (preencha ao terminar)

| Cenário | Resultado geral |
|---|---|
| 1. Japeri | `[ ] OK [ ] FALHOU` |
| 2. Deodoro (D-071) | `[ ] OK [ ] FALHOU` |
| 3. Fonte 130% | `[ ] OK [ ] FALHOU` |
| 4. Contraste e cores | `[ ] OK [ ] FALHOU` |
| 5. Trem fantasma | `[ ] OK [ ] FALHOU` |
| 6. Fluidez Android 8.1 | `[ ] OK [ ] FALHOU` |
| 7. Parada 200 m / 30 s | `[ ] OK [ ] FALHOU` |

Observações gerais (o que mais incomodou, o que mais gostou): ________

Antes de enviar, confira: nenhum nome, endereço de servidor, senha, código ou coordenada nas respostas.
