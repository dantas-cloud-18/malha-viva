# Sessão Heimdall, 2026-12-01: teste de campo 0.1.8

PAPEL: HEIMDALL (testa; não implementa, não corrige, não gera APK).

## Objetivo
Validar em campo (17h, celular do Vinicius, 4G) o APK 0.1.8 (tag `v0.1.8`, `0bec954`): reconexão após reinício do túnel, health e lacunas de envio. Evidências e resultados: `docs/testes/2026-12-01-servidor-local.md`, seção "Teste de campo 0.1.8 (HEIMDALL)".

## Feito até 16:10 BRT
- Leitura do handoff do Hefesto e do registro de testes.
- Pré-checagem pelo PC: hash/tamanho do APK batem; túnel `mv-tunnel` e `tunnel.ps1` ativos; Gist com a URL atual; health 200 local e pela URL do túnel (deste PC); banco `telemetry_points` vazio (baseline).
- Nada foi reiniciado, instalado ou alterado em `oracle-backend`/`oracle-db`.

## Pendências
- Health a partir de 4G e ajustes do celular (só pessoas).
- Decisão sobre qual túnel reiniciar (ver anomalia 1 no registro de testes).
- Log do backend da janela (console do `gradlew run`).

## Fora do meu papel (indicado)
- Corrigir os 4 testes de `core:domain` e gerar APK: HEFESTO.
- Decisões de S-015 (túnel público com integridade/captcha de dev) e do plano reserva: ATENA/Luciano.
