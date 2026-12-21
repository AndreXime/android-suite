# Features da suíte Android Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Completar calculadora, relógio, notas e calendário com as features da spec, cada um no próprio APK.

**Architecture:** Cada app guarda o próprio domínio. Calculadora avalia expressão em Kotlin puro. Relógio e notas usam Room. Calendário monta a grade no aparelho e busca feriados em `https://brasilapi.com.br/api/feriados/v1/{ano}`, com cache em arquivo por ano. `:core:design` continua só com o tema.

**Tech Stack:** Kotlin, Compose, Material 3 Expressive, Room 2.8.5, KSP 2.3.16, kotlinx.serialization 1.13.0, lifecycle 2.11.1, minSdk 31, compileSdk 37.1.

## Global Constraints

- Persistência e domínio ficam dentro de cada app. Não há módulo `:core:data`.
- Calendário mostra só a grade do mês, a navegação entre meses e os feriados. Sem eventos.
- Feriados vêm de `GET https://brasilapi.com.br/api/feriados/v1/{ano}` e ficam em cache local por ano.
- Calculadora científica inclui porcentagem, sinal, parênteses, potência, raiz, sen, cos, tan, log, ln, π e fatorial, além das quatro operações.
- Alarme toca com notificação e som mesmo com o app fechado.
- Notas só precisam criar, editar, listar e apagar várias notas.
- UI em português do Brasil. Tema continua `SuiteTheme`.
- Trigonometria usa graus. Casos inválidos mostram `Erro`.
- Semana do calendário começa no domingo.
- Commits: só criar commit se o usuário pedir.
- Projeto em `/home/andre/Projetos/android-suite`. Emulador local: `pixel_api35`.

## File map

- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`
- Modify: `apps/calculator/src/main/java/com/suite/calculator/HomeScreen.kt`, `apps/calculator/src/main/res/values/strings.xml`
- Create: `apps/calculator/src/main/java/com/suite/calculator/ExpressionEngine.kt`
- Create: `apps/calculator/src/test/java/com/suite/calculator/ExpressionEngineTest.kt`
- Modify: `apps/notes/build.gradle.kts`, `apps/notes/src/main/java/com/suite/notes/MainActivity.kt`, `apps/notes/src/main/java/com/suite/notes/HomeScreen.kt`, `apps/notes/src/main/res/values/strings.xml`
- Create: `apps/notes/src/main/java/com/suite/notes/Note.kt`, `NoteDao.kt`, `NotesDatabase.kt`, `NoteRules.kt`, `NotesScreen.kt`, `NoteEditorScreen.kt`
- Create: `apps/notes/src/test/java/com/suite/notes/NoteRulesTest.kt`
- Modify: `apps/clock/build.gradle.kts`, `apps/clock/src/main/AndroidManifest.xml`, `apps/clock/src/main/java/com/suite/clock/MainActivity.kt`, `apps/clock/src/main/java/com/suite/clock/HomeScreen.kt`, `apps/clock/src/main/res/values/strings.xml`
- Create: clock domain, Room, receivers, and the three tab screens listed in Task 5
- Modify: `apps/calendar/build.gradle.kts`, `apps/calendar/src/main/AndroidManifest.xml`, `apps/calendar/src/main/java/com/suite/calendar/MainActivity.kt`, `apps/calendar/src/main/java/com/suite/calendar/HomeScreen.kt`, `apps/calendar/src/main/res/values/strings.xml`
- Create: `MonthGrid.kt`, `HolidayJson.kt`, `HolidayCache.kt`, `HolidayApi.kt`, `CalendarScreen.kt` and their tests

---

### Task 1: Dependências de Room, serialização e lifecycle

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `build.gradle.kts`

**Interfaces:**
- Consumes: catálogo atual do scaffold
- Produces: `libs.plugins.ksp`, `libs.plugins.kotlin.serialization`, `libs.androidx.room.runtime`, `libs.androidx.room.ktx`, `libs.androidx.room.compiler`, `libs.androidx.lifecycle.runtime.compose`, `libs.androidx.lifecycle.viewmodel.compose`, `libs.kotlinx.serialization.json`

- [ ] **Step 1: Update the version catalog**

Replace `gradle/libs.versions.toml` with:

```toml
[versions]
agp = "9.5.0"
kotlin = "2.4.10"
ksp = "2.3.16"
composeBom = "2026.12.00"
activityCompose = "1.13.0"
coreKtx = "1.20.0"
junit = "4.13.2"
room = "2.8.5"
lifecycle = "2.11.1"
serialization = "1.13.0"

