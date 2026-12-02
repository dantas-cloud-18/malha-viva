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
| 6 Só em debug | pendente | |
| 4 fps ANTES `8287c02` | pendente | |
| 4 fps DEPOIS `aa102d4` | pendente | |
| 3 Avião e TalkBack | pendente | |
| 2a Estilo em 4G | pendente | |
| 2b Tentar agora | pendente | |

## Estado do 0.1.8 do campo
_Pendente: desinstalado em hh:mm; reinstalado em hh:mm com o hash conferido._
