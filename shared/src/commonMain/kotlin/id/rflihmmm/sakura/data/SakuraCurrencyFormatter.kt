package id.rflihmmm.sakura.data

import kotlin.math.abs
import kotlin.math.roundToLong

data class ValasCurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
)

object SakuraCurrencyFormatter {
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

    fun format(amount: Long, currencyCode: String): String {
        val code = currencyCode.trim().uppercase()
        val isNegative = amount < 0L
        val absDigits = abs(amount).toString()
        val separator = if (code == "IDR") '.' else ','
        val grouped = groupThousands(absDigits, separator)
        val prefix = currencyPrefix(code)
        return if (isNegative) "-$prefix$grouped" else "$prefix$grouped"
    }

    fun formatCompact(
        amount: Long,
        currencyCode: String,
        summaryFormat: SummaryNumberFormat = SummaryNumberFormat.RB_JT_M,
    ): String {
        val code = currencyCode.trim().uppercase()
        val absAmount = abs(amount)
        if (absAmount < 1_000L) return format(amount, code)

        val isIndonesianStyle = summaryFormat == SummaryNumberFormat.RB_JT_M
        val (divisor, suffix) = when {
            absAmount >= 1_000_000_000_000L -> 1_000_000_000_000L to "T"
            absAmount >= 1_000_000_000L -> 1_000_000_000L to if (isIndonesianStyle) "M" else "B"
            absAmount >= 1_000_000L -> 1_000_000L to if (isIndonesianStyle) "jt" else "M"
            else -> 1_000L to if (isIndonesianStyle) "rb" else "K"
        }

        val scaledHundredths = ((absAmount.toDouble() / divisor.toDouble()) * 100.0).roundToLong()
        val whole = scaledHundredths / 100L
        val frac = (scaledHundredths % 100L).toInt()
        val decimalSep = if (code == "IDR") ',' else '.'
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
    ): String {
        return formatCompact(amount, currencyCode, summaryFormat)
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

    private fun groupThousands(digits: String, separator: Char): String {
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
}
