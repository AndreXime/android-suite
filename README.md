# Android Suite

Nove apps Android standalone: Calendário, Relógio, Calculadora, Notas, Leitor de PDF, Leitor, Arquivos, Gravador e Galeria.

- Calculadora: operações básicas e científicas.
- Relógio: alarme, cronômetro e timer.
- Notas: várias notas salvas no aparelho.
- Calendário: grade mensal com feriados nacionais e eventos.
- Leitor de PDF: abre pelo seletor de arquivos ou pelo Abrir com, uma página por vez.
- Leitor: lê QR Code e códigos de barras, e reconhece texto na câmera ou numa imagem.
- Arquivos: navega pelas pastas do aparelho e permite abrir, copiar, mover, renomear e apagar.
- Gravador: grava áudio no aparelho, com pausa e lista das gravações.
- Galeria: fotos e vídeos do MediaStore, com zoom e player de vídeo.

A maior parte dos APKs de release fica entre 1,5 MB e 3,3 MB. O Leitor (~65 MB) leva os modelos nativos do ML Kit para QR, código de barras e OCR.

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
./gradlew :apps:recorder:installDebug
./gradlew :apps:gallery:installDebug
```
