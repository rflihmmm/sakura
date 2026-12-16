package id.rflihmmm.sakura.data

import kotlin.math.abs
import kotlin.math.roundToLong

data class ValasCurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
)

object SakuraCurrencyFormatter {
    private val zeroDecimalCurrencies = setOf("IDR", "JPY")

    val valasCurrencies: List<ValasCurrencyOption> = listOf(
        ValasCurrencyOption("USD", "$", "US Dollar"),
        ValasCurrencyOption("SGD", "S$", "Singapore Dollar"),
        ValasCurrencyOption("JPY", "¥", "Japanese Yen"),
        ValasCurrencyOption("EUR", "€", "Euro"),
        ValasCurrencyOption("GBP", "£", "British Pound"),
        ValasCurrencyOption("AUD", "A$", "Australian Dollar"),
        ValasCurrencyOption("MYR", "RM", "Malaysian Ringgit"),
        ValasCurrencyOption("IDR", "Rp", "Indonesian Rupiah"),
    )

    fun minorUnitScale(currencyCode: String): Long {
        return if (currencyCode.trim().uppercase() in zeroDecimalCurrencies) 1L else 100L
    }

    fun supportsDecimals(currencyCode: String): Boolean {
        return minorUnitScale(currencyCode) > 1L
    }

    fun defaultStyleForCurrency(currencyCode: String): NumberFormatStyle {
        return if (currencyCode.trim().uppercase() == "IDR") {
            NumberFormatStyle.INDONESIA
        } else {
            NumberFormatStyle.US
        }
    }

    fun format(
        amount: Long,
        currencyCode: String,
        numberFormat: NumberFormatStyle = defaultStyleForCurrency(currencyCode),
    ): String {
        val code = currencyCode.trim().uppercase()
        val isNegative = amount < 0L
        val absAmount = abs(amount)
        val scale = minorUnitScale(code)
        val wholeDigits = (absAmount / scale).toString()
        val groupedWhole = groupThousands(wholeDigits, numberFormat.thousandsSeparator)
        val formattedNumber = if (scale > 1L) {
            val frac = (absAmount % scale).toInt()
            if (frac == 0) {
                groupedWhole
            } else {
                "$groupedWhole${numberFormat.decimalSeparator}${frac.toString().padStart(2, '0')}"
            }
        } else {
            groupedWhole
        }
        val prefix = currencyPrefix(code)
        return if (isNegative) "-$prefix$formattedNumber" else "$prefix$formattedNumber"
    }

    fun formatCompact(
        amount: Long,
        currencyCode: String,
        summaryFormat: SummaryNumberFormat = SummaryNumberFormat.RB_JT_M,
        numberFormat: NumberFormatStyle = defaultStyleForCurrency(currencyCode),
    ): String {
        val code = currencyCode.trim().uppercase()
        val scale = minorUnitScale(code)
        val absMajor = abs(amount).toDouble() / scale.toDouble()
        if (absMajor < 1_000.0) return format(amount, code, numberFormat)

        val isIndonesianStyle = summaryFormat == SummaryNumberFormat.RB_JT_M
        val (divisor, suffix) = when {
            absMajor >= 1_000_000_000_000.0 -> 1_000_000_000_000.0 to "T"
            absMajor >= 1_000_000_000.0 -> 1_000_000_000.0 to if (isIndonesianStyle) "M" else "B"
            absMajor >= 1_000_000.0 -> 1_000_000.0 to if (isIndonesianStyle) "jt" else "M"
            else -> 1_000.0 to if (isIndonesianStyle) "rb" else "K"
        }

        val scaledHundredths = ((absMajor / divisor) * 100.0).roundToLong()
        val whole = scaledHundredths / 100L
        val frac = (scaledHundredths % 100L).toInt()
        val decimalSep = numberFormat.decimalSeparator
        val formattedNumber = when {
            frac == 0 -> whole.toString()
            frac % 10 == 0 -> "$whole$decimalSep${frac / 10}"
            else -> "$whole$decimalSep${frac.toString().padStart(2, '0')}"
        }
        val prefix = currencyPrefix(code)
        val sign = if (amount < 0L) "-" else ""
        return "$sign$prefix$formattedNumber$suffix"
    }

    fun formatSummary(
        amount: Long,
        currencyCode: String,
        summaryFormat: SummaryNumberFormat,
        numberFormat: NumberFormatStyle = defaultStyleForCurrency(currencyCode),
    ): String {
        return formatCompact(amount, currencyCode, summaryFormat, numberFormat)
    }

