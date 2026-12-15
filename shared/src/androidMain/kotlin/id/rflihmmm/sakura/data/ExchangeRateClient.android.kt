package id.rflihmmm.sakura.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private class AndroidFrankfurterExchangeRateClient : ExchangeRateClient {
    override suspend fun fetchRate(from: String, to: String): Result<ExchangeRateQuote> {
        val normFrom = from.trim().uppercase()
        val normTo = to.trim().uppercase()
        if (normFrom == normTo) {
            return Result.success(ExchangeRateQuote(from = normFrom, to = normTo, rate = 1.0))
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://api.frankfurter.app/latest?from=$normFrom&to=$normTo")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("Frankfurter API error: HTTP $code")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    parseFrankfurterResponse(body, normFrom, normTo)
                        ?: error("Invalid Frankfurter response for $normFrom -> $normTo")
                } finally {
                    conn.disconnect()
                }
            }
        }
    }
}

actual fun createFrankfurterExchangeRateClient(): ExchangeRateClient {
    return AndroidFrankfurterExchangeRateClient()
}
