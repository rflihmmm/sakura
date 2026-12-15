package id.rflihmmm.sakura.data

import kotlin.math.abs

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
        val prefix = when (code) {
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
        return if (isNegative) "-$prefix$grouped" else "$prefix$grouped"
    }

    fun formatCompact(amount: Long, currencyCode: String): String {
        return format(amount, currencyCode)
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
