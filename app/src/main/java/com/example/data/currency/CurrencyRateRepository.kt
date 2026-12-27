package com.example.data.currency

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String,
    val flag: String,
)

val SUPPORTED_CURRENCIES = listOf(
    CurrencyInfo("USD", "US Dollar", "$", "🇺🇸"),
    CurrencyInfo("EUR", "Euro", "€", "🇪🇺"),
    CurrencyInfo("GBP", "British Pound", "£", "🇬🇧"),
    CurrencyInfo("JPY", "Japanese Yen", "¥", "🇯🇵"),
    CurrencyInfo("CAD", "Canadian Dollar", "CA$", "🇨🇦"),
    CurrencyInfo("AUD", "Australian Dollar", "A$", "🇦🇺"),
    CurrencyInfo("CHF", "Swiss Franc", "CHF", "🇨🇭"),
    CurrencyInfo("CNY", "Chinese Yuan", "¥", "🇨🇳"),
    CurrencyInfo("INR", "Indian Rupee", "₹", "🇮🇳"),
    CurrencyInfo("MXN", "Mexican Peso", "MX$", "🇲🇽"),
    CurrencyInfo("BRL", "Brazilian Real", "R$", "🇧🇷"),
    CurrencyInfo("KRW", "South Korean Won", "₩", "🇰🇷"),
    CurrencyInfo("SGD", "Singapore Dollar", "S$", "🇸🇬"),
    CurrencyInfo("HKD", "Hong Kong Dollar", "HK$", "🇭🇰"),
    CurrencyInfo("NZD", "New Zealand Dollar", "NZ$", "🇳🇿"),
    CurrencyInfo("ZAR", "South African Rand", "R", "🇿🇦"),
    CurrencyInfo("NGN", "Nigerian Naira", "₦", "🇳🇬"),
    CurrencyInfo("KES", "Kenyan Shilling", "KSh", "🇰🇪"),
    CurrencyInfo("EGP", "Egyptian Pound", "E£", "🇪🇬"),
    CurrencyInfo("GHS", "Ghanaian Cedi", "₵", "🇬🇭"),
    CurrencyInfo("JMD", "Jamaican Dollar", "J$", "🇯🇲"),
    CurrencyInfo("TTD", "Trinidad Dollar", "TT$", "🇹🇹"),
    CurrencyInfo("BBD", "Barbadian Dollar", "Bds$", "🇧🇧"),
    CurrencyInfo("SAR", "Saudi Riyal", "﷼", "🇸🇦"),
    CurrencyInfo("AED", "UAE Dirham", "د.إ", "🇦🇪"),
    CurrencyInfo("PHP", "Philippine Peso", "₱", "🇵🇭"),
    CurrencyInfo("IDR", "Indonesian Rupiah", "Rp", "🇮🇩"),
    CurrencyInfo("THB", "Thai Baht", "฿", "🇹🇭"),
    CurrencyInfo("MYR", "Malaysian Ringgit", "RM", "🇲🇾"),
    CurrencyInfo("VND", "Vietnamese Dong", "₫", "🇻🇳"),
    CurrencyInfo("PKR", "Pakistani Rupee", "₨", "🇵🇰"),
    CurrencyInfo("BDT", "Bangladeshi Taka", "৳", "🇧🇩"),
    CurrencyInfo("TRY", "Turkish Lira", "₺", "🇹🇷"),
    CurrencyInfo("PLN", "Polish Zloty", "zł", "🇵🇱"),
    CurrencyInfo("SEK", "Swedish Krona", "kr", "🇸🇪"),
    CurrencyInfo("NOK", "Norwegian Krone", "kr", "🇳🇴"),
    CurrencyInfo("DKK", "Danish Krone", "kr", "🇩🇰"),
)

data class ExchangeRatesSnapshot(
    val ratesPerUsd: Map<String, Double>,
    val updatedLabel: String,
    val fromCache: Boolean,
)

/**
 * Fetches real live currency exchange rates from the public no-key open.er-api.com endpoint
 * and caches the latest real response in SharedPreferences for fast offline conversion.
 */
class CurrencyRateRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("lunar_fx_cache", Context.MODE_PRIVATE)

    fun getCachedSnapshot(): ExchangeRatesSnapshot? {
        val raw = prefs.getString("rates_json", null) ?: return null
        val updated = prefs.getString("updated_label", "Saved rate") ?: "Saved rate"
        val map = parseRates(raw)
        if (map.isEmpty()) return null
        return ExchangeRatesSnapshot(
            ratesPerUsd = map,
            updatedLabel = updated,
            fromCache = true,
        )
    }

    suspend fun fetchLiveRates(): Result<ExchangeRatesSnapshot> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://open.er-api.com/v6/latest/USD")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Rate server returned HTTP $code"))
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val result = root.optString("result")
            if (result != "success") {
                return@withContext Result.failure(IllegalStateException("Could not read live exchange rates"))
            }
            val ratesObj = root.getJSONObject("rates")
            val updated = root.optString("time_last_update_utc")
                .substringBefore(" +0000")
                .ifBlank { "Live" }
            val map = parseRates(ratesObj.toString())
            if (map.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No exchange rates returned"))
            }
            prefs.edit()
                .putString("rates_json", ratesObj.toString())
                .putString("updated_label", updated)
                .apply()

            Result.success(
                ExchangeRatesSnapshot(
                    ratesPerUsd = map,
                    updatedLabel = updated,
                    fromCache = false,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseRates(jsonStr: String): Map<String, Double> {
        return try {
            val obj = JSONObject(jsonStr)
            val result = mutableMapOf<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, Double.NaN)
                if (!v.isNaN() && v > 0.0) {
                    result[k.uppercase()] = v
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun convert(amount: Double, fromCode: String, toCode: String, ratesPerUsd: Map<String, Double>): Double? {
        val fromRate = ratesPerUsd[fromCode.uppercase()] ?: return null
        val toRate = ratesPerUsd[toCode.uppercase()] ?: return null
        if (fromRate <= 0.0) return null
        return (amount / fromRate) * toRate
    }
}
