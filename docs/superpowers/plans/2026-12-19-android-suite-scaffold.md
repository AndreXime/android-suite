# Scaffold da suíte Android Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar quatro APKs Android standalone (calendário, relógio, calculadora e notas) que compilam, instalam e abrem uma tela inicial em português com Material 3 Expressive.

**Architecture:** Um repositório Gradle multi-módulo. `:core:design` exporta `SuiteTheme`. Cada app é um módulo `com.android.application` com `applicationId` próprio e depende só de `:core:design`. Não há rede, banco nem comunicação entre apps.

**Tech Stack:** Kotlin com Kotlin embutido do AGP 9.5.0, Jetpack Compose, Material3 1.5.0 via BOM 2026.12.00, Gradle 9.6.1, compileSdk 37, minSdk 31, JDK 17 de bytecode no JDK 21 local.

## Global Constraints

- Quatro APKs independentes no mesmo repositório.
- Entrega desta etapa: shell executável. Cada app compila, instala e abre. Sem CRUD, alarmes, eventos ou cálculo.
- minSdk 31, para Dynamic Color nativo em todos os aparelhos alvo.
- applicationId base `com.suite.*`. UI em português do Brasil.
- Estrutura: um Gradle multi-módulo com `:core:design` compartilhado.
- `:apps:calendar` usa `com.suite.calendar`.
- `:apps:clock` usa `com.suite.clock`.
- `:apps:calculator` usa `com.suite.calculator`.
- `:apps:notes` usa `com.suite.notes`.
- Cada app depende só de `:core:design`.
- Material 3 Expressive entra por `androidx.compose.material3:material3` 1.5.0 ou superior. O tema usa `MaterialExpressiveTheme`.
- Claro com Dynamic Color: `dynamicLightColorScheme`.
- Escuro com Dynamic Color: `dynamicDarkColorScheme`.
- Fallback claro: `expressiveLightColorScheme`.
- Fallback escuro: `darkColorScheme`.
- Motion: `MotionScheme.expressive()`.
- Nenhum composable de app pinta cor hex na UI. Texto usa a type scale do Material.
- Labels: Calendário, Relógio, Calculadora, Notas.
- Estados vazios: "Nenhum evento ainda", "Nenhum alarme ainda", "Nenhum cálculo ainda", "Nenhuma nota ainda".
- Sem permissões além das implícitas do launcher. Sem rede. Sem banco.
- Fora de escopo: CRUD de notas, eventos de calendário, alarmes, timer, cronômetro, calculadora funcional, Room, WorkManager, widgets, publicação na Play e convention plugins de `build-logic`.
- SDK local: `ANDROID_HOME=/home/andre/.local/share/Android/Sdk`. Plataforma instalada: `android-37.0`. Build-tools instalado: `36.0.0`. Não usar AGP 9.6, porque ele pede build-tools 37.0.0.
- Commits: só criar commit se o usuário pedir. Os passos de commit abaixo ficam no plano e só rodam com esse pedido.

## File map

- Create: `.gitignore`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `local.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`
- Create: `core/design/build.gradle.kts`, `core/design/src/main/AndroidManifest.xml`
- Create: `core/design/src/main/java/com/suite/design/SuiteColorSource.kt`
- Create: `core/design/src/main/java/com/suite/design/SuiteTheme.kt`
- Create: `core/design/src/test/java/com/suite/design/SuiteColorSourceTest.kt`
- Create, for each app `calendar`, `clock`, `calculator`, `notes`: `apps/<app>/build.gradle.kts`, `apps/<app>/src/main/AndroidManifest.xml`, `apps/<app>/src/main/java/com/suite/<app>/MainActivity.kt`, `apps/<app>/src/main/java/com/suite/<app>/HomeScreen.kt`, `apps/<app>/src/main/res/values/strings.xml`, `apps/<app>/src/main/res/values/colors.xml`, `apps/<app>/src/main/res/values/themes.xml`, `apps/<app>/src/main/res/drawable/ic_home.xml`, `apps/<app>/src/main/res/drawable/ic_launcher_foreground.xml`, `apps/<app>/src/main/res/mipmap-anydpi/ic_launcher.xml`, `apps/<app>/src/main/res/mipmap-anydpi/ic_launcher_round.xml`, `apps/<app>/src/test/java/com/suite/<app>/ApplicationIdTest.kt`
- Create: `README.md`

