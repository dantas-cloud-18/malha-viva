# Validação da onda 1 da Íris no ASUS (2026-12-02), registro

PAPEL: HEIMDALL. Roteiro: `docs/testes/2026-12-02-roteiro-validacao-onda1-iris.md`. Base: `main` `aa102d4` (PRs 4 a 8). Executa: Luciano, com o Heimdall conduzindo. Sem coordenadas, IP, token ou senha; capturas ficam fora do repositório. Horários em BRT.

## Autorização
Luciano autorizou seguir com o ASUS (19:29Z / 16:29 BRT), **ciente de que o release 0.1.8 será desinstalado e reinstalado depois pelo hash**. Ordem dos itens: **1, 5, 6, 4, 3, 2**.

## Preparo (16:30 BRT)
| Verificação | Resultado |
|---|---|
| APK 0.1.8 para reinstalar | **OK**: `C:\dev\malha-viva\malhaviva-0.1.8.apk`, 75.265.704 bytes, SHA-256 `ED7FC8E5D3C792ACC787A47C6C7260396AF6BBC6F48D0964302964AB8B501F73` (confere) |
| Aparelho no adb | **NENHUM aparelho conectado** (`adb devices` vazio; daemon iniciado agora) |
| Backend local pela LAN (`http://192.168.0.208:8080/v1/health`) | **FORA DO AR** (sem resposta); necessário para o item 4 |
| IP da LAN do PC | `192.168.0.208` |
| `fps-mapa.ps1` | existe em `C:\dev\mv-ferramentas-locais\` |
| Clone limpo `C:\dev\malha-viva-validacao` | **ainda não criado** |
| Builds ANTES (`8287c02`) e DEPOIS (`aa102d4`) | **pendentes** |
| Estado do aparelho antes | _a preencher: modelo, Android, versão do app instalada, se é o ASUS do 0.1.8 do campo_ |

## Resultados por item
| Item | Resultado | Medidas e observações |
|---|---|---|
| 1 FLAG_SECURE | **PASSOU nas duas rotas: Entrar e Conta** | Entrar: bloqueado, Diagnóstico liberado, volta bloqueada. Conta: bloqueada nos dois temas (0 byte), Diagnóstico aberto pela linha da Conta liberado (207 KB), **volta à Conta bloqueada (0 byte, 17:03)**. Ver "Item 1, execução" e "Fechamento" |
| 5 Capturas claro/escuro | **PARCIAL: Trens e Viagem capturados; chip selecionado FALHOU a regra da spec; Conta e 5 estados pendentes** | Ver seção "Item 5, execução" |
| 6 Só em debug | **PASSOU: debug no aparelho; release por código** (decisão do Luciano, 16:32 BRT) | debug: Avançado com Endereço da API, Salvar, Restaurar padrão e Zerar contadores com confirmação (16:44). Release: ver "Item 6, validação por código" |
| 4 fps ANTES `8287c02` | pendente | |
| 4 fps DEPOIS `aa102d4` | pendente | |
| 3 Avião e TalkBack | pendente | |
| 2a Estilo em 4G | pendente | |
| 2b Tentar agora | pendente | |

## Estado do 0.1.8 do campo
_Pendente: desinstalado em hh:mm; reinstalado em hh:mm com o hash conferido._

## Item 6, validação por código (release) em `aa102d4`
Decisão do Luciano (19:32Z): o release é validado **por código**, sem gerar release. Leitura de `git show aa102d4:<arquivo>`; **nenhum aparelho** envolvido. Rótulo: **COMPROVADO** (lido no código), **não** comprovado em aparelho.
| Requisito | Resultado | Onde |
|---|---|---|
| Editor "Endereço da API" (Salvar/Restaurar) só em debug | **OK** | `DiagnosticsScreen.kt:403`: `if (BuildConfig.DEBUG) ApiAddressEditor(store, onClose)` |
| `ApiBaseUrlStore` do release **rejeita http** e só aceita https | **OK** | `AppModule.kt:68` (`allowHttp = BuildConfig.DEBUG`) e `ApiBaseUrl.kt:16` |
| Linha "Diagnóstico" visível na Conta só em debug (no release o acesso é só a pressão longa no título) | **OK** | `AppRoot.kt:137` |
| URL completa só em debug | **OK, mais restritivo que a spec** | `DiagnosticsScreen.kt:353`: debug mostra a URL; **release mostra só o tipo de endereço** (`addressKind`) e a origem, **não a URL**. A spec dizia "no release mostra URL e origem sem editar": o código **esconde a URL** no release. Desvio a favor da segurança; **RESOLVIDO (decisão do Luciano, 19:34Z: "ajuste a spec"): a spec já foi alinhada ao código** pela D-056, commit `27fa8d6` no ramo `docs/iris-design-ui` (cartão Servidor no release: tipo do endereço, padrão ou salvo à mão, origem e saúde, sem a URL). Nada mais a editar pelo Heimdall |
| "Zerar contadores" com confirmação (existe também no release) | **OK** | `DiagnosticsScreen.kt:~405`: `AlertDialog` de confirmação |
| **Limite desta validação** | **PENDENTE no aparelho** | o release 0.1.8 instalado é anterior ao E8; não há release com a onda 1; comportamento real do release **não foi visto em tela** |

## Aparelho e instalação (16:33 a 16:35 BRT)
- **Aparelho:** `ASUS_A001D`, Android 8.1 (SDK 27), serial `K5AXB605W822NC9`, USB. Bateria 74%, 31,7 °C. **É o aparelho do campo:** tinha o **release 0.1.8 (código 9)**, instalado em 26/11 e atualizado em 01/12 15:48.
- **16:33:55** o release 0.1.8 foi **desinstalado** (autorizado pelo Luciano; sessão e consentimento do aparelho foram apagados).
- **16:34:18** instalado o **debug DEPOIS `aa102d4`**: `versionName` **0.1.9**, `versionCode` **10**, `DEBUGGABLE`. APK `depois-aa102d4.apk`, 89.036.294 bytes, SHA-256 `6D0317EA7B037F7CC279260B55B34F85D13A140304E7F47A069B61E2FE98740A` (gerado no clone limpo `C:\dev\malha-viva-validacao`, com o IP da LAN só no clone e desfeito).
- **Reinstalar o 0.1.8 do campo depois:** `malhaviva-0.1.8.apk` (75.265.704 bytes), SHA-256 `ED7FC8E5D3C792ACC787A47C6C7260396AF6BBC6F48D0964302964AB8B501F73` (conferido às 16:30). **Estado do 0.1.8: DESINSTALADO, a reinstalar.**

## Item 1, execução (16:35 BRT, build DEPOIS)
Método: `adb shell screencap` com a tela em foco. **Com `FLAG_SECURE` ativa, a captura volta vazia (0 byte); com a flag solta, a captura sai normal.** Medido por tamanho do arquivo, sem depender de olho.
| Passo | Tela | Captura | Veredito |
|---|---|---|---|
| 1 | Entrar (tela sensível) | **0 byte** | **BLOQUEADO** (esperado) |
| 2 | Diagnóstico, aberto por **pressão longa no título "Entrar"** | **216.200 bytes** | **LIBERADO** (esperado) |
| 3 | Voltar à Entrar | **0 byte** | **BLOQUEADO de novo** (esperado: a flag voltou) |
- **PASSOU pela rota Entrar.** A tela Diagnóstico abriu em tela cheia (Veredito "Ainda sem tentativa de envio", Envios desta sessão com 8 contadores a zero e "Último envio aceito: nenhum nesta sessão", rodapé `Testar agora` / `Copiar diagnóstico` / `Compartilhar`, botão "Voltar"); **sem coordenadas na tela**.
- **Pendente:** a rota **Conta** (passo 4 do roteiro) exige estar logado e o backend local está fora do ar; as demais seções do Diagnóstico (Fila, Viagem, Servidor, Aparelho, Versão, Avançado) ainda **não foram lidas**: o adb caiu às 16:36 antes da rolagem.
- **Observação:** o glifo do Veredito sem tentativa aparece como "…" (três pontos) antes do texto.

## Interrupção (16:36 BRT)
O aparelho **saiu do adb** às 16:36 (`device not found`; `adb devices` vazio): cabo/USB ou a depuração USB foi desligada/perdida. **Luciano precisa reconectar** para seguir.

## Retomada (16:41 BRT): adb de volta e backend local no ar
- **adb:** o ASUS voltou a `device` às 16:41 depois de reconectar o cabo e autorizar a depuração USB (esteve `offline` das 16:36 às 16:41).
- **Backend local** (do clone limpo `aa102d4`, projeto `mv-verifica`): `GET http://192.168.0.208:8080/v1/health` = 200. O próprio aparelho registrou no Diagnóstico **"Último /v1/health: 200 (OK) às 16:42:08"** pela Wi‑Fi, com origem do endereço `EMBUTIDA`.

