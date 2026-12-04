package com.financia.app.core.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Formatador monetário estilo app bancário (sem precisar digitar vírgula ou ponto):
 * - Armazena internamente apenas os dígitos dos centavos (ex.: "5" -> 0,05 | "500" -> 5,00 | "15000" -> 150,00 | "125000" -> 1.250,00).
 * - Suporta também colar textos formatados (ex.: "R$ 1.234,56" ou "150,5").
 */
object CurrencyInputFormatter {

    private const val MAX_DIGITS = 11 // até R$ 999.999.999,99

    private val brlSymbols = DecimalFormatSymbols(Locale("pt", "BR")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    /**
     * Converte um Double (ex.: 150.5) na string de dígitos de centavos ("15050").
     * Retorna "" para valores <= 0.
     */
    fun digitsFromDouble(value: Double): String {
        if (value <= 0.0 || value.isNaN() || value.isInfinite()) return ""
        val cents = (value * 100.0).roundToLong().coerceAtLeast(0L)
        return if (cents == 0L) "" else cents.toString().take(MAX_DIGITS)
    }

    /**
     * Converte uma string de dígitos de centavos ("15050") para Double (150.50).
     */
    fun doubleFromDigits(digits: String): Double {
        val cents = centsFromDigits(digits)
        return cents / 100.0
    }

    /**
     * Converte uma string de dígitos de centavos em Long.
     */
    fun centsFromDigits(digits: String): Long {
        val clean = digits.filter { it.isDigit() }.trimStart('0').take(MAX_DIGITS)
        if (clean.isEmpty()) return 0L
        return clean.toLongOrNull() ?: 0L
    }

    /**
     * Extrai os dígitos de centavos a partir da entrada do usuário (digitação direta, backspace ou colagem).
     * Exemplos:
     * - "0,05" + '0' -> "0,050" -> "50" (0,50)
     * - "150,00" + backspace -> "150,0" -> "1500" (15,00)
     * - Colar "R$ 1.234,56" -> "123456" (1.234,56)
     * - Colar "R$ 150,5" -> "15050" (150,50)
     */
    fun extractDigitsFromInput(rawInput: String, previousDigits: String = ""): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        // Detecta colagem explícita com símbolo de moeda e 1 casa decimal (ex.: "R$ 150,5")
        val pastedSingleDecimal = Regex("""^(?:R\$|US\$|€)?\s*\d[\d.]*[.,](\d)$""", RegexOption.IGNORE_CASE)
        val isLikelyPaste = kotlin.math.abs(trimmed.length - formatDigits(previousDigits).length) > 1
        if (isLikelyPaste && pastedSingleDecimal.matches(trimmed)) {
            val baseDigits = trimmed.filter { it.isDigit() } + "0"
            return baseDigits.trimStart('0').take(MAX_DIGITS)
        }

        val onlyDigits = trimmed.filter { it.isDigit() }.trimStart('0')
        if (onlyDigits.isEmpty()) return ""
        return onlyDigits.take(MAX_DIGITS)
    }

    /**
     * Formata os dígitos de centavos para exibição sem símbolo ("1.250,00").
     * Retorna "" quando vazio/zero (para mostrar o placeholder "0,00").
     */
    fun formatDigits(digits: String): String {
        val cents = centsFromDigits(digits)
        if (cents <= 0L) return ""
        val value = cents / 100.0
        val formatter = DecimalFormat("#,##0.00", brlSymbols)
        return formatter.format(value)
    }
}
