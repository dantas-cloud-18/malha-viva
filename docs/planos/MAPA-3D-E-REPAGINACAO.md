# Plano: mapa 3D, trem glTF e repaginação do app

Status: **para aprovação**. Base: `feat/fase-1` em `ceedb93`. Proposta visual aprovada em 2026-11-26 (protótipo "Malha Viva em 3D").
Decisões já tomadas: tiles do **OpenFreeMap**, trem **glTF realista**, repaginação do **app inteiro**. O rastreamento não muda.

## O que já existe e será reaproveitado
- `projectTrain` (`android/feature/trains/.../TrainsProjection.kt:12`) já extrapola pela velocidade, para na próxima estação e congela após `NO_SIGNAL_MS`. Ele passa a ser o **alvo** da animação. Não será reescrito.
- `TrainsPolicy` (`FRESH_MS` 15 s, `NO_SIGNAL_MS` 60 s) define os estados ao vivo, estimado e sem sinal.
- `LineNetwork.path()` e `alongToLatLon` (`LineGeometry.kt`) geram o traçado e a posição no mapa.
- Tokens em `contracts/brand-tokens.json` e o design system em `android/core/designsystem`.
- O contrato não muda: a animação só consome o que `TrainState` já envia.

## Versões (Maven Central e GitHub, publicadas há mais de 2 semanas)
| Biblioteca | Versão | Publicada |
|---|---|---|
| `org.maplibre.gl:android-sdk` | 13.7.1 | 2026-10-15 |
| `com.google.android.filament:filament-android` e `gltfio-android` | 1.80.0 | 2026-11-11 |
| MapLibre Native iOS (SPM) | 7.0.0 | 2026-10-28 |
Não usar 13.8.0 nem os builds `-globe`: são recentes ou de pré-lançamento.

## Etapas (uma branch por etapa, commits pequenos)
1. **`TrainMotion` (Bloco 2).** Função pura em `feature/trains`: por trem, a posição exibida se aproxima do alvo de `projectTrain` com suavização exponencial (τ ≈ 0,9 s). Salta direto quando o trem é novo, quando a diferença passa de 300 m ou quando há movimento reduzido. Nunca recua por ruído menor que 15 m. Testes antes do código em `TrainMotionTest.kt`.
2. **MapLibre no Android (Bloco 3).** Troca do osmdroid em `TrainsMap.kt`. Estilo `https://tiles.openfreemap.org/styles/liberty`, atribuição OSM visível, linha e estações como camadas, prédios em `fill-extrusion`, câmera "seguir trem" e "visão geral", inclinação de até 60°. O trem entra primeiro como extrusão de vagões, que é o **plano B** se a etapa 3 falhar. Remover `osmdroid` do `libs.versions.toml`.
3. **Trem glTF com Filament (Bloco 3, com corte de risco).** Começa por um protótipo de 2 dias: um `TextureView` do Filament sobre o `MapView`, com câmera derivada da projeção do mapa (ponto da tela, metros por pixel, rumo e inclinação) a cada quadro. Critério para seguir: sem descolamento visível ao girar ou dar zoom e 30 quadros por segundo em aparelho de entrada. Se falhar, fica a extrusão da etapa 2.
4. **Modelo do trem.** [A PREENCHER] Fonte e licença do glTF. Limite: até 3 MB e 20 mil triângulos, com LOD simples. Cores por estado aplicadas no material, não em texturas diferentes.
5. **Design system (Bloco 2).** Componentes novos em `core/designsystem` a partir do protótipo: pílula de status, cartão de trem, quadro de estação, painel inferior do mapa e anel de "compartilhando". Cores só dos tokens, com a CI de cores que já existe.
6. **Telas existentes (Bloco 2).** Repaginar `AuthScreen`, `TrackingScreen` e `TrainsScreen`, mantendo os textos atuais e as áreas de toque mínimas de 48 dp.
7. **Telas novas (Bloco 3 pelo escopo).** Boas-vindas com consentimento e quadro de estação. O consentimento precisa bater com a política de privacidade e o RIPD antes do código. Logo: arquivo final da direção v05 [A PREENCHER].
8. **iOS (Bloco 3).** Mesma sequência em `MalhaVivaKit`: `TrainMotion` em `DomainLayer` com testes, MapLibre iOS em `FeatureTrains`, trem com RealityKit e componentes em `DesignSystem`. Exige macOS com Xcode [A PREENCHER: máquina].
9. **LGPD (Bloco 3).** Cada pedido de tile revela ao OpenFreeMap o IP e a área vista no mapa. Registrar o OpenFreeMap em `docs/lgpd/OPERADORES.md`, avaliar no RIPD e na Data Safety e documentar que o app não envia dados do usuário nesses pedidos.
10. **Verificação final por etapa.** `.\gradlew.bat :feature:trains:testDebugUnitTest ktlintCheck detekt lint`, captura no emulador com o trem andando em trajeto simulado e revisão de código em passada separada (precisa de autorização para subagentes).

## Fora deste plano
Mudanças no rastreamento, no backend e nos contratos. Publicação nas lojas, que só ocorre quando todas as fases estiverem prontas.

## Riscos
- O glTF sobre o mapa é a parte mais frágil. A etapa 3 tem critério de parada e plano B.
- Desempenho em aparelho de entrada (público das classes E a B): o 3D completo pode precisar de um modo leve.
- O OpenFreeMap não tem SLA. Se cair, o mapa fica sem fundo, mas a linha e os trens continuam visíveis.