## Item 1 (cont.), Diagnóstico no debug, lido na tela (16:42 BRT)
Seções vistas por rolagem: **Veredito** ("Ainda sem tentativa de envio"), **Envios desta sessão** (8 contadores a zero), **Fila de reenvio** (agora 0, máxima 0, última rajada 0, descartados 0), **Viagem** ("Último ponto bom: nenhum", "Precisão: sem leitura": **sem coordenadas**), **Servidor** (endereço em uso `http://192.168.0.208:8080`, origem `EMBUTIDA`, último `/v1/health` 200), **Aparelho** (Android 8.1.0, `ASUS_A001D`, aviso "Economia de bateria: o app pode ser limitado", "Localização em segundo plano: permitida"), **Versão** ("0.1.9 (código 10)"), seção **Avançado**; rodapé `Testar agora`, `Copiar diagnóstico`, `Compartilhar` fixo. **PASSOU** (cartões e rodapé conforme a spec 3.3; sem coordenadas).
- **Pendente do item 1:** rota **Conta** (passo 4), que exige login, e a verificação com **fonte a 130%** (item 5, passo 4).

## Item 6, debug no aparelho (16:44 BRT)
`Avançado` aberto: **Endereço da API** (campo com o endereço atual), **Salvar**, **Restaurar padrão** e **Zerar contadores**. "Zerar contadores" abre confirmação (**"Zerar os contadores? Só os números desta sessão voltam a zero. Nada é enviado nem apagado no servidor."**, botões Zerar e Cancelar); **cancelei**, nada foi zerado. **Não toquei em Salvar nem em Restaurar padrão.** **PASSOU no debug.** Release: por código (seção anterior).