---

### Task 1: Projeto Gradle multi-módulo

**Files:**
- Create: `.gitignore`
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `local.properties`
- Create: `gradle/libs.versions.toml`
- Create: `core/design/build.gradle.kts`
- Create: `core/design/src/main/AndroidManifest.xml`
- Create: `apps/calendar/build.gradle.kts`
- Create: `apps/calendar/src/main/AndroidManifest.xml`
- Create: `apps/clock/build.gradle.kts`
- Create: `apps/clock/src/main/AndroidManifest.xml`
- Create: `apps/calculator/build.gradle.kts`
- Create: `apps/calculator/src/main/AndroidManifest.xml`
- Create: `apps/notes/build.gradle.kts`
- Create: `apps/notes/src/main/AndroidManifest.xml`
- Create: `gradle/wrapper/gradle-wrapper.properties`
- Create: `gradlew`
- Create: `gradlew.bat`
- Create: `gradle/wrapper/gradle-wrapper.jar`

**Interfaces:**
- Consumes: nothing
- Produces: módulos `:core:design`, `:apps:calendar`, `:apps:clock`, `:apps:calculator`, `:apps:notes`. Wrapper `./gradlew`. Catálogo `libs.plugins.android.application`, `libs.plugins.android.library`, `libs.plugins.compose.compiler`, `libs.compose.bom`, `libs.androidx.material3`, `libs.androidx.ui`, `libs.androidx.ui.tooling.preview`, `libs.androidx.activity.compose`, `libs.androidx.core.ktx`, `libs.junit`.

- [ ] **Step 1: Write the Gradle skeleton**

Create `.gitignore`:

```gitignore
.gradle/
build/
**/build/
local.properties
.idea/
*.iml
.DS_Store
captures/
.cxx/
```

Create `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "android-suite"

include(":core:design")
include(":apps:calendar")
include(":apps:clock")
include(":apps:calculator")
include(":apps:notes")
```

Create `build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
}
```

Create `gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
```

Create `local.properties`:

```properties
sdk.dir=/home/andre/.local/share/Android/Sdk
```

Create `gradle/libs.versions.toml`:

```toml
[versions]
agp = "9.5.0"
kotlin = "2.4.10"
composeBom = "2026.12.00"
activityCompose = "1.13.0"
coreKtx = "1.20.0"
junit = "4.13.2"

[libraries]
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
junit = { group = "junit", name = "junit", version.ref = "junit" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
compose-compiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
```

Create `core/design/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.suite.design"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 31
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
```

Create `core/design/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest />
```

Create `apps/calendar/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.suite.calendar"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.suite.calendar"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:design"))
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
```

Create `apps/calendar/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/clock/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.suite.clock"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.suite.clock"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:design"))
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
```

Create `apps/clock/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/calculator/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.suite.calculator"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.suite.calculator"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:design"))
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
```

Create `apps/calculator/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/notes/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.suite.notes"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.suite.notes"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:design"))
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
```

Create `apps/notes/src/main/AndroidManifest.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

The manifests reference `@string/app_name` and `@style/Theme.Suite`. Those resources are created in the app tasks. This task only needs the Gradle project to sync. If `./gradlew projects` fails because resources are missing, continue. Resource merge happens in later tasks. `./gradlew projects` does not merge resources.

- [ ] **Step 2: Install the Gradle wrapper**

Run:

```bash
cd /tmp
curl -fsSL -o gradle-9.6.1-bin.zip https://services.gradle.org/distributions/gradle-9.6.1-bin.zip
unzip -q -o gradle-9.6.1-bin.zip -d /tmp/gradle-bootstrap
cd /home/andre/Projetos/android-suite
/tmp/gradle-bootstrap/gradle-9.6.1/bin/gradle wrapper --gradle-version 9.6.1
```

Expected: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` exist. `gradle-wrapper.properties` contains `gradle-9.6.1-bin.zip`.