    fun formatMinorUnitsForInput(amount: Long, currencyCode: String): String {
        if (amount <= 0L) return ""
        val scale = minorUnitScale(currencyCode)
        if (scale == 1L) return amount.toString()
        val whole = amount / scale
        val frac = (amount % scale).toInt()
        return if (frac == 0) {
            whole.toString()
        } else {
            "$whole.${frac.toString().padStart(2, '0')}"
        }
    }

    fun parseNominalInputToMinorUnits(canonicalInput: String, currencyCode: String): Long? {
        val trimmed = canonicalInput.trim()
        if (trimmed.isEmpty()) return null
        val scale = minorUnitScale(currencyCode)
        val dotIndex = trimmed.indexOf('.')
        if (dotIndex < 0) {
            return trimmed.toLongOrNull()?.times(scale)
        }
        val wholePart = trimmed.substring(0, dotIndex)
        val fracPart = trimmed.substring(dotIndex + 1)
        if (wholePart.isEmpty() && fracPart.isEmpty()) return null
        val whole = if (wholePart.isEmpty()) 0L else (wholePart.toLongOrNull() ?: return null)
        if (scale == 1L) return whole
        val paddedFrac = fracPart.take(2).padEnd(2, '0')
        val frac = paddedFrac.toLongOrNull() ?: return null
        return whole * scale + frac
    }

    fun normalizeNominalInput(
        previousCanonical: String,
        newRaw: String,
        currencyCode: String,
        numberFormat: NumberFormatStyle,
    ): String {
        if (!supportsDecimals(currencyCode)) {
            return newRaw.filter { it.isDigit() }
        }
        val separatorCount = newRaw.count { it == '.' || it == ',' }
        if (separatorCount == 0) {
            return newRaw.filter { it.isDigit() }
        }
        if (separatorCount == 1) {
            val sb = StringBuilder(newRaw.length)
            var seenDot = false
            var fracCount = 0
            for (ch in newRaw) {
                when {
                    ch.isDigit() -> {
                        if (seenDot) {
                            if (fracCount < 2) {
                                sb.append(ch)
                                fracCount++
                            }
                        } else {
                            sb.append(ch)
                        }
                    }
                    (ch == '.' || ch == ',') && !seenDot -> {
                        sb.append('.')
                        seenDot = true
                    }
                }
            }
            return sb.toString()
        }
        // Multiple separators: either user already had a decimal '.' and typed another separator,
        // or user pasted a formatted number such as "2.000.000,50" / "2,000,000.50".
        if (previousCanonical.contains('.')) {
            val sb = StringBuilder(newRaw.length)
            var seenDot = false
            var fracCount = 0
            for (ch in newRaw) {
                when {
                    ch.isDigit() -> {
                        if (seenDot) {
                            if (fracCount < 2) {
                                sb.append(ch)
                                fracCount++
                            }
                        } else {
                            sb.append(ch)
                        }
                    }
                    ch == '.' && !seenDot -> {
                        sb.append('.')
                        seenDot = true
                    }
                }
            }
            return sb.toString()
        }
        val lastSepIdx = newRaw.indexOfLast { it == '.' || it == ',' }
        val lastSepChar = newRaw[lastSepIdx]
        val digitsAfterLast = newRaw.substring(lastSepIdx + 1).filter { it.isDigit() }
        val treatLastAsDecimal = lastSepChar == numberFormat.decimalSeparator || digitsAfterLast.length <= 2
        return if (treatLastAsDecimal) {
            val intPart = newRaw.substring(0, lastSepIdx).filter { it.isDigit() }
            val fracPart = digitsAfterLast.take(2)
            "$intPart.$fracPart"
        } else {
            newRaw.filter { it.isDigit() }
        }
    }

    fun groupThousands(digits: String, separator: Char): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            sb.append(digits[i])
            count++
            if (count % 3 == 0 && i > 0) {
                sb.append(separator)
            }
        }
        return sb.reverse().toString()
    }

    private fun currencyPrefix(code: String): String {
        return when (code) {
            "IDR" -> "Rp "
            "USD" -> "$"
            "SGD" -> "S$"
            "JPY" -> "¥"
            "EUR" -> "€"
            "GBP" -> "£"
            "AUD" -> "A$"
            "MYR" -> "RM "
            else -> "$code "
        }
    }
}
