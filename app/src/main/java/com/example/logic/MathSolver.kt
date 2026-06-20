package com.example.logic

import org.mariuszgromada.math.mxparser.Expression
import kotlin.math.roundToLong

object MathSolver {
    /**
     * Solves a given mathematical expression string.
     * Supports basic arithmetic and variable assignments.
     */
    fun solve(expression: String): String {
        VortexLogManager.log("Attempting to solve expression: $expression", LogType.INFO)
        
        // Pre-process common handwriting OCR glitches
        var sanitized = expression
            .replace("x", "*")
            .replace("X", "*")
            .replace("÷", "/")
            .replace(":", "/")
            .replace("s", "5")
            .replace("S", "5")
            .replace("b", "6")
            .replace("B", "8")
            .replace("z", "2")
            .replace("Z", "2")
            .replace("l", "1")
            .replace("I", "1")
            .replace("o", "0")
            .replace("O", "0")
            .replace("t", "+")
            .replace("T", "+")
            .replace("q", "9")
            .replace("Q", "9")
            .replace("g", "9")
            .replace("G", "9")
            .replace("p", "9")
            .replace("P", "9")
            .replace("a", "4")
            .replace("A", "4")
            .replace("e", "3")
            .replace("E", "3")
            .replace("=", "")
            .trim()

        // Hard filter: only keep 0-9, +, -, *, /, ., (, ), x, y, z
        sanitized = sanitized.filter { it.isDigit() || it in "+-*/.()xyzXYZ" }

        if (sanitized.isEmpty()) {
            VortexLogManager.log("Empty or invalid expression after sanitization", LogType.ERROR)
            return ""
        }

        VortexLogManager.log("Sanitized expression: $sanitized", LogType.INFO)

        return try {
            val e = Expression(sanitized)
            val result = e.calculate()
            
            if (result.isNaN()) {
                VortexLogManager.log("Calculation resulted in NaN (Not a Number)", LogType.ERROR)
                ""
            } else {
                val formattedResult = if (result == result.toLong().toDouble()) {
                    result.toLong().toString()
                } else {
                    // Round to 4 decimal places
                    ((result * 10000.0).roundToLong() / 10000.0).toString()
                }
                VortexLogManager.log("Solution found: $formattedResult", LogType.SUCCESS)
                formattedResult
            }
        } catch (e: Exception) {
            VortexLogManager.log("Solver error: ${e.message}", LogType.ERROR)
            ""
        }
    }
}