- [ ] **Step 3: Verify the module graph**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew projects --offline=false
```

Expected: `BUILD SUCCESSFUL` and the output lists `:core:design`, `:apps:calendar`, `:apps:clock`, `:apps:calculator` and `:apps:notes`.

- [ ] **Step 4: Commit**

Só execute se o usuário pedir commit.

```bash
git add .gitignore settings.gradle.kts build.gradle.kts gradle.properties gradle/libs.versions.toml gradle/wrapper gradlew gradlew.bat core/design/build.gradle.kts core/design/src/main/AndroidManifest.xml apps/calendar/build.gradle.kts apps/calendar/src/main/AndroidManifest.xml apps/clock/build.gradle.kts apps/clock/src/main/AndroidManifest.xml apps/calculator/build.gradle.kts apps/calculator/src/main/AndroidManifest.xml apps/notes/build.gradle.kts apps/notes/src/main/AndroidManifest.xml
git commit -m "$(cat <<'EOF'
chore: scaffold multi-module Gradle project

EOF
)"
```

---

### Task 2: Escolha do esquema de cor

**Files:**
- Create: `core/design/src/test/java/com/suite/design/SuiteColorSourceTest.kt`
- Create: `core/design/src/main/java/com/suite/design/SuiteColorSource.kt`

**Interfaces:**
- Consumes: módulo `:core:design` da Task 1
- Produces:
  - `enum class SuiteColorSource { DynamicLight, DynamicDark, FallbackLight, FallbackDark }`
  - `fun selectSuiteColorSource(darkTheme: Boolean, dynamicColorAvailable: Boolean): SuiteColorSource`

- [ ] **Step 1: Write the failing test**

Create `core/design/src/test/java/com/suite/design/SuiteColorSourceTest.kt`:

```kotlin
package com.suite.design

import org.junit.Assert.assertEquals
import org.junit.Test

class SuiteColorSourceTest {
    @Test
    fun lightThemeWithDynamicColorUsesDynamicLight() {
        assertEquals(
            SuiteColorSource.DynamicLight,
            selectSuiteColorSource(darkTheme = false, dynamicColorAvailable = true),
        )
    }

    @Test
    fun darkThemeWithDynamicColorUsesDynamicDark() {
        assertEquals(
            SuiteColorSource.DynamicDark,
            selectSuiteColorSource(darkTheme = true, dynamicColorAvailable = true),
        )
    }

    @Test
    fun lightThemeWithoutDynamicColorUsesFallbackLight() {
        assertEquals(
            SuiteColorSource.FallbackLight,
            selectSuiteColorSource(darkTheme = false, dynamicColorAvailable = false),
        )
    }

    @Test
    fun darkThemeWithoutDynamicColorUsesFallbackDark() {
        assertEquals(
            SuiteColorSource.FallbackDark,
            selectSuiteColorSource(darkTheme = true, dynamicColorAvailable = false),
        )
    }
}
```

- [ ] **Step 2: Run the test and confirm it fails**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :core:design:testDebugUnitTest --tests com.suite.design.SuiteColorSourceTest
```

Expected: FAIL. The compiler reports unresolved reference `SuiteColorSource` or `selectSuiteColorSource`.

- [ ] **Step 3: Write the minimal implementation**

Create `core/design/src/main/java/com/suite/design/SuiteColorSource.kt`:

```kotlin
package com.suite.design

enum class SuiteColorSource {
    DynamicLight,
    DynamicDark,
    FallbackLight,
    FallbackDark,
}

fun selectSuiteColorSource(
    darkTheme: Boolean,
    dynamicColorAvailable: Boolean,
): SuiteColorSource = when {
    dynamicColorAvailable && darkTheme -> SuiteColorSource.DynamicDark
    dynamicColorAvailable && !darkTheme -> SuiteColorSource.DynamicLight
    darkTheme -> SuiteColorSource.FallbackDark
    else -> SuiteColorSource.FallbackLight
}
```

- [ ] **Step 4: Run the test and confirm it passes**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :core:design:testDebugUnitTest --tests com.suite.design.SuiteColorSourceTest
```

Expected: `BUILD SUCCESSFUL` and 4 tests passed.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

```bash
git add core/design/src/test/java/com/suite/design/SuiteColorSourceTest.kt core/design/src/main/java/com/suite/design/SuiteColorSource.kt
git commit -m "$(cat <<'EOF'
feat: choose dynamic or fallback color source

