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
| 1 FLAG_SECURE | pendente | |
| 5 Capturas claro/escuro | pendente | |
| 6 Só em debug | **release: VALIDADO POR CÓDIGO** (decisão do Luciano, 16:32 BRT); debug: pendente no aparelho | Ver seção "Item 6, validação por código" abaixo |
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
| URL completa só em debug | **OK, mais restritivo que a spec** | `DiagnosticsScreen.kt:353`: debug mostra a URL; **release mostra só o tipo de endereço** (`addressKind`) e a origem, **não a URL**. A spec dizia "no release mostra URL e origem sem editar": o código **esconde a URL** no release. Desvio a favor da segurança; **ATENA/ÍRIS decidem se a spec deve ser ajustada ou se o código deve mostrar a URL** |
| "Zerar contadores" com confirmação (existe também no release) | **OK** | `DiagnosticsScreen.kt:~405`: `AlertDialog` de confirmação |
| **Limite desta validação** | **PENDENTE no aparelho** | o release 0.1.8 instalado é anterior ao E8; não há release com a onda 1; comportamento real do release **não foi visto em tela** |