[libraries]
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-material3 = { group = "androidx.compose.material3", name = "material3" }
androidx-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "serialization" }
junit = { group = "junit", name = "junit", version.ref = "junit" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
compose-compiler = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

- [ ] **Step 2: Declare the new plugins at the root**

Replace `build.gradle.kts` with:

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
```

- [ ] **Step 3: Confirm the catalog resolves**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew projects
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit**

Só execute se o usuário pedir commit.

```bash
git add gradle/libs.versions.toml build.gradle.kts
git commit -m "$(cat <<'EOF'
chore: add Room, KSP and serialization catalogs

EOF
)"
```

---

### Task 2: Motor da calculadora

**Files:**
- Create: `apps/calculator/src/test/java/com/suite/calculator/ExpressionEngineTest.kt`
- Create: `apps/calculator/src/main/java/com/suite/calculator/ExpressionEngine.kt`

**Interfaces:**
- Consumes: nothing
- Produces: `fun evaluateExpression(source: String): String` returning the formatted number or `Erro`. Input may contain `×`, `÷`, `,`, `π`, `sen`, `cos`, `tan`, `log`, `ln`, `√`, `^`, `!`, `%`.

- [ ] **Step 1: Write the failing tests**

Create `apps/calculator/src/test/java/com/suite/calculator/ExpressionEngineTest.kt`:

```kotlin
package com.suite.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressionEngineTest {
    @Test
    fun respectsPrecedence() {
        assertEquals("14", evaluateExpression("2+3×4"))
    }

    @Test
    fun respectsParentheses() {
        assertEquals("20", evaluateExpression("(2+3)×4"))
    }

    @Test
    fun evaluatesScientificFunctionsInDegrees() {
        assertEquals("0,5", evaluateExpression("sen(30)"))
        assertEquals("3", evaluateExpression("√(9)"))
        assertEquals("2", evaluateExpression("log(100)"))
        assertEquals("8", evaluateExpression("2^3"))
        assertEquals("120", evaluateExpression("5!"))
        assertEquals("0,5", evaluateExpression("50%"))
    }

    @Test
    fun rejectsInvalidCases() {
        assertEquals("Erro", evaluateExpression("1÷0"))
        assertEquals("Erro", evaluateExpression("(-3)!"))
        assertEquals("Erro", evaluateExpression("2,5!"))
        assertEquals("Erro", evaluateExpression("2+"))
    }
}
```

- [ ] **Step 2: Run tests and confirm they fail**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calculator:testDebugUnitTest --tests com.suite.calculator.ExpressionEngineTest
```

Expected: FAIL with unresolved reference `evaluateExpression`.

- [ ] **Step 3: Implement the engine**

Create `apps/calculator/src/main/java/com/suite/calculator/ExpressionEngine.kt`:

```kotlin
package com.suite.calculator

import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

fun evaluateExpression(source: String): String {
    return try {
        val value = Parser(tokenize(source)).parse()
        if (!value.isFinite()) "Erro" else formatNumber(value)
    } catch (_: IllegalArgumentException) {
        "Erro"
    } catch (_: ArithmeticException) {
        "Erro"
    }
}

private fun formatNumber(value: Double): String {
    val rounded = kotlin.math.round(value * 1_000_000_000.0) / 1_000_000_000.0
    val text = if (rounded % 1.0 == 0.0) {
        rounded.toLong().toString()
    } else {
        rounded.toString().trimEnd('0').trimEnd('.')
    }
    return text.replace('.', ',')
}

private sealed interface Token {
    data class Number(val value: Double) : Token
    data class Symbol(val value: String) : Token
}

private fun tokenize(source: String): List<Token> {
    val normalized = source
        .replace("×", "*")
        .replace("÷", "/")
        .replace(",", ".")
        .replace("π", "pi")
        .replace("√", "sqrt")
        .replace("sen", "sin")
        .replace(" ", "")
    val tokens = mutableListOf<Token>()
    var index = 0
    while (index < normalized.length) {
        val char = normalized[index]
        when {
            char.isDigit() || char == '.' -> {
                val start = index
                index++
                while (index < normalized.length && (normalized[index].isDigit() || normalized[index] == '.')) {
                    index++
                }
                tokens += Token.Number(normalized.substring(start, index).toDouble())
            }
            char.isLetter() -> {
                val start = index
                index++
                while (index < normalized.length && normalized[index].isLetter()) index++
                tokens += Token.Symbol(normalized.substring(start, index))
            }
            else -> {
                tokens += Token.Symbol(char.toString())
                index++
            }
        }
    }
    return tokens
}

private class Parser(private val tokens: List<Token>) {
    private var index = 0

    fun parse(): Double {
        val value = parseExpression()
        if (index != tokens.size) throw IllegalArgumentException()
        return value
    }

    private fun parseExpression(): Double {
        var value = parseTerm()
        while (match("+") || match("-")) {
            val operator = previousSymbol()
            val right = parseTerm()
            value = if (operator == "+") value + right else value - right
        }
        return value
    }

    private fun parseTerm(): Double {
        var value = parsePower()
        while (match("*") || match("/")) {
            val operator = previousSymbol()
            val right = parsePower()
            value = if (operator == "*") {
                value * right
            } else {
                if (right == 0.0) throw ArithmeticException()
                value / right
            }
        }
        return value
    }

    private fun parsePower(): Double {
        val value = parseUnary()
        return if (match("^")) value.pow(parsePower()) else value
    }

    private fun parseUnary(): Double {
        if (match("-")) return -parseUnary()
        if (match("+")) return parseUnary()
        return parsePostfix()
    }

    private fun parsePostfix(): Double {
        var value = parsePrimary()
        while (true) {
            value = when {
                match("!") -> factorial(value)
                match("%") -> value / 100.0
                else -> return value
            }
        }
    }

    private fun parsePrimary(): Double {
        val token = peek() ?: throw IllegalArgumentException()
        if (token is Token.Number) {
            index++
            return token.value
        }
        val symbol = (token as Token.Symbol).value
        index++
        return when (symbol) {
            "(" -> {
                val value = parseExpression()
                if (!match(")")) throw IllegalArgumentException()
                value
            }
            "pi" -> Math.PI
            "sin", "cos", "tan", "log", "ln", "sqrt" -> {
                if (!match("(")) throw IllegalArgumentException()
                val argument = parseExpression()
                if (!match(")")) throw IllegalArgumentException()
                applyFunction(symbol, argument)
            }
            else -> throw IllegalArgumentException()
        }
    }

    private fun applyFunction(name: String, argument: Double): Double = when (name) {
        "sin" -> sin(Math.toRadians(argument))
        "cos" -> cos(Math.toRadians(argument))
        "tan" -> tan(Math.toRadians(argument))
        "log" -> {
            if (argument <= 0.0) throw ArithmeticException()
            log10(argument)
        }
        "ln" -> {
            if (argument <= 0.0) throw ArithmeticException()
            ln(argument)
        }
        "sqrt" -> {
            if (argument < 0.0) throw ArithmeticException()
            sqrt(argument)
        }
        else -> throw IllegalArgumentException()
    }

    private fun factorial(value: Double): Double {
        if (value < 0.0 || value % 1.0 != 0.0 || value > 170.0) throw ArithmeticException()
        var result = 1.0
        for (n in 2..value.toInt()) result *= n
        return result
    }

    private fun match(symbol: String): Boolean {
        val token = peek() as? Token.Symbol ?: return false
        if (token.value != symbol) return false
        index++
        return true
    }

    private fun previousSymbol(): String = (tokens[index - 1] as Token.Symbol).value

    private fun peek(): Token? = tokens.getOrNull(index)
}
```

- [ ] **Step 4: Run tests and confirm they pass**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calculator:testDebugUnitTest --tests com.suite.calculator.ExpressionEngineTest
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

---

### Task 3: Tela da calculadora

**Files:**
- Modify: `apps/calculator/src/main/res/values/strings.xml`
- Modify: `apps/calculator/src/main/java/com/suite/calculator/HomeScreen.kt`