EOF
)"
```

---

### Task 3: SuiteTheme

**Files:**
- Create: `core/design/src/main/java/com/suite/design/SuiteTheme.kt`

**Interfaces:**
- Consumes: `selectSuiteColorSource(darkTheme: Boolean, dynamicColorAvailable: Boolean): SuiteColorSource` and `SuiteColorSource`
- Produces: `@Composable fun SuiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`

- [ ] **Step 1: Write SuiteTheme**

Create `core/design/src/main/java/com/suite/design/SuiteTheme.kt`:

```kotlin
package com.suite.design

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
fun SuiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when (selectSuiteColorSource(darkTheme, dynamicColorAvailable)) {
        SuiteColorSource.DynamicLight -> dynamicLightColorScheme(context)
        SuiteColorSource.DynamicDark -> dynamicDarkColorScheme(context)
        SuiteColorSource.FallbackLight -> expressiveLightColorScheme()
        SuiteColorSource.FallbackDark -> darkColorScheme()
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
```

- [ ] **Step 2: Compile the design module**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :core:design:compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`. If `MaterialExpressiveTheme`, `MotionScheme` or `expressiveLightColorScheme` is unresolved, stop and confirm that the Compose BOM resolved `androidx.compose.material3:material3` to 1.5.0 or newer with `./gradlew :core:design:dependencyInsight --dependency material3 --configuration debugCompileClasspath`.

- [ ] **Step 3: Re-run the color source tests**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :core:design:testDebugUnitTest --tests com.suite.design.SuiteColorSourceTest
```

Expected: `BUILD SUCCESSFUL` and 4 tests passed.

- [ ] **Step 4: Commit**

Só execute se o usuário pedir commit.

```bash
git add core/design/src/main/java/com/suite/design/SuiteTheme.kt
git commit -m "$(cat <<'EOF'
feat: add Material 3 Expressive suite theme

EOF
)"
```

---

### Task 4: App Calendário

**Files:**
- Create: `apps/calendar/src/test/java/com/suite/calendar/ApplicationIdTest.kt`
- Create: `apps/calendar/src/main/res/values/strings.xml`
- Create: `apps/calendar/src/main/res/values/colors.xml`
- Create: `apps/calendar/src/main/res/values/themes.xml`
- Create: `apps/calendar/src/main/res/drawable/ic_home.xml`
- Create: `apps/calendar/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `apps/calendar/src/main/res/mipmap-anydpi/ic_launcher.xml`
- Create: `apps/calendar/src/main/res/mipmap-anydpi/ic_launcher_round.xml`
- Create: `apps/calendar/src/main/java/com/suite/calendar/HomeScreen.kt`
- Create: `apps/calendar/src/main/java/com/suite/calendar/MainActivity.kt`
- Modify: `apps/calendar/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `@Composable fun SuiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`
- Produces: APK `com.suite.calendar` with launcher label `Calendário` and empty state `Nenhum evento ainda`

- [ ] **Step 1: Write the failing applicationId test**

Create `apps/calendar/src/test/java/com/suite/calendar/ApplicationIdTest.kt`:

```kotlin
package com.suite.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsCalendar() {
        assertEquals("com.suite.calendar", BuildConfig.APPLICATION_ID)
    }
}
```

- [ ] **Step 2: Run the test and confirm it fails**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calendar:testDebugUnitTest --tests com.suite.calendar.ApplicationIdTest
```

Expected: FAIL because the calendar app resources and `MainActivity` are still missing, so the module does not compile.

- [ ] **Step 3: Add calendar resources, screen and activity**

Create `apps/calendar/src/main/res/values/strings.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Calendário</string>
    <string name="empty_state">Nenhum evento ainda</string>
</resources>
```

Create `apps/calendar/src/main/res/values/colors.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#FF1B4D3E</color>
</resources>
```

Create `apps/calendar/src/main/res/values/themes.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Suite" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```

