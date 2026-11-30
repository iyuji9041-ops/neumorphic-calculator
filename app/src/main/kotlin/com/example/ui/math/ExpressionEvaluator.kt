package com.example.ui.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode {
    DEG, RAD
}

sealed interface EvalResult {
    data class Success(val value: Double, val formatted: String) : EvalResult
    data class Error(val message: String) : EvalResult
}

/**
 * Fast recursive-descent expression parser and evaluator supporting:
 * - BODMAS/PEMDAS precedence (+, -, ×, ÷, ^ right-associative, parentheses)
 * - Smart percentage (A + B% = A + A*B/100; standalone/multiplicative B% = B/100)
 * - Unary +/-, factorial (!), implicit multiplication (2π, 2(3+4), 3sin(30))
 * - Scientific functions (sin, cos, tan, sin⁻¹, cos⁻¹, tan⁻¹, log, ln, √, abs)
 * - IEEE-754 rounding cleanup via BigDecimal MathContext(12)
 */
object ExpressionEvaluator {

    private val US_SYMBOLS = DecimalFormatSymbols(Locale.US)
    private val PRECISION_CONTEXT = MathContext(12, RoundingMode.HALF_UP)

    val FUNCTION_TOKENS = listOf(
        "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
        "asin(", "acos(", "atan(",
        "sin(", "cos(", "tan(",
        "log(", "ln(", "√(", "abs("
    )

    fun evaluate(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalResult {
        val cleaned = normalizeExpression(expression)
        if (cleaned.isEmpty()) return EvalResult.Error("Empty")

        return try {
            val parser = Parser(cleaned, angleMode)
            val result = parser.parse()
            if (result.isNaN()) {
                EvalResult.Error("Undefined")
            } else if (result.isInfinite()) {
                EvalResult.Error("Overflow")
            } else {
                EvalResult.Success(result, formatNumber(result))
            }
        } catch (e: EvalException) {
            EvalResult.Error(e.message ?: "Error")
        } catch (_: Exception) {
            EvalResult.Error("Error")
        }
    }

    /**
     * Evaluates only if the expression looks complete enough for a live preview
     * (i.e. contains at least one operator, function, constant, or parenthesis, and doesn't end on a dangling operator).
     */
    fun evaluatePreview(expression: String, angleMode: AngleMode = AngleMode.DEG): String? {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return null
        val lastChar = trimmed.last()
        if (lastChar in charArrayOf('+', '-', '×', '÷', '*', '/', '^', '(', '.')) return null

        val hasOperation = trimmed.any {
            it in charArrayOf('+', '-', '×', '÷', '*', '/', '^', '%', '!', '(', 'π', 'e', '√')
        } || trimmed.any { it.isLetter() }
        if (!hasOperation) return null

        return when (val res = evaluate(trimmed, angleMode)) {
            is EvalResult.Success -> res.formatted
            is EvalResult.Error -> null
        }
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN()) return "Undefined"
        if (value.isInfinite()) return "Overflow"

        val snapped = if (abs(value) < 1e-12) 0.0 else value
        if (snapped == 0.0) return "0"

        val absVal = abs(snapped)
        return if (absVal >= 1e12 || absVal < 1e-7) {
            val df = DecimalFormat("0.######E0", US_SYMBOLS)
            df.format(snapped)
        } else {
            val bd = BigDecimal.valueOf(snapped)
                .round(PRECISION_CONTEXT)
                .stripTrailingZeros()
            if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
        }
    }

    private fun normalizeExpression(raw: String): String {
        val sb = StringBuilder(raw.length + 4)
        var openParens = 0
        for (ch in raw) {
            if (ch.isWhitespace()) continue
            when (ch) {
                '×' -> sb.append('*')
                '÷' -> sb.append('/')
                '−' -> sb.append('-')
                '(' -> {
                    openParens++
                    sb.append('(')
                }
                ')' -> {
                    if (openParens > 0) {
                        openParens--
                        sb.append(')')
                    }
                }
                else -> sb.append(ch)
            }
        }
        repeat(openParens) { sb.append(')') }
        return sb.toString()
    }