**Interfaces:**
- Consumes: `evaluateExpression(source: String): String`
- Produces: tela com modo básico e científico

- [ ] **Step 1: Replace calculator strings**

Replace `apps/calculator/src/main/res/values/strings.xml` with:

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Calculadora</string>
    <string name="mode_basic">Básica</string>
    <string name="mode_scientific">Científica</string>
</resources>
```

- [ ] **Step 2: Replace HomeScreen with the calculator UI**

Replace `apps/calculator/src/main/java/com/suite/calculator/HomeScreen.kt` with:

```kotlin
package com.suite.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen() {
    var expression by rememberSaveable { mutableStateOf("") }
    var scientific by rememberSaveable { mutableStateOf(false) }
    val basicRows = listOf(
        listOf("C", "⌫", "÷", "×"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", ",", "", ""),
    )
    val scientificRows = listOf(
        listOf("sen", "cos", "tan", "π"),
        listOf("log", "ln", "√", "^"),
        listOf("(", ")", "%", "!"),
        listOf("±", "", "", ""),
    )

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !scientific,
                    onClick = { scientific = false },
                    label = { Text(stringResource(R.string.mode_basic)) },
                )
                FilterChip(
                    selected = scientific,
                    onClick = { scientific = true },
                    label = { Text(stringResource(R.string.mode_scientific)) },
                )
            }
            Text(
                text = expression.ifEmpty { "0" },
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            )
            if (scientific) {
                scientificRows.forEach { row ->
                    KeyRow(row) { key -> expression = applyKey(expression, key) }
                }
            }
            basicRows.forEach { row ->
                KeyRow(row) { key -> expression = applyKey(expression, key) }
            }
        }
    }
}

@Composable
private fun KeyRow(keys: List<String>, onKey: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keys.forEach { key ->
            if (key.isEmpty()) {
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            } else {
                Button(
                    onClick = { onKey(key) },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                ) {
                    Text(key)
                }
            }
        }
    }
}

private fun applyKey(expression: String, key: String): String = when (key) {
    "C" -> ""
    "⌫" -> expression.dropLast(1)
    "=" -> evaluateExpression(expression)
    "±" -> if (expression.startsWith("-")) expression.drop(1) else "-$expression"
    "sen", "cos", "tan", "log", "ln" -> expression + "$key("
    "√" -> expression + "√("
    else -> expression + key
}
```

- [ ] **Step 3: Assemble the calculator**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calculator:testDebugUnitTest :apps:calculator:assembleDebug
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit**

Só execute se o usuário pedir commit.

---

### Task 4: Notas

**Files:**
- Modify: `apps/notes/build.gradle.kts`
- Modify: `apps/notes/src/main/res/values/strings.xml`
- Create: `apps/notes/src/main/java/com/suite/notes/NoteRules.kt`
- Create: `apps/notes/src/test/java/com/suite/notes/NoteRulesTest.kt`
- Create: `apps/notes/src/main/java/com/suite/notes/Note.kt`
- Create: `apps/notes/src/main/java/com/suite/notes/NoteDao.kt`
- Create: `apps/notes/src/main/java/com/suite/notes/NotesDatabase.kt`
- Create: `apps/notes/src/main/java/com/suite/notes/NotesScreen.kt`
- Create: `apps/notes/src/main/java/com/suite/notes/NoteEditorScreen.kt`
- Modify: `apps/notes/src/main/java/com/suite/notes/HomeScreen.kt`
- Modify: `apps/notes/src/main/java/com/suite/notes/MainActivity.kt`

**Interfaces:**
- Consumes: Room dependencies from Task 1
- Produces: `fun shouldPersistNote(title: String, body: String): Boolean`, `fun notesNewestFirst(notes: List<Note>): List<Note>`, Room entity `Note(id, title, body, updatedAt)`

- [ ] **Step 1: Write failing note rule tests**

Create `apps/notes/src/test/java/com/suite/notes/NoteRulesTest.kt`:

```kotlin
package com.suite.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRulesTest {
    @Test
    fun emptyNoteIsNotPersisted() {
        assertFalse(shouldPersistNote("  ", ""))
    }

    @Test
    fun noteWithTitleOrBodyIsPersisted() {
        assertTrue(shouldPersistNote("Compras", ""))
        assertTrue(shouldPersistNote("", "Leite"))
    }

    @Test
    fun notesAreOrderedByMostRecentUpdate() {
        val older = Note(id = 1, title = "A", body = "", updatedAt = 10)
        val newer = Note(id = 2, title = "B", body = "", updatedAt = 20)
        assertEquals(listOf(newer, older), notesNewestFirst(listOf(older, newer)))
    }
}
```

- [ ] **Step 2: Run tests and confirm they fail**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:notes:testDebugUnitTest --tests com.suite.notes.NoteRulesTest
```