Create `apps/calendar/src/main/res/drawable/ic_home.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FF000000"
        android:pathData="M19,4h-1V2h-2v2H8V2H6v2H5C3.9,4 3,4.9 3,6v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V6C21,4.9 20.1,4 19,4zM19,20H5V10h14V20zM19,8H5V6h14V8z" />
</vector>
```

Create `apps/calendar/src/main/res/drawable/ic_launcher_foreground.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="2.2"
        android:scaleY="2.2"
        android:translateX="27.6"
        android:translateY="27.6">
        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="M19,4h-1V2h-2v2H8V2H6v2H5C3.9,4 3,4.9 3,6v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V6C21,4.9 20.1,4 19,4zM19,20H5V10h14V20zM19,8H5V6h14V8z" />
    </group>
</vector>
```

Create `apps/calendar/src/main/res/mipmap-anydpi/ic_launcher.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Create `apps/calendar/src/main/res/mipmap-anydpi/ic_launcher_round.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Replace `apps/calendar/src/main/AndroidManifest.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/calendar/src/main/java/com/suite/calendar/HomeScreen.kt`:

```kotlin
package com.suite.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_home),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_state),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
```

Create `apps/calendar/src/main/java/com/suite/calendar/MainActivity.kt`:

```kotlin
package com.suite.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuiteTheme {
                HomeScreen()
            }
        }
    }
}
```

- [ ] **Step 4: Run the calendar test and assemble the APK**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calendar:testDebugUnitTest --tests com.suite.calendar.ApplicationIdTest :apps:calendar:assembleDebug
```

Expected: `BUILD SUCCESSFUL`, 1 test passed, and `apps/calendar/build/outputs/apk/debug/calendar-debug.apk` exists.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

```bash
git add apps/calendar
git commit -m "$(cat <<'EOF'
feat: add standalone calendar shell

EOF
)"
```

---

### Task 5: App Relógio

**Files:**
- Create: `apps/clock/src/test/java/com/suite/clock/ApplicationIdTest.kt`
- Create: `apps/clock/src/main/res/values/strings.xml`
- Create: `apps/clock/src/main/res/values/colors.xml`
- Create: `apps/clock/src/main/res/values/themes.xml`
- Create: `apps/clock/src/main/res/drawable/ic_home.xml`
- Create: `apps/clock/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `apps/clock/src/main/res/mipmap-anydpi/ic_launcher.xml`
- Create: `apps/clock/src/main/res/mipmap-anydpi/ic_launcher_round.xml`
- Create: `apps/clock/src/main/java/com/suite/clock/HomeScreen.kt`
- Create: `apps/clock/src/main/java/com/suite/clock/MainActivity.kt`
- Modify: `apps/clock/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `@Composable fun SuiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`
- Produces: APK `com.suite.clock` with launcher label `Relógio` and empty state `Nenhum alarme ainda`

- [ ] **Step 1: Write the failing applicationId test**

Create `apps/clock/src/test/java/com/suite/clock/ApplicationIdTest.kt`:

```kotlin
package com.suite.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsClock() {
        assertEquals("com.suite.clock", BuildConfig.APPLICATION_ID)
    }
}
```

- [ ] **Step 2: Run the test and confirm it fails**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:clock:testDebugUnitTest --tests com.suite.clock.ApplicationIdTest
```

Expected: FAIL because the clock app resources and `MainActivity` are still missing.

- [ ] **Step 3: Add clock resources, screen and activity**

Create `apps/clock/src/main/res/values/strings.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Relógio</string>
    <string name="empty_state">Nenhum alarme ainda</string>
</resources>
```

Create `apps/clock/src/main/res/values/colors.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#FF1A365D</color>
</resources>
```

Create `apps/clock/src/main/res/values/themes.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Suite" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```

Create `apps/clock/src/main/res/drawable/ic_home.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FF000000"
        android:pathData="M12,2C6.5,2 2,6.5 2,12s4.5,10 10,10 10,-4.5 10,-10S17.5,2 12,2zM12,20c-4.4,0 -8,-3.6 -8,-8s3.6,-8 8,-8 8,3.6 8,8 -3.6,8 -8,8zM12.5,7H11v6l5.2,3.2 0.8,-1.3 -4.5,-2.7V7z" />
</vector>
```

