package com.example.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Lightweight, zero-dependency inline math expression evaluator for Amount inputs.
 * Supports +, -, *, ×, /, ÷ and decimals with proper operator precedence (× / ÷ before + / -).
 */
object MathExpressionEvaluator {

    private val operatorChars = setOf('+', '-', '−', '*', '×', '/', '÷')

    fun isOperator(ch: Char): Boolean = ch in operatorChars

    /**
     * Returns true when [input] contains at least one binary math operator (excluding a leading minus).
     */
    fun hasMathOperator(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.length < 2) return false
        for (i in 1 until trimmed.length) {
            if (isOperator(trimmed[i])) return true
        }
        return false
    }

    /**
     * Sanitizes raw user text so only valid numeric/math characters are accepted,
     * prevents duplicate consecutive operators, and enforces at most one '.' per number token.
     */
    fun sanitizeInput(raw: String): String {
        val sb = StringBuilder()
        var currentSegmentHasDot = false

        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    sb.append(ch)
                }
                ch == '.' -> {
                    if (!currentSegmentHasDot) {
                        if (sb.isEmpty() || isOperator(sb.last())) {
                            sb.append('0')
                        }
                        sb.append('.')
                        currentSegmentHasDot = true
                    }
                }
                isOperator(ch) -> {
                    val normalizedOp = when (ch) {
                        '*' -> '×'
                        '/' -> '÷'
                        '−' -> '-'
                        else -> ch
                    }
                    if (sb.isEmpty()) {
                        // Do not allow leading operators on positive currency amounts
                        continue
                    }
                    val last = sb.last()
                    if (isOperator(last)) {
                        // Replace previous trailing operator cleanly
                        sb.setCharAt(sb.lastIndex, normalizedOp)
                    } else if (last == '.') {
                        // Complete dangling decimal before operator
                        sb.deleteCharAt(sb.lastIndex)
                        if (sb.isNotEmpty() && !isOperator(sb.last())) {
                            sb.append(normalizedOp)
                        }
                    } else {
                        sb.append(normalizedOp)
                    }
                    currentSegmentHasDot = false
                }
            }
        }
        return sb.toString()
    }

    /**
     * Appends [op] (+, -, ×, ÷) safely to the end of [current].
     */
    fun appendOperator(current: String, op: Char): String {
        return sanitizeInput(current + op)
    }

    /**
     * Evaluates a math expression or plain number.
     * Returns null if empty, incomplete (ends with an operator), invalid, or divides by zero.
     */
    fun evaluate(expression: String): Double? {
        val clean = expression.replace(" ", "")
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .trim()

        if (clean.isEmpty()) return null
        if (clean.last() in charArrayOf('+', '-', '*', '/')) return null

        val parser = Parser(clean)
        val value = parser.parseExpression() ?: return null
        if (!parser.isAtEnd()) return null
        if (!value.isFinite()) return null

        // Round cleanly to 2 decimal places to avoid floating-point artifacts (e.g. 0.1+0.2 = 0.30000000000000004)
        return (value * 100.0).roundToLong() / 100.0
    }

    /**
     * Formats an evaluated result for display in the live "= ₹570" preview chip.
     */
    fun formatPreview(value: Double, currencySymbol: String): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
        val sign = if (value < 0) "-" else ""
        return "$sign$currencySymbol${formatter.format(abs(value))}"
    }

    /**
     * Formats an evaluated value into a clean editable number string (e.g. "570" or "333.33").
     */
    fun formatEditableNumber(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        // expression := term (('+' | '-') term)*
        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (pos < input.length) {
                val op = input[pos]
                if (op == '+' || op == '-') {
                    pos++
                    val right = parseTerm() ?: return null
                    left = if (op == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        // term := factor (('*' | '/') factor)*
        private fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (pos < input.length) {
                val op = input[pos]
                if (op == '*' || op == '/') {
                    pos++
                    val right = parseFactor() ?: return null
                    if (op == '/') {
                        if (abs(right) < 1e-12) return null // Division by zero
                        left /= right
                    } else {
                        left *= right
                    }
                } else {
                    break
                }
            }
            return left
        }

        // factor := ('+' | '-') factor | number
        private fun parseFactor(): Double? {
            if (pos >= input.length) return null
            val ch = input[pos]
            if (ch == '+') {
                pos++
                return parseFactor()
            }
            if (ch == '-') {
                pos++
                val v = parseFactor() ?: return null
                return -v
            }
            return parseNumber()
        }

        private fun parseNumber(): Double? {
            val start = pos
            var hasDot = false
            while (pos < input.length) {
                val ch = input[pos]
                when {
                    ch.isDigit() -> pos++
                    ch == '.' && !hasDot -> {
                        hasDot = true
                        pos++
                    }
                    else -> break
                }
            }
            if (start == pos) return null
            val token = input.substring(start, pos)
            if (token == ".") return null
            return token.toDoubleOrNull()
        }
    }
}
