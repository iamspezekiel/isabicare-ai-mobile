package com.example.util

import kotlin.math.roundToLong

object InputSanitizers {

    /**
     * Filters raw numeric input so at most one decimal point and [maxDecimalPlaces] digits after it remain.
     */
    fun sanitizeDecimalInput(raw: String, maxDecimalPlaces: Int = 2): String {
        val out = StringBuilder()
        var seenDot = false
        var decimalsAfterDot = 0
        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    if (!seenDot) {
                        out.append(ch)
                    } else if (decimalsAfterDot < maxDecimalPlaces) {
                        out.append(ch)
                        decimalsAfterDot++
                    }
                }
                ch == '.' && !seenDot -> {
                    if (out.isEmpty()) out.append('0')
                    out.append('.')
                    seenDot = true
                }
            }
        }
        return out.toString()
    }

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all { it.isDigit() }

    fun ngnToKobo(amountNgn: Double): Long {
        require(amountNgn.isFinite() && amountNgn > 0.0) { "Enter a valid positive amount." }
        return (amountNgn * 100.0).roundToLong()
    }
}
