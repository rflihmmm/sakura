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

fun parseFrankfurterResponse(
    json: String,
    from: String,
    to: String,
): ExchangeRateQuote? {
    val upperTo = to.trim().uppercase()
    val rateRegex = Regex(""""$upperTo"\s*:\s*([0-9]+(?:\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)""")
    val rateMatch = rateRegex.find(json) ?: return null
    val rate = rateMatch.groupValues[1].toDoubleOrNull() ?: return null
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

fun convertCurrencyAmount(sourceAmount: Long, rate: Double): Long {
    if (sourceAmount <= 0L || rate <= 0.0) return 0L
    return (sourceAmount.toDouble() * rate).roundToLong()
}
