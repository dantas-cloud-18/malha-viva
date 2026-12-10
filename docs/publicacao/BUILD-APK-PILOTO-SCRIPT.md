# Script do APK de piloto (`scripts/release/build-apk-piloto.ps1`)

Gera o release assinado em modo piloto (`-Pmalhaviva.pilot=true`) e copia para a pasta privada de APKs. Não instala em aparelho e não publica.

1. Pré-requisitos (fora do repo): `<pasta-segredos>\pilot-secret.txt` (≥ 32 caracteres), `<pasta-segredos>\invite-code.txt` e as 4 variáveis `MALHAVIVA_KEYSTORE_PATH/_PASSWORD/_ALIAS/_KEY_PASSWORD` (ambiente ou `~/.gradle/gradle.properties`).
2. **Obrigatórios** (https): endereço da API e do config remoto, em `<pasta-segredos>\api-base-url.txt` e `config-url.txt`, ou `-ApiBaseUrl` / `-ConfigUrl`. Sem eles o script recusa, porque o APK sairia sem conexão.
3. Teste sem gerar nada: `.\scripts\release\build-apk-piloto.ps1 -Sufixo fixE -DryRun`
4. Build: `.\scripts\release\build-apk-piloto.ps1 -Sufixo fixE` (adicione `-Checks` para ktlint, detekt e testes de `-Modulos`, padrão `:app`).
5. `versionName` padrão = o do APK mais recente sem sufixo; `versionCode` padrão = mais recente + 1. Se passar `-VersionCode` igual ou menor, o script recusa.
6. Valida: segredos presentes e válidos, assinatura configurada, versionCode maior, nome livre, `apksigner verify` e mesmo certificado do APK anterior.
7. Saída: `malhaviva-<versionName>-<sufixo>.apk` na pasta de saída, e imprime só nome, versionCode e SHA-256.
8. O segredo do piloto fica dentro do APK (inevitável, ver `android/SECURITY-NOTES.md`): não compartilhe o APK fora do grupo de teste.