Create `apps/clock/src/main/res/drawable/ic_launcher_foreground.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="2.2"
        android:scaleY="2.2"
        android:translateX="27.6"
        android:translateY="27.6">
        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="M12,2C6.5,2 2,6.5 2,12s4.5,10 10,10 10,-4.5 10,-10S17.5,2 12,2zM12,20c-4.4,0 -8,-3.6 -8,-8s3.6,-8 8,-8 8,3.6 8,8 -3.6,8 -8,8zM12.5,7H11v6l5.2,3.2 0.8,-1.3 -4.5,-2.7V7z" />
    </group>
</vector>
```

Create `apps/clock/src/main/res/mipmap-anydpi/ic_launcher.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Create `apps/clock/src/main/res/mipmap-anydpi/ic_launcher_round.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Replace `apps/clock/src/main/AndroidManifest.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/clock/src/main/java/com/suite/clock/HomeScreen.kt`:

```kotlin
package com.suite.clock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_home),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_state),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
```

Create `apps/clock/src/main/java/com/suite/clock/MainActivity.kt`:

```kotlin
package com.suite.clock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuiteTheme {
                HomeScreen()
            }
        }
    }
}
```

- [ ] **Step 4: Run the clock test and assemble the APK**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:clock:testDebugUnitTest --tests com.suite.clock.ApplicationIdTest :apps:clock:assembleDebug
```

Expected: `BUILD SUCCESSFUL`, 1 test passed, and `apps/clock/build/outputs/apk/debug/clock-debug.apk` exists.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

```bash
git add apps/clock
git commit -m "$(cat <<'EOF'
feat: add standalone clock shell

EOF
)"
```

---

### Task 6: App Calculadora

**Files:**
- Create: `apps/calculator/src/test/java/com/suite/calculator/ApplicationIdTest.kt`
- Create: `apps/calculator/src/main/res/values/strings.xml`
- Create: `apps/calculator/src/main/res/values/colors.xml`
- Create: `apps/calculator/src/main/res/values/themes.xml`
- Create: `apps/calculator/src/main/res/drawable/ic_home.xml`
- Create: `apps/calculator/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `apps/calculator/src/main/res/mipmap-anydpi/ic_launcher.xml`
- Create: `apps/calculator/src/main/res/mipmap-anydpi/ic_launcher_round.xml`
- Create: `apps/calculator/src/main/java/com/suite/calculator/HomeScreen.kt`
- Create: `apps/calculator/src/main/java/com/suite/calculator/MainActivity.kt`
- Modify: `apps/calculator/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `@Composable fun SuiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`
- Produces: APK `com.suite.calculator` with launcher label `Calculadora` and empty state `Nenhum cálculo ainda`

- [ ] **Step 1: Write the failing applicationId test**

Create `apps/calculator/src/test/java/com/suite/calculator/ApplicationIdTest.kt`:

```kotlin
package com.suite.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsCalculator() {
        assertEquals("com.suite.calculator", BuildConfig.APPLICATION_ID)
    }
}
```

- [ ] **Step 2: Run the test and confirm it fails**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calculator:testDebugUnitTest --tests com.suite.calculator.ApplicationIdTest
```

Expected: FAIL because the calculator app resources and `MainActivity` are still missing.

- [ ] **Step 3: Add calculator resources, screen and activity**

Create `apps/calculator/src/main/res/values/strings.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Calculadora</string>
    <string name="empty_state">Nenhum cálculo ainda</string>
</resources>
```

Create `apps/calculator/src/main/res/values/colors.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#FF7A2E0E</color>
</resources>
```

Create `apps/calculator/src/main/res/values/themes.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Suite" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```

Create `apps/calculator/src/main/res/drawable/ic_home.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FF000000"
        android:pathData="M19,3H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3zM19,19H5V5h14V19zM7,7h10v2H7V7zM7,11h2v2H7V11zM11,11h2v2h-2V11zM15,11h2v2h-2V11zM7,15h2v2H7V15zM11,15h2v2h-2V15zM15,15h2v2h-2V15z" />
</vector>
```