Expected: FAIL because `Note`, `shouldPersistNote` and `notesNewestFirst` do not exist.

- [ ] **Step 3: Add Room and the note rules**

Update `apps/notes/build.gradle.kts` plugins to:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}
```

Add dependencies:

```kotlin
implementation(libs.androidx.room.runtime)
implementation(libs.androidx.room.ktx)
implementation(libs.androidx.lifecycle.runtime.compose)
ksp(libs.androidx.room.compiler)
```

Create `Note.kt`:

```kotlin
package com.suite.notes

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val updatedAt: Long,
)
```

Create `NoteRules.kt`:

```kotlin
package com.suite.notes

fun shouldPersistNote(title: String, body: String): Boolean {
    return title.isNotBlank() || body.isNotBlank()
}

fun notesNewestFirst(notes: List<Note>): List<Note> {
    return notes.sortedByDescending { it.updatedAt }
}
```

Create `apps/notes/src/main/java/com/suite/notes/NoteDao.kt`:

```kotlin
package com.suite.notes

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun findById(id: Long): Note?

    @Upsert
    suspend fun upsert(note: Note): Long

    @Delete
    suspend fun delete(note: Note)
}
```

Create `apps/notes/src/main/java/com/suite/notes/NotesDatabase.kt`:

```kotlin
package com.suite.notes

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Note::class], version = 1)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

    companion object {
        fun create(context: Context): NotesDatabase {
            return Room.databaseBuilder(context, NotesDatabase::class.java, "notes.db").build()
        }
    }
}
```

- [ ] **Step 4: Run note rule tests**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:notes:testDebugUnitTest --tests com.suite.notes.NoteRulesTest
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Build the notes UI**

Replace strings with list, editor, save, delete, confirm and empty-state copy in Portuguese.

`HomeScreen` becomes a small navigator: list or editor.

List: `Scaffold` with `TopAppBar` "Notas", `FloatingActionButton` for a new note, and rows showing title or "Sem título" plus a body excerpt. Empty list shows "Nenhuma nota ainda".

Editor: title field, body field, back saves when `shouldPersistNote` is true, otherwise discards. Delete asks confirmation "Apagar esta nota?" with "Apagar" and "Cancelar".

`MainActivity` creates the database once and passes the DAO into `HomeScreen`.

- [ ] **Step 6: Assemble notes**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:notes:testDebugUnitTest :apps:notes:assembleDebug
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Commit**

Só execute se o usuário pedir commit.

---

### Task 5: Relógio

**Files:**
- Modify: `apps/clock/build.gradle.kts`
- Modify: `apps/clock/src/main/AndroidManifest.xml`
- Modify: `apps/clock/src/main/res/values/strings.xml`
- Create: `apps/clock/src/main/java/com/suite/clock/ClockTime.kt`
- Create: `apps/clock/src/test/java/com/suite/clock/ClockTimeTest.kt`
- Create: Room files for `Alarm`
- Create: `AlarmScheduler.kt`, `AlarmReceiver.kt`, `BootReceiver.kt`, `ClockNotifications.kt`
- Create: `ClockScreen.kt`, `AlarmScreen.kt`, `StopwatchScreen.kt`, `TimerScreen.kt`
- Modify: `HomeScreen.kt`, `MainActivity.kt`

**Interfaces:**
- Consumes: Room and lifecycle from Task 1
- Produces: `fun formatDuration(millis: Long): String`, `fun nextAlarmTrigger(hour: Int, minute: Int, nowMillis: Long, zone: ZoneId): Long`

- [ ] **Step 1: Write failing clock time tests**

Create `apps/clock/src/test/java/com/suite/clock/ClockTimeTest.kt`:

```kotlin
package com.suite.clock

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTimeTest {
    @Test
    fun formatsStopwatchAndTimer() {
        assertEquals("00:00,00", formatDuration(0))
        assertEquals("01:02,03", formatDuration(62_030))
    }

    @Test
    fun schedulesAlarmLaterTodayOrTomorrow() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val now = ZonedDateTime.of(2026, 12, 19, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val laterToday = nextAlarmTrigger(11, 30, now, zone)
        val tomorrow = nextAlarmTrigger(9, 0, now, zone)
        assertEquals(
            ZonedDateTime.of(2026, 12, 19, 11, 30, 0, 0, zone).toInstant().toEpochMilli(),
            laterToday,
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 20, 9, 0, 0, 0, zone).toInstant().toEpochMilli(),
            tomorrow,
        )
    }
}
```

- [ ] **Step 2: Run tests and confirm they fail**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:clock:testDebugUnitTest --tests com.suite.clock.ClockTimeTest
```