## Próximo: item 5 e o login
O app mostra as abas Trens, Viagem e Conta **só com sessão** e o aparelho acabou de ser reinstalado (sem login). O **login precisa ser feito pelo Luciano na tela** (conta de teste do backend local), porque a senha é dele e o aparelho está com a tela sob `FLAG_SECURE`.

## Retomada 2 (16:52 a 16:57 BRT): login, Wi-Fi no adb e item 5
- Login feito pelo Luciano no app (conta criada por ele; nenhuma credencial passou por mim). O adb caiu mais uma vez e voltou às 16:53; **ativei `adb tcpip 5555`** e o aparelho agora também responde por **Wi‑Fi** (`192.168.0.105:5555`), sem depender do cabo.
- Aparelho no claro (`night: no`), fonte 1,0.

## Item 5, execução (16:55 a 16:57 BRT, build DEPOIS, claro e escuro)
Método: `adb screencap`; imagens ficam **fora do repositório** (`scratchpad\item5`). Sistema alternado com `cmd uimode night no|yes`.
| Tela | Claro | Escuro |
|---|---|---|
| Trens, mapa | capturado | capturado |
| Trens, lista | capturado | capturado |
| Viagem | capturado | capturado |
| **Conta** | **BLOQUEADO (`FLAG_SECURE`, 0 byte), esperado** | **BLOQUEADO** |
- **Roxo do Material:** **nenhuma cor roxa** em nenhuma das 6 capturas (paleta verde, bordas e estados em verde/azul/cinza). **PASSOU.**
- **Bordas dos chips não selecionados:** **visíveis** (Lista/Mapa, Para Santa Cruz/Para Central, "Ajustar bateria") nos dois temas. **PASSOU.**
- **Chip selecionado: FALHOU a regra da spec (seção 2, linha 53).** O chip selecionado (Lista, Mapa, Para Santa Cruz) se distingue **só pelo preenchimento em tom de verde**, **sem a borda de 1,5 dp** e **sem marca (✓ ou glifo)**. A spec manda `selected` + borda + marca "não opcional" porque o preenchimento sozinho dá 1,19:1 no claro. Hoje a seleção **depende da cor**. **Candidato a correção (HEFESTO/ÍRIS).**
- **Pílula "Ao vivo":** com **glifo (ponto azul), borda e texto em cor `text`**, nos dois temas. **PASSOU** para esse estado.
- **5 estados da pílula distinguíveis sem cor: NÃO VERIFICADO.** Só o estado "Ao vivo" apareceu (sem trem, sem compartilhamento ativo). Precisa de trem simulado e de compartilhamento ligado para ver os demais estados e o **anel de compartilhamento a 100%**.
- **Mapa, claro:** botão **"Visão geral" ilegível em parte**: o rótulo do mapa (`BR-493`) fica por baixo do botão translúcido e se mistura ao texto. **Achado de legibilidade (ÍRIS/HEFESTO).** "Seguir trem" legível.
- **Tab bar:** aba ativa com **pílula e cor** (verde), nos dois temas; texto das demais legível. Contraste visual adequado no escuro (botão "Ativar compartilhamento" claro sobre fundo escuro).
- **Fonte do sistema a 130%, tela Diagnóstico: PASSOU.** Nada cortado, os cartões quebram linha, o **rodapé fixo** (`Testar agora`, `Copiar diagnóstico`, `Compartilhar`) permanece alcançável com uma mão. Detalhe: no botão **"Copiar diagnóstico"** o texto quebra em duas linhas e fica alinhado à **esquerda**, enquanto "Compartilhar" fica centralizado (inconsistência pequena). Fonte restaurada para 1,0.
- **Pendente do item 5:** (a) **fotos da Conta** (claro e escuro) pelo Luciano, com outro aparelho, cobrindo nome e e-mail; (b) os 5 estados da pílula e o anel, que dependem do item 4 (trem simulado) e do compartilhamento ativo.

