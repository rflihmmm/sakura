package id.rflihmmm.sakura.data

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataTaskWithURL
import kotlin.coroutines.resume

private class IosFrankfurterExchangeRateClient : ExchangeRateClient {
    override suspend fun fetchRate(from: String, to: String): Result<ExchangeRateQuote> {
        val normFrom = from.trim().uppercase()
        val normTo = to.trim().uppercase()
        if (normFrom == normTo) {
            return Result.success(ExchangeRateQuote(from = normFrom, to = normTo, rate = 1.0))
        }

        val url = NSURL.URLWithString("https://api.frankfurter.app/latest?from=$normFrom&to=$normTo")
            ?: return Result.failure(IllegalArgumentException("Invalid Frankfurter URL"))

        return suspendCancellableCoroutine { cont ->
            val task = NSURLSession.sharedSession.dataTaskWithURL(url) { data: NSData?, _, error ->
                if (!cont.isActive) return@dataTaskWithURL
                if (error != null) {
                    cont.resume(Result.failure(IllegalStateException(error.localizedDescription)))
                    return@dataTaskWithURL
                }
                val body = data?.let {
                    NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString()
                }
                val quote = body?.let { parseFrankfurterResponse(it, normFrom, normTo) }
                if (quote != null) {
                    cont.resume(Result.success(quote))
                } else {
                    cont.resume(Result.failure(IllegalStateException("Invalid Frankfurter response")))
                }
            }
            cont.invokeOnCancellation { task.cancel() }
            task.resume()
        }
    }
}

actual fun createFrankfurterExchangeRateClient(): ExchangeRateClient {
    return IosFrankfurterExchangeRateClient()
}