Expected: FAIL with unresolved `formatDuration` and `nextAlarmTrigger`.

- [ ] **Step 3: Implement clock time helpers and Room**

Add the same Room, KSP and lifecycle setup used by notes.

Create `ClockTime.kt`:

```kotlin
package com.suite.clock

import java.time.Instant
import java.time.ZoneId

fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val centiseconds = (millis % 1000) / 10
    return "%02d:%02d,%02d".format(minutes, seconds, centiseconds)
}

fun nextAlarmTrigger(hour: Int, minute: Int, nowMillis: Long, zone: ZoneId): Long {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    var candidate = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
    if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
    return candidate.toInstant().toEpochMilli()
}
```

Create `Alarm` entity with `id`, `hour`, `minute`, `enabled`.

- [ ] **Step 4: Run clock time tests**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:clock:testDebugUnitTest --tests com.suite.clock.ClockTimeTest
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Add alarm scheduling, receivers and the three tabs**

Manifest permissions:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.USE_EXACT_ALARM" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.VIBRATE" />
```

Register non-exported `AlarmReceiver` and `BootReceiver`. Boot receiver listens for `BOOT_COMPLETED`.

`AlarmScheduler` uses `AlarmManager.setExactAndAllowWhileIdle` with a `PendingIntent` for the alarm id. On fire, `AlarmReceiver` posts a notification on channel `alarms` with default alarm sound, then reschedules the next day if the alarm is still enabled.

`MainActivity` requests `POST_NOTIFICATIONS` on API 33+. If `canScheduleExactAlarms()` is false, `AlarmScreen` shows "O alarme não vai tocar sem permissão de alarme exato."

`HomeScreen` hosts a `NavigationBar` with Alarme, Cronômetro and Timer.

Stopwatch uses `SystemClock.elapsedRealtime()`, start, pause, reset and lap. Laps list newest first.

Timer lets the user set hours, minutes and seconds, then start, pause and cancel. At zero it posts a notification on channel `timers`.

Save running stopwatch and timer state in `rememberSaveable` so rotation keeps the session. If the process dies, restoring the last saved elapsed values is enough for this scope.

- [ ] **Step 6: Assemble clock**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:clock:testDebugUnitTest :apps:clock:assembleDebug
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Commit**

Só execute se o usuário pedir commit.

---

### Task 6: Grade do mês e parser de feriados

**Files:**
- Create: `apps/calendar/src/main/java/com/suite/calendar/MonthGrid.kt`
- Create: `apps/calendar/src/main/java/com/suite/calendar/HolidayJson.kt`
- Create: `apps/calendar/src/test/java/com/suite/calendar/MonthGridTest.kt`
- Create: `apps/calendar/src/test/java/com/suite/calendar/HolidayJsonTest.kt`
- Modify: `apps/calendar/build.gradle.kts`

**Interfaces:**
- Consumes: serialization plugin from Task 1
- Produces: `data class MonthCell(val date: LocalDate, val inCurrentMonth: Boolean)`, `fun monthGrid(year: Int, month: Int): List<MonthCell>`, `data class Holiday(val date: String, val name: String)`, `fun parseHolidays(json: String): List<Holiday>`

- [ ] **Step 1: Write failing calendar tests**

Create `MonthGridTest.kt`:

```kotlin
package com.suite.calendar

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthGridTest {
    @Test
    fun december2026StartsOnTuesdayAndHasFortyTwoCells() {
        val cells = monthGrid(2026, 12)
        assertEquals(42, cells.size)
        assertEquals(LocalDate.of(2026, 11, 29), cells.first().date)
        assertFalse(cells.first().inCurrentMonth)
        val firstOfMonth = cells.first { it.date == LocalDate.of(2026, 12, 1) }
        assertTrue(firstOfMonth.inCurrentMonth)
        assertEquals(2, cells.indexOf(firstOfMonth))
    }
}
```

Create `HolidayJsonTest.kt`:

```kotlin
package com.suite.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class HolidayJsonTest {
    @Test
    fun readsDateAndNameAndIgnoresExtraFields() {
        val json = """
            [{"date":"2026-01-01","name":"Confraternização mundial","type":"national","weekday":"quinta-feira"}]
        """.trimIndent()
        assertEquals(
            listOf(Holiday(date = "2026-01-01", name = "Confraternização mundial")),
            parseHolidays(json),
        )
    }
}
```

December 2026 starts on Tuesday. With Sunday as the first column, index 0 is Sunday 2026-11-29 and December 1 is index 2.

- [ ] **Step 2: Run tests and confirm they fail**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calendar:testDebugUnitTest --tests com.suite.calendar.MonthGridTest --tests com.suite.calendar.HolidayJsonTest
```