## Item 4, preparo (16:57 BRT)
Build **ANTES `8287c02`** sendo gerado em segundo plano no clone `C:\dev\malha-viva-validacao-antes`; o **DEPOIS `aa102d4`** já está instalado.

## Item 1, rota Conta fechada (17:03 BRT)
Com o login feito (Luciano), a rota **Conta** foi verificada pelo mesmo método (`screencap`, tamanho do arquivo):
1. **Conta** (tela sensível): **0 byte** nos dois temas (itens 5, 16:56) = **BLOQUEADO**.
2. **Diagnóstico**, aberto pela linha "Diagnóstico" no fim da Conta (debug): **228.534 / 195.449 / 206.456 / 207.628 bytes** nas capturas = **LIBERADO**.
3. **Voltar à Conta** (`Dispositivos conectados`, `Desconectar`, `Contatos de recuperação`, `Privacidade e meus dados` visíveis): **0 byte** = **BLOQUEADO de novo**. A flag voltou.
**Item 1 PASSOU nas duas rotas.** As linhas "rota Conta pendente" acima (seção "Item 1, execução" e o resumo do passo 4) ficam **superadas por este fechamento**: a observação de que a captura da Conta tem 0 byte nos dois temas cobre o passo 1 da rota Conta, e o passo 3 foi confirmado aqui.

