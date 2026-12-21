package com.suite.calculator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class KeyKind { Digit, Function, Operator, Equals }

@Composable
fun HomeScreen() {
    var expression by rememberSaveable { mutableStateOf("") }
    var scientific by rememberSaveable { mutableStateOf(false) }
    val preview = livePreview(expression)

    val basicRows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf(if (scientific) "123" else "ƒx", "0", ",", "="),
    )
    val scientificRows = listOf(
        listOf("sen", "cos", "tan", "π"),
        listOf("log", "ln", "√", "^"),
        listOf("(", ")", "±", "!"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = expression.ifEmpty { "0" },
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 56.sp,
                lineHeight = 64.sp,
                textAlign = TextAlign.End,
                maxLines = 4,
                overflow = TextOverflow.Visible,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            )
            if (preview != null) {
                Text(
                    text = "= $preview",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 28.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            if (scientific) {
                scientificRows.forEach { row ->
                    KeyRow(
                        keys = row,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(bottom = 8.dp),
                    ) { key ->
                        expression = applyKey(expression, key) { scientific = !scientific }
                    }
                }
            }
            basicRows.forEach { row ->
                KeyRow(
                    keys = row,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(bottom = 10.dp),
                ) { key ->
                    expression = applyKey(expression, key) { scientific = !scientific }
                }
            }
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<String>,
    modifier: Modifier,
    onKey: (String) -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        keys.forEach { key ->
            CalcKey(
                label = key,
                kind = keyKind(key),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { onKey(key) },
            )
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    kind: KeyKind,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container = when (kind) {
        KeyKind.Digit -> colors.surfaceContainerHigh
        KeyKind.Function -> colors.surfaceContainerHighest
        KeyKind.Operator -> colors.surfaceContainerHighest
        KeyKind.Equals -> colors.tertiary
    }
    val content = when (kind) {
        KeyKind.Digit -> colors.onSurface
        KeyKind.Function -> colors.tertiary
        KeyKind.Operator -> colors.tertiary
        KeyKind.Equals -> colors.onTertiary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(container)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = content,
            fontSize = if (label.length > 2) 18.sp else 26.sp,
        )
    }
}

private fun keyKind(key: String): KeyKind = when (key) {
    "=" -> KeyKind.Equals
    "÷", "×", "-", "+" -> KeyKind.Operator
    "C", "⌫", "%", "ƒx", "123", "sen", "cos", "tan", "π", "log", "ln", "√", "^", "(", ")", "±", "!" -> KeyKind.Function
    else -> KeyKind.Digit
}

private fun livePreview(expression: String): String? {
    if (expression.isEmpty() || expression == "Erro") return null
    if (expression.none { it in "+-×÷%^!" || expression.contains("sen") || expression.contains("cos") || expression.contains("tan") || expression.contains("log") || expression.contains("ln") || expression.contains("√") }) {
        return null
    }
    val result = evaluateExpression(expression)
    return result.takeIf { it != "Erro" && it != expression }
}

private fun applyKey(expression: String, key: String, onToggleMode: () -> Unit): String {
    if (key == "ƒx" || key == "123") {
        onToggleMode()
        return expression
    }
    val current = if (expression == "Erro") "" else expression
    return when (key) {
        "C" -> ""
        "⌫" -> current.dropLast(1)
        "=" -> if (current.isEmpty()) current else evaluateExpression(current)
        "±" -> if (current.startsWith("-")) current.drop(1) else "-$current"
        "sen", "cos", "tan", "log", "ln" -> current + "$key("
        "√" -> current + "√("
        else -> current + key
    }
}
