# Roteiro de validação da onda 1 da Íris no ASUS (2026-12-02)

PAPEL: HEIMDALL. Só testa: não implementa, não gera APK novo de campo, não toca nos `oracle-*`. Quem executa: **Luciano**, com o ASUS na mão. Base: `main` em `aa102d4` (PRs 4 a 8: E1 tokens/ColorScheme, E8 diagnóstico em tela cheia, E3 erro do mapa e `StatusStrip`, E2 pílulas/marcador/anel). Fonte dos critérios: `docs/design/2026-12-02-iris-specs-onda1-hefesto.md` (seções 3.4, 4.4, 5.4 e 2). Sem coordenadas, IP, token ou senha em nenhum registro.

**Resumo.** 6 itens que só o aparelho valida. Tempo total estimado: **~1 h 40** (30 min de preparo, ~70 min de itens). Registro: `docs/testes/2026-12-02-validacao-onda1-iris-asus.md` (copie `docs/testes/_template.md`; modelo no fim deste arquivo). Capturas ficam **fora do repositório** (a tela Conta mostra dado pessoal); no registro vão só o nome do arquivo e o veredito.

---

## 0. Antes de começar: 3 cuidados

1. **Assinatura.** O app de campo (release 0.1.8) e o debug têm o mesmo `applicationId` (`br.malhaviva.app`) e **assinaturas diferentes**. Instalar o debug por cima do release **falha** (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`); é preciso `adb uninstall br.malhaviva.app`, o que **apaga sessão e consentimento** do aparelho (só login de novo). **Confirme qual aparelho é este** com `adb devices` (as ferramentas usam `192.168.0.105:5555`) **e se ele é o celular que guarda o 0.1.8 do campo**. Se for, o 0.1.8 pode ser reinstalado depois da cópia com o hash `ED7FC8E5…501F73` (`malhaviva-0.1.8.apk`, 75.265.704 bytes). Se for outro aparelho (o de teste do Luciano), nada a perder.
2. **Não use o checkout compartilhado** `C:\dev\malha-viva` para os builds (outras sessões trocam de ramo ali). Faça um clone limpo só para isto (item 0.2).
3. **Nada de segredo no repositório.** `conta-teste.txt` das ferramentas locais **não** vai para `docs/`.

## 0.1 Qual build instalar

Dois **debug** da `main`, ambos com o backend local pela LAN (como as sessões anteriores):
- **ANTES (linha de base do marcador): commit `8287c02`** (merge do PR 7, é a `main` imediatamente antes do E2/PR 8).
- **DEPOIS: commit `aa102d4`** (a `main` atual, com o E2).
O ANTES existe só para o item 4 (fps). Os itens 1, 2, 3, 5 e 6 usam o **DEPOIS**.

## 0.2 Como gerar (PowerShell, a partir de um clone limpo)

```powershell
git clone --no-checkout https://github.com/dantas-cloud-18/malha-viva.git C:\dev\malha-viva-validacao
cd C:\dev\malha-viva-validacao
git switch --detach aa102d4      # use 8287c02 para o ANTES
cd android
.\gradlew.bat :app:assembleDebug "-Pmalhaviva.apiBaseUrl=http://192.168.0.208:8080" --quiet
```
- **Rede do build:** o IP da LAN do PC (`192.168.0.208` hoje) precisa estar em `android\app\src\debug\res\xml\network_security_config.xml` **só durante o build** (uma linha `<domain includeSubdomains="false">192.168.0.208</domain>` ao lado de `localhost`), e **desfeita depois**: o script `C:\dev\mv-ferramentas-locais\build-celular.ps1` faz isso, mas tem o caminho `C:\dev\malha-viva` fixo; ajuste o caminho para o clone ou repita os passos à mão. O backend local precisa estar de pé (`backend-local.ps1`; `GET http://192.168.0.208:8080/v1/health` = 200).
- **Instalar:** `adb -s 192.168.0.105:5555 install -r C:\dev\malha-viva-validacao\android\app\build\outputs\apk\debug\app-debug.apk` (precisa do `uninstall` antes se houver o release; ver 0.0).
- **Conferir a versão/URL:** abrir o app e a tela Diagnóstico (item 1, passo 2): deve mostrar o endereço da LAN e origem `EMBUTIDA`.
- O app debug **no 4G não alcança o backend da LAN**: aparece "sem conexão" do servidor (esperado). O que o item 2 mede é o **estilo do mapa (OpenFreeMap)**, que não depende do backend.
- Tempo de preparo: clone + 2 builds + 2 instalações ≈ **30 min**.

---

## ITEM 1. `FLAG_SECURE` volta ao sair do Diagnóstico (E8) · ~5 min · build DEPOIS

Por quê: o `SecureScreen` liga a flag nas telas sensíveis (Entrar, Cadastro, Conta, dispositivos); a tela Diagnóstico **substitui** o conteúdo para a flag sair e o print funcionar ali; ao voltar, a flag precisa **voltar**. Só o aparelho mostra isso.

Passos:
1. Entre na aba **Conta** (logado). Tire um print (botões Liga + Volume− ou `adb exec-out screencap -p > conta1.png`). **Esperado: bloqueado** ("não é possível capturar" ou imagem preta). Anote **BLOQUEADO / NÃO**.
2. Abra o **Diagnóstico**: pressão longa no título "Dispositivos" da Conta (ou a linha "Diagnóstico" no fim da Conta). Tire um print. **Esperado: o print funciona** (tela Diagnóstico visível). Anote **LIBERADO / NÃO**.
3. Toque no **voltar** (ou gesto) e **volte à Conta**. Tire um print. **Esperado: bloqueado de novo.** Anote **BLOQUEADO / NÃO**.
4. Repita 2 e 3 a partir da tela **Entrar** (saia da conta, pressão longa no título).
5. Confira no Diagnóstico: cartões Veredito, Envios, Fila, Viagem, Servidor, Aparelho, Versão e o rodapé `Testar agora` / `Copiar diagnóstico` / `Compartilhar`; **nenhuma coordenada** na tela nem no texto copiado.

**PASSA** se: 1 bloqueado, 2 liberado, 3 bloqueado, e o mesmo a partir de Entrar. **FALHA** se o passo 3 deixar o print liberado (a flag não voltou: vazamento de tela sensível) ou o passo 2 continuar bloqueado (o Diagnóstico não resolveu o objetivo).

## ITEM 2. Limite de 8 s do mapa em 4G real e "Tentar agora" com o `MapView` atrás do erro (E3) · ~10 min · build DEPOIS

**Sem adb** (o 4G desliga o Wi‑Fi e a ponte do `adb`). Use um cronômetro ou a gravação de tela do aparelho.

**2a. Estilo do mapa no 4G, limite de 8 s.**
1. Desligue o Wi‑Fi; **só 4G**; confirme o ícone 4G. Em Configurações > Apps > Malha Viva > Armazenamento, **Limpar cache** (não "dados": evita deslogar).
2. Force-feche o app; abra; vá à aba **Trens** com o **mapa**. Cronometre do instante em que o mapa aparece na tela até **ver o estilo carregado** (ruas e estações). **Repita 5 vezes** (força-feche e limpe o cache entre as medições).
3. Anote os 5 tempos em segundos. **PASSA** se **todos < 8 s**; **ATENÇÃO** se algum ficar entre 6 e 8 s; **FALHA** (erro falso) se algum passar de 8 s **e o erro do mapa aparecer com o estilo ainda carregando**: nesse caso **pare e reporte** antes de fechar (risco já apontado pela MÍMIR). Anote também operadora e barras de sinal.

**2b. "Tentar agora" com o `MapView` atrás do erro.**
1. Ative o **modo avião**, abra o app, vá ao mapa. **Esperado:** o erro do mapa em **≤ 8 s** (título, texto, "Ver lista" e "Tentar agora"); **nunca quadro vazio**.
2. **Desative o modo avião** (volte ao 4G) e toque em **Tentar agora**. **Esperado:** o mapa carrega **sem recriar a tela** e sem quadro vazio no meio. Toque em "Tentar agora" **várias vezes seguidas** em 3 s: só **1 clique vale** (sem rajada).
3. Anote o tempo do erro (modo avião) e do carregamento após "Tentar agora".

**PASSA** se 2a todos < 8 s, 2b erro ≤ 8 s, mapa volta com "Tentar agora" e o limite de 1 clique por 3 s vale.

## ITEM 3. E3 em modo avião (erro ≤ 8 s e "Ver lista") e TalkBack · ~10 min · build DEPOIS

**Sem adb.**
1. App aberto em **Trens** (mapa). Ative o **modo avião**. Cronometre até o erro do mapa: **≤ 8 s**. Toque em **Ver lista**: a **lista de trens abre** (nada de quadro vazio).
2. Com o modo avião ainda ligado, espere ~10 s: a **faixa de status** (`StatusStrip`, 40 dp, com glifo e texto) deve aparecer ("Sem conexão. Posições de há N s." e o botão "Tentar agora"). **Desative o modo avião:** a faixa **some sozinha** ao voltar o sinal, sem reiniciar o app.
3. A faixa é **a mesma na lista e no mapa**, acima do conteúdo.
4. **TalkBack** (Configurações > Acessibilidade > TalkBack): ligue; no erro do mapa, passe o dedo/deslize e confirme que lê **título, texto e os dois botões, com rótulo e papel de botão** ("Ver lista", "Tentar agora"); o mesmo na `StatusStrip`. **Desligue o TalkBack** depois.
5. Anote os tempos e o que o TalkBack leu (frase por frase, resumida).

**PASSA** se: erro ≤ 8 s, lista abre, faixa aparece e some sozinha, TalkBack lê título, texto e botões com papel correto.

## ITEM 4. fps do marcador, antes e depois, com `fps-mapa.ps1` (E2) · ~25 min · builds ANTES e DEPOIS

Precisa de adb pela Wi‑Fi e do **trem simulado** no trecho denso (Campo Grande). Ferramenta: `C:\dev\mv-ferramentas-locais\fps-mapa.ps1` (mede pelo SurfaceFlinger; padrão `-Serial 192.168.0.105:5555 -Vezes 3`).

Preparo da cena (igual nas duas rodadas): backend local no ar; emulador com o GPS simulado (`$env:ANDROID_SERIAL='emulator-5554'; python -I C:\dev\mv-ferramentas-locais\gps_trajeto.py 14 900`, conforme o `ESTADO.md`; o celular só exibe o trem que vem do emulador); celular na **mesma Wi‑Fi**; app em **"Para Central"**, mapa visível; **mesmo dia, mesma bateria > 50 %, mesma temperatura (celular frio), brilho fixo, sem outros apps**.

Para **cada** build (ANTES `8287c02`, depois DEPOIS `aa102d4`):
1. Instale o build; abra o mapa; deixe **assentar 20 s**.
2. **Trecho denso (Campo Grande):** leve a câmera ao trecho denso e rode `.\fps-mapa.ps1 -Vezes 5`. Anote as 5 leituras de `mapa` (fps do mapa) e a média.
3. **Trecho vazio:** leve a câmera a uma área sem trem e repita `-Vezes 5`.
4. Anote o **horário**, a temperatura aproximada e a versão do build.

**Critério de parada (PRESSUPOSTO da spec):** se a **média do denso DEPOIS cair mais de 10 %** sobre o ANTES **do mesmo dia**, **pare e reporte à ATENA** (o marcador volta ao tamanho anterior). Referência histórica (ESTADO.md): denso 22 a 30 fps, vazio 37 a 46 fps. **PASSA** se denso DEPOIS ≥ 90 % do ANTES; o vazio é só registro.

## ITEM 5. Capturas claro/escuro de Trens, Viagem e Conta (E1/E2) · ~12 min · build DEPOIS

1. Configurações > Tela > **Tema escuro**: alterne entre claro e escuro (o app segue o sistema).
2. Para cada tema, capture **Trens**, **Viagem** e **Conta** (6 imagens). **A Conta está sob `FLAG_SECURE`**: o print vem preto; **fotografe a tela com outro aparelho** (sem mostrar dado pessoal; cubra nome e e-mail).
3. Confira em cada imagem: **nenhuma cor roxa do Material**; **bordas dos chips visíveis** (chip/filtro selecionado com borda e marca ✓ ou glifo); em **Trens** e **Viagem**, as pílulas dos **5 estados distinguíveis sem depender da cor** (glifo + texto); texto legível; marcador com borda; anel de compartilhamento a 100 % de opacidade na Viagem.
4. Com a **fonte do sistema a 130 %** (Configurações > Tela > Tamanho da fonte), confira o Diagnóstico: nada cortado e o rodapé alcançável com uma mão.

**PASSA** se não há roxo, as bordas dos chips aparecem, os 5 estados se distinguem sem cor, e nada corta a 130 %. Guarde as imagens **fora do repositório** e liste só os nomes.

## ITEM 6. Diagnóstico e URL da API só em debug (E8) · ~5 min · build DEPOIS (debug)

1. No **debug**: Diagnóstico > seção recolhida **Avançado**: deve existir **Endereço da API** com validação inline e **Salvar**/**Restaurar padrão**, e **Zerar contadores** com **confirmação**.
2. **Não toque** em "Salvar" nem em "Restaurar padrão" sem necessidade (mudam o estado do app).
3. **No release o campo não pode ser editado** (mostra só URL e origem). **Isto não dá para validar no aparelho sem um build release**, e a regra "sem APK novo" proíbe gerar um para o campo. Opções: (a) aceitar a validação por código (`BuildConfig.DEBUG` na tela) e pelo teste de unidade, **registrando "não validado em aparelho"**; ou (b) o Luciano autorizar um **release local descartável** (https obrigatório, assinado, nunca distribuído) só para este passo. **Decisão do Luciano.**

**PASSA (parcial)** se o debug tem tudo acima; o release fica **PENDENTE** até a decisão.

---

## Registro (copiar para `docs/testes/2026-12-02-validacao-onda1-iris-asus.md`)

| Item | Resultado (PASSOU / FALHOU / PARCIAL / NÃO EXECUTADO) | Medidas e observações |
|---|---|---|
| 1 FLAG_SECURE | | Conta: __ ; Diagnóstico: __ ; volta à Conta: __ ; Entrar: __ |
| 2a Estilo em 4G | | 5 tempos (s): __ __ __ __ __ ; operadora/sinal: __ |
| 2b Tentar agora | | erro avião: __ s ; "Tentar agora": __ s ; limite 1 clique/3 s: __ |
| 3 Avião e TalkBack | | erro: __ s ; Ver lista: __ ; faixa aparece/some: __ ; TalkBack: __ |
| 4 fps ANTES `8287c02` | | denso (5): __ (média __) ; vazio (5): __ (média __) ; hora/temp: __ |
| 4 fps DEPOIS `aa102d4` | | denso (5): __ (média __) ; vazio (5): __ (média __) ; variação do denso: __ % |
| 5 Capturas | | 6 imagens (nomes, fora do repo): __ ; roxo: __ ; bordas: __ ; 5 estados sem cor: __ ; fonte 130 %: __ |
| 6 Só em debug | | debug: __ ; release: PENDENTE/validado: __ |

Cabeçalho do registro: aparelho (modelo, versão do Android), data e hora, builds (hash do commit e `versionName` mostrado no Diagnóstico), quem executou, e o **estado do 0.1.8** (mantido/desinstalado/reinstalado).

## DECISÕES PENDENTES
1. **Luciano:** qual é o ASUS e ele guarda o 0.1.8 do campo? (se sim, o debug exige desinstalar o release e perder sessão e consentimento).
2. **Luciano:** item 6, validar o release só por código ou autorizar um release local descartável?
3. **Luciano/Hefesto:** o backend local e o emulador com GPS simulado ficam de pé para o item 4.
4. **ATENA:** regra de parada do fps (−10 %), limite de 8 s e faixa de 10 s seguem como PRESSUPOSTO; o resultado ajusta.

## PRÓXIMO PASSO
Luciano confirma o aparelho e a decisão do item 6, gera o ANTES e o DEPOIS (0.2), executa os 6 itens na ordem **1, 5, 6, 4** (os que usam Wi‑Fi e adb) e depois **3, 2** (modo avião e 4G, que derrubam o adb) e me manda o registro; eu consolido o veredito da onda 1 para a ATENA.
