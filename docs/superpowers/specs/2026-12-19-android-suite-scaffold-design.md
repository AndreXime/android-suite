# Scaffold da suíte Android

Data: 2026-12-19

## Objetivo

Criar um scaffold Gradle multi-módulo com quatro apps Android offline e standalone: calendário, relógio, calculadora e notas. Cada app gera um APK próprio, com ícone no launcher, e abre uma tela inicial em português usando Material 3 Expressive.

## Decisões fechadas

- Quatro APKs independentes no mesmo repositório.
- Entrega desta etapa: shell executável. Cada app compila, instala e abre. Sem CRUD, alarmes, eventos ou cálculo.
- minSdk 31, para Dynamic Color nativo em todos os aparelhos alvo.
- applicationId base `com.suite.*`. UI em português do Brasil.
- Estrutura: um Gradle multi-módulo com `:core:design` compartilhado.

## Arquitetura

O repositório tem cinco módulos:

| Módulo | Tipo | applicationId |
| --- | --- | --- |
| `:core:design` | `com.android.library` | nenhum |
| `:apps:calendar` | `com.android.application` | `com.suite.calendar` |
| `:apps:clock` | `com.android.application` | `com.suite.clock` |
| `:apps:calculator` | `com.android.application` | `com.suite.calculator` |
| `:apps:notes` | `com.android.application` | `com.suite.notes` |

Cada app depende só de `:core:design`. Os apps não dependem uns dos outros e não se comunicam em runtime. `:core:design` não declara `applicationId` e não contém telas de app.

Stack: Kotlin, Jetpack Compose, Gradle com version catalog em `gradle/libs.versions.toml`, wrapper do Gradle. `targetSdk` e `compileSdk` ficam na versão estável mais recente disponível no SDK local no momento da implementação. Java/Kotlin JVM target 17, compatível com o JDK 21 instalado.

Material 3 Expressive entra por `androidx.compose.material3:material3` 1.5.0 ou superior, via Compose BOM quando o BOM mapear essa versão. O tema usa `MaterialExpressiveTheme`.

## Componentes

### `:core:design`

Exporta `SuiteTheme`, um Composable que envolve o conteúdo de cada app.

Regras do tema:

- Claro com Dynamic Color: `dynamicLightColorScheme`.
- Escuro com Dynamic Color: `dynamicDarkColorScheme`.
- Fallback claro sem Dynamic Color: `expressiveLightColorScheme`.
- Fallback escuro: `darkColorScheme`. Não existe esquema escuro expressive separado.
- Motion: `MotionScheme.expressive()`.
- Tipografia e formas: padrões do Material 3, com os tokens expressive que `MaterialExpressiveTheme` já aplica quando os parâmetros ficam nulos.
- Nenhum composable de app pinta cor hex na UI. Texto usa a type scale do Material.

Como minSdk é 31, Dynamic Color está sempre disponível. O fallback estático permanece no código para o tema continuar válido se o esquema dinâmico não puder ser resolvido.

### Cada app

- `AndroidManifest` com activity launcher, label em pt-BR e ícone adaptativo distinto.
- `MainActivity` com `enableEdgeToEdge()` e `setContent { SuiteTheme { HomeScreen() } }`.
- `HomeScreen` com TopAppBar, nome do app e estado vazio: ícone Material e texto curto em português.
- O mesmo padrão de tela nos quatro apps. A identidade de cada um fica no nome, no ícone e no label, não em um layout diferente.
- Sem permissões além das implícitas do launcher. Sem rede. Sem banco.

Labels:

- Calendário
- Relógio
- Calculadora
- Notas

Textos de estado vazio, um por app:

- Calendário: "Nenhum evento ainda"
- Relógio: "Nenhum alarme ainda"
- Calculadora: "Nenhum cálculo ainda"
- Notas: "Nenhuma nota ainda"

## Fluxo de dados

O sistema inicia o `MainActivity` do app escolhido. O Compose aplica `SuiteTheme` e desenha `HomeScreen`. Não há navegação entre telas, sync, conta ou persistência. O único dado externo é o wallpaper do sistema, lido pelo Dynamic Color.

## Erros

Se o esquema dinâmico não puder ser montado, `SuiteTheme` usa o fallback claro ou escuro. Falha de UI não é capturada nem mascarada. Cada app responde só pelo próprio ciclo de vida.

## Testes

- Teste unitário mínimo em cada app, verificando o applicationId esperado.
- Teste unitário em `:core:design` para a escolha do esquema: dinâmico claro, dinâmico escuro, fallback claro e fallback escuro. A função de escolha fica pura e não depende de emulador.
- Verificação de build: `./gradlew assembleDebug` gera os quatro APKs.

## Critério de pronto

- Os quatro APKs compilam.
- Cada APK instala e abre sozinho.
- Tema claro, tema escuro e Dynamic Color estão ativos.
- A UI visível está em português do Brasil.
- `./gradlew :apps:calendar:installDebug` e os equivalentes dos outros três apps instalam um app por vez.

## Fora de escopo

CRUD de notas, eventos de calendário, alarmes, timer, cronômetro, calculadora funcional, Room, WorkManager, widgets, publicação na Play e convention plugins de `build-logic`.