Create `apps/calculator/src/main/res/drawable/ic_launcher_foreground.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="2.2"
        android:scaleY="2.2"
        android:translateX="27.6"
        android:translateY="27.6">
        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="M19,3H5C3.9,3 3,3.9 3,5v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5C21,3.9 20.1,3 19,3zM19,19H5V5h14V19zM7,7h10v2H7V7zM7,11h2v2H7V11zM11,11h2v2h-2V11zM15,11h2v2h-2V11zM7,15h2v2H7V15zM11,15h2v2h-2V15zM15,15h2v2h-2V15z" />
    </group>
</vector>
```

Create `apps/calculator/src/main/res/mipmap-anydpi/ic_launcher.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Create `apps/calculator/src/main/res/mipmap-anydpi/ic_launcher_round.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Replace `apps/calculator/src/main/AndroidManifest.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/calculator/src/main/java/com/suite/calculator/HomeScreen.kt`:

```kotlin
package com.suite.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_home),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_state),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
```

Create `apps/calculator/src/main/java/com/suite/calculator/MainActivity.kt`:

```kotlin
package com.suite.calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuiteTheme {
                HomeScreen()
            }
        }
    }
}
```

- [ ] **Step 4: Run the calculator test and assemble the APK**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calculator:testDebugUnitTest --tests com.suite.calculator.ApplicationIdTest :apps:calculator:assembleDebug
```

Expected: `BUILD SUCCESSFUL`, 1 test passed, and `apps/calculator/build/outputs/apk/debug/calculator-debug.apk` exists.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

```bash
git add apps/calculator
git commit -m "$(cat <<'EOF'
feat: add standalone calculator shell

EOF
)"
```

---

### Task 7: App Notas

**Files:**
- Create: `apps/notes/src/test/java/com/suite/notes/ApplicationIdTest.kt`
- Create: `apps/notes/src/main/res/values/strings.xml`
- Create: `apps/notes/src/main/res/values/colors.xml`
- Create: `apps/notes/src/main/res/values/themes.xml`
- Create: `apps/notes/src/main/res/drawable/ic_home.xml`
- Create: `apps/notes/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `apps/notes/src/main/res/mipmap-anydpi/ic_launcher.xml`
- Create: `apps/notes/src/main/res/mipmap-anydpi/ic_launcher_round.xml`
- Create: `apps/notes/src/main/java/com/suite/notes/HomeScreen.kt`
- Create: `apps/notes/src/main/java/com/suite/notes/MainActivity.kt`
- Modify: `apps/notes/src/main/AndroidManifest.xml`

**Interfaces:**
- Consumes: `@Composable fun SuiteTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)`
- Produces: APK `com.suite.notes` with launcher label `Notas` and empty state `Nenhuma nota ainda`

- [ ] **Step 1: Write the failing applicationId test**

Create `apps/notes/src/test/java/com/suite/notes/ApplicationIdTest.kt`:

```kotlin
package com.suite.notes

import org.junit.Assert.assertEquals
import org.junit.Test

class ApplicationIdTest {
    @Test
    fun applicationIdIsNotes() {
        assertEquals("com.suite.notes", BuildConfig.APPLICATION_ID)
    }
}
```

- [ ] **Step 2: Run the test and confirm it fails**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:notes:testDebugUnitTest --tests com.suite.notes.ApplicationIdTest
```

Expected: FAIL because the notes app resources and `MainActivity` are still missing.

- [ ] **Step 3: Add notes resources, screen and activity**

Create `apps/notes/src/main/res/values/strings.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Notas</string>
    <string name="empty_state">Nenhuma nota ainda</string>
</resources>
```

Create `apps/notes/src/main/res/values/colors.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">#FF4A1C40</color>
</resources>
```

Create `apps/notes/src/main/res/values/themes.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Suite" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
```

Create `apps/notes/src/main/res/drawable/ic_home.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FF000000"
        android:pathData="M14,2H6C4.9,2 4,2.9 4,4v16c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V8L14,2zM16,18H8v-2h8V18zM16,14H8v-2h8V14zM13,9V3.5L18.5,9H13z" />
</vector>
```

Create `apps/notes/src/main/res/drawable/ic_launcher_foreground.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group
        android:scaleX="2.2"
        android:scaleY="2.2"
        android:translateX="27.6"
        android:translateY="27.6">
        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="M14,2H6C4.9,2 4,2.9 4,4v16c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V8L14,2zM16,18H8v-2h8V18zM16,14H8v-2h8V14zM13,9V3.5L18.5,9H13z" />
    </group>