Expected: FAIL with unresolved `monthGrid` and `parseHolidays`.

- [ ] **Step 3: Implement grid and parser**

Apply the serialization plugin in `apps/calendar/build.gradle.kts` and add `implementation(libs.kotlinx.serialization.json)`.

Create `MonthGrid.kt`:

```kotlin
package com.suite.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class MonthCell(
    val date: LocalDate,
    val inCurrentMonth: Boolean,
)

fun monthGrid(year: Int, month: Int): List<MonthCell> {
    val yearMonth = YearMonth.of(year, month)
    val first = yearMonth.atDay(1)
    val shift = first.dayOfWeek.value % 7
    val start = first.minusDays(shift.toLong())
    return (0 until 42).map { offset ->
        val date = start.plusDays(offset.toLong())
        MonthCell(date = date, inCurrentMonth = date.monthValue == month && date.year == year)
    }
}

fun previousMonth(year: Int, month: Int): Pair<Int, Int> {
    val previous = YearMonth.of(year, month).minusMonths(1)
    return previous.year to previous.monthValue
}

fun nextMonth(year: Int, month: Int): Pair<Int, Int> {
    val next = YearMonth.of(year, month).plusMonths(1)
    return next.year to next.monthValue
}
```

`DayOfWeek.SUNDAY.value` is 7, and `7 % 7` is 0, so Sunday stays in the first column.

Create `HolidayJson.kt`:

```kotlin
package com.suite.calendar

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Holiday(
    val date: String,
    val name: String,
)

private val holidayJson = Json { ignoreUnknownKeys = true }

fun parseHolidays(json: String): List<Holiday> {
    return holidayJson.decodeFromString(json)
}
```

- [ ] **Step 4: Run calendar unit tests**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calendar:testDebugUnitTest --tests com.suite.calendar.MonthGridTest --tests com.suite.calendar.HolidayJsonTest
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

---

### Task 7: Tela do calendário, rede e cache

**Files:**
- Modify: `apps/calendar/src/main/AndroidManifest.xml`
- Modify: `apps/calendar/src/main/res/values/strings.xml`
- Create: `apps/calendar/src/main/java/com/suite/calendar/HolidayCache.kt`
- Create: `apps/calendar/src/main/java/com/suite/calendar/HolidayApi.kt`
- Create: `apps/calendar/src/main/java/com/suite/calendar/CalendarScreen.kt`
- Modify: `apps/calendar/src/main/java/com/suite/calendar/HomeScreen.kt`
- Modify: `apps/calendar/src/main/java/com/suite/calendar/MainActivity.kt`