    private class EvalException(message: String) : RuntimeException(message)

    private data class TermResult(val value: Double, val endsWithPercent: Boolean, val canImplicitMultiply: Boolean)

    private class Parser(
        private val input: String,
        private val angleMode: AngleMode
    ) {
        private var pos = 0

        fun parse(): Double {
            val value = parseExpression()
            if (pos < input.length) {
                throw EvalException("Syntax error")
            }
            return value
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun match(ch: Char): Boolean {
            if (peek() == ch) {
                pos++
                return true
            }
            return false
        }

        private fun startsWith(prefix: String): Boolean = input.startsWith(prefix, pos)

        private fun parseExpression(): Double {
            var value = parseTerm().value
            while (pos < input.length) {
                when {
                    match('+') -> {
                        val right = parseTerm()
                        value = if (right.endsWithPercent) {
                            value + (value * right.value)
                        } else {
                            value + right.value
                        }
                    }
                    match('-') -> {
                        val right = parseTerm()
                        value = if (right.endsWithPercent) {
                            value - (value * right.value)
                        } else {
                            value - right.value
                        }
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseTerm(): TermResult {
            var left = parsePower()
            var isPurePercentTerm = left.endsWithPercent
            while (pos < input.length) {
                when {
                    match('*') -> {
                        val right = parsePower()
                        left = TermResult(left.value * right.value, false, right.canImplicitMultiply)
                        isPurePercentTerm = false
                    }
                    match('/') -> {
                        val right = parsePower()
                        if (abs(right.value) == 0.0) {
                            throw EvalException("Cannot divide by 0")
                        }
                        left = TermResult(left.value / right.value, false, right.canImplicitMultiply)
                        isPurePercentTerm = false
                    }
                    canStartImplicitFactor(left.canImplicitMultiply) -> {
                        val right = parsePower()
                        left = TermResult(left.value * right.value, false, right.canImplicitMultiply)
                        isPurePercentTerm = false
                    }
                    else -> break
                }
            }
            return TermResult(left.value, isPurePercentTerm, left.canImplicitMultiply)
        }

        private fun canStartImplicitFactor(prevEndedWithSymbol: Boolean): Boolean {
            val ch = peek() ?: return false
            return when {
                ch == '(' || ch == 'π' || ch == '√' || ch.isLetter() -> true
                ch.isDigit() || ch == '.' -> prevEndedWithSymbol
                else -> false
            }
        }

        private fun parsePower(): TermResult {
            val base = parseUnary()
            if (match('^')) {
                val exponent = parsePower()
                val res = base.value.pow(exponent.value)
                if (res.isNaN()) throw EvalException("Domain error")
                return TermResult(res, false, exponent.canImplicitMultiply)
            }
            return base
        }

        private fun parseUnary(): TermResult {
            return when {
                match('+') -> parseUnary()
                match('-') -> {
                    val inner = parseUnary()
                    TermResult(-inner.value, inner.endsWithPercent, inner.canImplicitMultiply)
                }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): TermResult {
            var result = parsePrimary()
            var endedWithPercent = false
            while (pos < input.length) {
                when {
                    match('%') -> {
                        result = TermResult(result.value / 100.0, true, true)
                        endedWithPercent = true
                    }
                    match('!') -> {
                        result = TermResult(factorial(result.value), false, true)
                        endedWithPercent = false
                    }
                    else -> break
                }
            }
            return TermResult(result.value, endedWithPercent, result.canImplicitMultiply)
        }

        private fun parsePrimary(): TermResult {
            val ch = peek() ?: throw EvalException("Syntax error")

            if (match('(')) {
                val inner = parseExpression()
                if (!match(')')) throw EvalException("Missing )")
                return TermResult(inner, false, true)
            }

            if (match('π')) {
                return TermResult(PI, false, true)
            }

            if (match('√')) {
                val arg = if (match('(')) {
                    val inner = parseExpression()
                    if (!match(')')) throw EvalException("Missing )")
                    inner
                } else {
                    parseUnary().value
                }
                if (arg < 0.0) throw EvalException("Domain error")
                return TermResult(sqrt(arg), false, true)
            }

            // Inverse trig tokens like sin⁻¹(
            val invFunctions = listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(")
            for (fn in invFunctions) {
                if (startsWith(fn)) {
                    pos += fn.length
                    val arg = parseExpression()
                    if (!match(')')) throw EvalException("Missing )")
                    val res = evaluateFunction(fn.dropLast(1), arg)
                    return TermResult(res, false, true)
                }
            }

            if (ch.isDigit() || ch == '.') {
                return TermResult(parseNumber(), false, false)
            }

            if (ch.isLetter()) {
                val start = pos
                while (pos < input.length && input[pos].isLetter()) {
                    pos++
                }
                val ident = input.substring(start, pos)
                if (ident == "e" && peek() != '(') {
                    return TermResult(Math.E, false, true)
                }
                val arg = if (match('(')) {
                    val inner = parseExpression()
                    if (!match(')')) throw EvalException("Missing )")
                    inner
                } else {
                    parseUnary().value
                }
                return TermResult(evaluateFunction(ident, arg), false, true)
            }

            throw EvalException("Syntax error")
        }

        private fun parseNumber(): Double {
            val start = pos
            var dotCount = 0
            while (pos < input.length) {
                val c = input[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.') {
                    dotCount++
                    if (dotCount > 1) throw EvalException("Invalid number")
                    pos++
                } else if (c == 'E' && pos + 1 < input.length &&
                    (input[pos + 1].isDigit() || input[pos + 1] == '+' || input[pos + 1] == '-')
                ) {
                    // Scientific notation inside formatted results like 1.5E12 or 1.5E-8
                    pos++
                    if (input[pos] == '+' || input[pos] == '-') pos++
                    if (pos >= input.length || !input[pos].isDigit()) {
                        throw EvalException("Invalid exponent")
                    }
                    while (pos < input.length && input[pos].isDigit()) pos++
                    break
                } else {
                    break
                }
            }
            val token = input.substring(start, pos)
            if (token == ".") throw EvalException("Invalid number")
            return token.toDoubleOrNull() ?: throw EvalException("Invalid number")
        }

        private fun toRadians(value: Double): Double =
            if (angleMode == AngleMode.DEG) Math.toRadians(value) else value

        private fun fromRadians(radians: Double): Double =
            if (angleMode == AngleMode.DEG) Math.toDegrees(radians) else radians

        private fun evaluateFunction(name: String, arg: Double): Double {
            return when (name) {
                "sin" -> sin(toRadians(arg))
                "cos" -> cos(toRadians(arg))
                "tan" -> {
                    val rad = toRadians(arg)
                    if (abs(cos(rad)) < 1e-12) throw EvalException("Undefined")
                    tan(rad)
                }
                "sin⁻¹", "asin" -> {
                    if (arg < -1.0 || arg > 1.0) throw EvalException("Domain error")
                    fromRadians(asin(arg))
                }
                "cos⁻¹", "acos" -> {
                    if (arg < -1.0 || arg > 1.0) throw EvalException("Domain error")
                    fromRadians(acos(arg))
                }
                "tan⁻¹", "atan" -> fromRadians(atan(arg))
                "log" -> {
                    if (arg <= 0.0) throw EvalException("Domain error")
                    log10(arg)
                }
                "ln" -> {
                    if (arg <= 0.0) throw EvalException("Domain error")
                    ln(arg)
                }
                "abs" -> abs(arg)
                else -> throw EvalException("Unknown function")
            }
        }

        private fun factorial(n: Double): Double {
            if (n < 0.0 || abs(n - round(n)) > 1e-9) {
                throw EvalException("Domain error")
            }
            val intN = round(n).toInt()
            if (intN > 170) throw EvalException("Overflow")
            var acc = 1.0
            for (i in 2..intN) {
                acc *= i
            }
            return acc
        }
    }
}
