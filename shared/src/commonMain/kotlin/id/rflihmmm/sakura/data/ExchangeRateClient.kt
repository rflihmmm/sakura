package id.rflihmmm.sakura.data

import kotlin.math.roundToLong

data class ExchangeRateQuote(
    val from: String,
    val to: String,
    val rate: Double,
    val date: String? = null,
)

interface ExchangeRateClient {
    suspend fun fetchRate(from: String, to: String): Result<ExchangeRateQuote>
}

expect fun createFrankfurterExchangeRateClient(): ExchangeRateClient

fun frankfurterRateUrl(from: String, to: String): String {
    val base = from.trim().lowercase()
    val quote = to.trim().lowercase()
    return "https://api.frankfurter.dev/v2/rate/$base/$quote"
}

fun parseFrankfurterResponse(
    json: String,
    from: String,
    to: String,
): ExchangeRateQuote? {
    val upperTo = to.trim().uppercase()
    // Frankfurter v2: {"date":"2026-12-11","base":"EUR","quote":"USD","rate":1.082}
    val v2RateRegex = Regex(""""rate"\s*:\s*([0-9]+(?:\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)""")
    // Fallback v1: {"rates":{"USD":1.082}}
    val v1RateRegex = Regex(""""$upperTo"\s*:\s*([0-9]+(?:\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)""")

    val rateStr = v2RateRegex.find(json)?.groupValues?.getOrNull(1)
        ?: v1RateRegex.find(json)?.groupValues?.getOrNull(1)
        ?: return null
    val rate = rateStr.toDoubleOrNull() ?: return null
    if (rate <= 0.0) return null

    val dateRegex = Regex(""""date"\s*:\s*"([^"]+)"""")
    val date = dateRegex.find(json)?.groupValues?.getOrNull(1)

    return ExchangeRateQuote(
        from = from.trim().uppercase(),
        to = upperTo,
        rate = rate,
        date = date,
    )
}

fun convertCurrencyAmount(
    sourceAmount: Long,
    rate: Double,
    fromCurrency: String = "IDR",
    toCurrency: String = "IDR",
): Long {
    if (sourceAmount <= 0L || rate <= 0.0) return 0L
    val fromScale = SakuraCurrencyFormatter.minorUnitScale(fromCurrency).toDouble()
    val toScale = SakuraCurrencyFormatter.minorUnitScale(toCurrency).toDouble()
    val majorSource = sourceAmount.toDouble() / fromScale
    return (majorSource * rate * toScale).roundToLong()
}
