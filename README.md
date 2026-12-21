# Android Suite

Nove apps Android standalone: Calendário, Relógio, Calculadora, Notas, Leitor de PDF, Leitor, Arquivos, Baixar e Player.

- Calculadora: operações básicas e científicas.
- Relógio: alarme, cronômetro e timer.
- Notas: várias notas salvas no aparelho.
- Calendário: grade mensal com feriados nacionais.
- Leitor de PDF: abre pelo seletor de arquivos ou pelo Abrir com, uma página por vez.
- Leitor: lê QR Code e códigos de barras, e reconhece texto na câmera ou numa imagem.
- Arquivos: navega pelas pastas do aparelho e permite abrir, copiar, mover, renomear e apagar.
- Baixar: baixa vídeo ou áudio do YouTube com yt-dlp, e também arquivos por link direto em várias conexões, com pausa e retomada.
- Player: reproduz áudio e vídeo, lista os recentes e permite salvar o arquivo na tela inicial do app.

## Requisitos

- JDK 17 ou superior
- Android SDK com plataforma 37.1 e build-tools 36

## Build

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Instalar um app

```bash
./gradlew :apps:calendar:installDebug
./gradlew :apps:clock:installDebug
./gradlew :apps:calculator:installDebug
./gradlew :apps:notes:installDebug
./gradlew :apps:pdf:installDebug
./gradlew :apps:scan:installDebug
./gradlew :apps:files:installDebug
./gradlew :apps:tube:installDebug
./gradlew :apps:player:installDebug
```