</vector>
```

Create `apps/notes/src/main/res/mipmap-anydpi/ic_launcher.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Create `apps/notes/src/main/res/mipmap-anydpi/ic_launcher_round.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

Replace `apps/notes/src/main/AndroidManifest.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:icon="@mipmap/ic_launcher"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.Suite">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

Create `apps/notes/src/main/java/com/suite/notes/HomeScreen.kt`:

```kotlin
package com.suite.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_home),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_state),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
```

Create `apps/notes/src/main/java/com/suite/notes/MainActivity.kt`:

```kotlin
package com.suite.notes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuiteTheme {
                HomeScreen()
            }
        }
    }
}
```

- [ ] **Step 4: Run the notes test and assemble the APK**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:notes:testDebugUnitTest --tests com.suite.notes.ApplicationIdTest :apps:notes:assembleDebug
```

Expected: `BUILD SUCCESSFUL`, 1 test passed, and `apps/notes/build/outputs/apk/debug/notes-debug.apk` exists.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

```bash
git add apps/notes
git commit -m "$(cat <<'EOF'
feat: add standalone notes shell

EOF
)"
```

---

### Task 8: Build completo, instalação e README

**Files:**
- Create: `README.md`

**Interfaces:**
- Consumes: os quatro APKs debug e os testes das Tasks 2, 4, 5, 6 e 7
- Produces: `./gradlew assembleDebug` e `./gradlew testDebugUnitTest` verdes, README com os comandos de instalação

- [ ] **Step 1: Write the README**

Create `README.md`:

```markdown
# Android Suite

Quatro apps Android offline e standalone: Calendário, Relógio, Calculadora e Notas.

## Requisitos

- JDK 17 ou superior
- Android SDK com plataforma 37 e build-tools 36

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
```
```

- [ ] **Step 2: Run the full unit test suite and debug build**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew testDebugUnitTest assembleDebug
```

Expected: `BUILD SUCCESSFUL`. These APKs exist:

- `apps/calendar/build/outputs/apk/debug/calendar-debug.apk`
- `apps/clock/build/outputs/apk/debug/clock-debug.apk`
- `apps/calculator/build/outputs/apk/debug/calculator-debug.apk`
- `apps/notes/build/outputs/apk/debug/notes-debug.apk`

- [ ] **Step 3: Install and launch each app when a device is available**

Run:

```bash
adb devices
```

If the list has no `device` line, start the local emulator and wait until it is ready:

```bash
/home/andre/.local/share/Android/Sdk/emulator/emulator -avd pixel_api35 -no-snapshot-load >/tmp/pixel_api35.log 2>&1 &
adb wait-for-device
adb shell getprop sys.boot_completed
```

Repeat the last command until it prints `1`.

Then install and open each app:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calendar:installDebug
adb shell am start -n com.suite.calendar/.MainActivity
./gradlew :apps:clock:installDebug
adb shell am start -n com.suite.clock/.MainActivity
./gradlew :apps:calculator:installDebug
adb shell am start -n com.suite.calculator/.MainActivity
./gradlew :apps:notes:installDebug
adb shell am start -n com.suite.notes/.MainActivity
```

Expected: each `installDebug` ends with `BUILD SUCCESSFUL`, and each `am start` prints `Starting: Intent`. Capture one screenshot per app:

```bash
adb exec-out screencap -p > /tmp/suite-calendar.png
adb shell cmd uimode night yes
adb exec-out screencap -p > /tmp/suite-calendar-dark.png
adb shell cmd uimode night no
```

Repeat the light screenshot for clock, calculator and notes after launching each one. Each light screenshot shows the Portuguese label and the empty-state sentence from the spec. The dark screenshot shows the same calendar screen on a dark surface.

If no device and no emulator can start, stop after the successful `assembleDebug` and report that install was not verified.

- [ ] **Step 4: Commit**

Só execute se o usuário pedir commit.

```bash
git add README.md
git commit -m "$(cat <<'EOF'
docs: add suite build and install commands

EOF
)"
```