## Fechamento (17:05 BRT), por pedido da coordenação, sem iniciar mais itens
**Validado no aparelho (build DEPOIS `aa102d4`, debug 0.1.9 código 10):**
| Item | Resultado |
|---|---|
| 1 FLAG_SECURE (Entrar e Conta) | **PASSOU** |
| 6 só em debug, no debug | **PASSOU**; release **por código** (decisão do Luciano; aceite de risco registrado como D-057) |
| 5 parcial: Trens e Viagem claro e escuro, sem roxo, bordas dos chips não selecionados, fonte 130% no Diagnóstico | **PASSOU** |
| 5, chip selecionado (borda 1,5 dp e marca) | **FALHOU** a regra da spec: seleção só por preenchimento |

**Sem validar (pendente):**
| Pendência | Por quê |
|---|---|
| **Item 4, fps ANTES e DEPOIS** | Builds prontos (ANTES `8287c02` sha256 `01611BC4…91DAB7`, DEPOIS instalado); falta o **trem simulado** (emulador `Medium_Phone_API_37.0` com `gps_trajeto.py`, que exige login e compartilhamento no emulador). Iniciei o emulador e **encerrei** sem concluir |
| **Item 3, modo avião (erro ≤ 8 s, "Ver lista", faixa) e TalkBack** | não executado; usa modo avião, que derruba o adb (agora há adb por Wi‑Fi, que também cai) |
| **Item 2a, estilo do mapa em 4G real, 5 medições, limite de 8 s** | não executado; exige 4G sem Wi‑Fi |
| **Item 2b, "Tentar agora" com o `MapView` atrás do erro e limite de 1 clique por 3 s** | não executado |
| **Item 5, Conta claro e escuro (foto por outro aparelho)** | print da Conta sai bloqueado; depende do Luciano |
| **Item 5, os 5 estados da pílula e o anel de compartilhamento a 100%** | só apareceu "Ao vivo"; faltam trem e compartilhamento ativo |
| **Item 6, release em tela** | só por código; não há release com a onda 1 |
| **Item 1, fonte 130% no Diagnóstico** | feito (item 5); rodapé alcançável |

**Achados para correção ou decisão:** (1) chip selecionado sem borda e sem marca; (2) botão "Visão geral" ilegível sobre o rótulo do mapa; (3) "Copiar diagnóstico" quebra em 2 linhas alinhado à esquerda; (4) glifo "…" do Veredito sem tentativa; (5) spec do Servidor no release alinhada ao código (D-056).

**Estado do aparelho e do ambiente ao fechar:**
- **ASUS `ASUS_A001D`:** com o **debug DEPOIS 0.1.9 (código 10) instalado e logado** (conta do Luciano). **O release 0.1.8 do campo continua DESINSTALADO**; reinstalar com `malhaviva-0.1.8.apk` (SHA-256 `ED7FC8E5…501F73`) **apaga** a sessão do debug (assinaturas diferentes). Tema claro e fonte 1,0 restaurados. **`adb tcpip 5555` ficou ativo** (`192.168.0.105:5555`).
- **PC:** backend local (`mv-verifica`, clone `C:\dev\malha-viva-validacao`) **ainda no ar** na 8080; clones `C:\dev\malha-viva-validacao` e `C:\dev\malha-viva-validacao-antes` (o IP da LAN desfeito no código) e APKs em `apks\`. Emulador encerrado.

## ENCERRAMENTO (Luciano, 19:59Z / 16:59 BRT... registrado às 17:07 BRT)
**"Feche mesmo sem as validações. Assumo o risco."** A validação da onda 1 da Íris no ASUS está **ENCERRADA com risco aceito pelo Luciano**. **Itens 4 (fps), 3 (modo avião e TalkBack) e 2 (4G e "Tentar agora") não foram executados**, assim como a Conta (foto), os 5 estados da pílula, o anel e o release em tela, como listado no "Fechamento" acima. **Não houve nenhuma regressão visível** nos itens executados (1, 6, 5 parcial), com os 4 achados para correção registrados. Nada mais será executado nesta sessão.
- **Em aberto com o Luciano, fora desta validação:** reinstalar o **0.1.8 do campo** no ASUS (hoje com o debug 0.1.9; reinstalar apaga a sessão do debug). **Nada foi reinstalado.**
