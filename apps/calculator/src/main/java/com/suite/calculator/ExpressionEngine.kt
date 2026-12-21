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
    } catch (_: NumberFormatException) {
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
            val percent = previousWasPercent()
            value = if (percent) {
                if (operator == "+") value + value * right else value - value * right
            } else if (operator == "+") {
                value + right
            } else {
                value - right
            }
        }
        return value
    }

    private fun parseTerm(): Double {
        var value = parsePower()
        while (true) {
            value = when {
                match("*") -> value * parsePower()
                match("/") -> {
                    val right = parsePower()
                    if (right == 0.0) throw ArithmeticException()
                    value / right
                }
                isJuxtapose() -> value * parsePower()
                else -> return value
            }
        }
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

    private fun previousWasPercent(): Boolean {
        val token = tokens.getOrNull(index - 1) as? Token.Symbol ?: return false
        return token.value == "%"
    }

    private fun isJuxtapose(): Boolean {
        return when (val token = peek()) {
            is Token.Number -> true
            is Token.Symbol -> token.value == "(" ||
                token.value == "pi" ||
                token.value == "sin" ||
                token.value == "cos" ||
                token.value == "tan" ||
                token.value == "log" ||
                token.value == "ln" ||
                token.value == "sqrt"
            null -> false
        }
    }
}