**Interfaces:**
- Consumes: `monthGrid`, `previousMonth`, `nextMonth`, `parseHolidays`
- Produces: calendário navegável com feriados em cache

- [ ] **Step 1: Add internet permission and Portuguese strings**

Add to the calendar manifest:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

Strings include month navigation content descriptions "Mês anterior" and "Próximo mês", weekday labels `D`, `S`, `T`, `Q`, `Q`, `S`, `S`, and the warning "Os feriados não carregaram."

- [ ] **Step 2: Implement cache and HTTP client**

Create `apps/calendar/src/main/java/com/suite/calendar/HolidayCache.kt`:

```kotlin
package com.suite.calendar

import java.io.File

class HolidayCache(private val directory: File) {
    fun read(year: Int): String? {
        val file = File(directory, "holidays-$year.json")
        return if (file.exists()) file.readText() else null
    }

    fun write(year: Int, json: String) {
        File(directory, "holidays-$year.json").writeText(json)
    }
}
```

Create `apps/calendar/src/main/java/com/suite/calendar/HolidayApi.kt`:

```kotlin
package com.suite.calendar

import java.net.HttpURLConnection
import java.net.URL

fun fetchHolidaysJson(year: Int): String {
    val connection = URL("https://brasilapi.com.br/api/feriados/v1/$year").openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    connection.requestMethod = "GET"
    return try {
        if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

fun loadHolidays(year: Int, cache: HolidayCache): List<Holiday> {
    cache.read(year)?.let { return parseHolidays(it) }
    val json = fetchHolidaysJson(year)
    val holidays = parseHolidays(json)
    cache.write(year, json)
    return holidays
}
```

Call `loadHolidays` from a coroutine on `Dispatchers.IO`. If it throws, keep the grid visible and show `Os feriados não carregaram.`

- [ ] **Step 3: Build CalendarScreen**

`HomeScreen` shows the current year and month from `LocalDate.now()`.

UI:

- header with localized month name, year, previous and next buttons
- weekday row starting at Sunday
- 42 day cells from `monthGrid`
- today uses `primaryContainer`
- days outside the month use `onSurface` at reduced alpha
- holiday days show a small `primary` dot
- tap on a holiday day shows the holiday name in a `Text` under the grid
- tap on a day without holiday clears that text
- warning text appears when holidays failed to load

- [ ] **Step 4: Assemble calendar**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew :apps:calendar:testDebugUnitTest :apps:calendar:assembleDebug
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 5: Commit**

Só execute se o usuário pedir commit.

---

### Task 8: Build completo e verificação no emulador

**Files:**
- Modify: `README.md`

**Interfaces:**
- Consumes: os quatro apps das tasks anteriores
- Produces: APKs instalados e fluxo principal verificado

- [ ] **Step 1: Update the README**

Keep the existing build commands. Add one line per app describing the feature now present: calculadora básica e científica, relógio com alarme cronômetro e timer, notas salvas, calendário mensal com feriados.

- [ ] **Step 2: Run the full test and build**

Run:

```bash
cd /home/andre/Projetos/android-suite
./gradlew testDebugUnitTest assembleDebug
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Verify on the emulator**

If `adb devices` has no `device`, start the emulator:

```bash
/home/andre/.local/share/Android/Sdk/emulator/emulator -avd pixel_api35 -no-snapshot-load -no-audio -gpu swiftshader_indirect
```

Wait until `adb shell getprop sys.boot_completed` prints `1`.

Install:

```bash
./gradlew :apps:calculator:installDebug :apps:clock:installDebug :apps:notes:installDebug :apps:calendar:installDebug
```

Then:

- Calculator: compute `2+3×4`, switch to scientific, compute `sen(30)`, confirm `0,5`. Compute `1÷0`, confirm `Erro`.
- Clock: create an alarm one minute ahead, leave the app, confirm the notification. Start the stopwatch, mark a lap, pause. Start a short timer and confirm it reaches zero.
- Notes: create a note, leave the app, reopen, confirm the note is listed, delete it.
- Calendar: open December 2026, confirm the grid and that 25 December shows Natal when the network or cache is available.

Capture one screenshot per app with `adb exec-out screencap -p`.

- [ ] **Step 4: Commit**

Só execute se o usuário pedir commit.
