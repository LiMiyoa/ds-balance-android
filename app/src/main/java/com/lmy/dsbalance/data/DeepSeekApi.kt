package com.lmy.dsbalance.data

import kotlinx.serialization.SerializationException
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.util.concurrent.TimeUnit

enum class ApiErrorKind {
    INVALID_KEY,
    RATE_LIMITED,
    SERVER_ERROR,
    CLIENT_ERROR,
    INVALID_RESPONSE,
}

class BalanceApiException(
    val kind: ApiErrorKind,
    val httpCode: Int? = null,
) : Exception("Balance API error: $kind (${httpCode ?: "no status"})")

/**
 * Minimal client for DeepSeek's public balance endpoint.
 *
 * This class intentionally has no logging interceptor: request headers contain
 * the user's API key. Only the public balance endpoint is called.
 */
class DeepSeekApi(
    baseUrl: HttpUrl = DEFAULT_BASE_URL,
    private val client: OkHttpClient = defaultHttpClient(),
) {
    private val balanceUrl: HttpUrl = baseUrl.newBuilder()
        .addPathSegments("user/balance")
        .build()

    /**
     * Blocking call; callers must run it off the main thread.
     *
     * @throws BalanceApiException for HTTP or malformed-response failures.
     * @throws java.io.IOException for connectivity failures.
     */
    fun fetchBalance(apiKey: String): BalanceResponse {
        val request = Request.Builder()
            .url(balanceUrl)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val kind = when (response.code) {
                    401, 403 -> ApiErrorKind.INVALID_KEY
                    429 -> ApiErrorKind.RATE_LIMITED
                    in 500..599 -> ApiErrorKind.SERVER_ERROR
                    else -> ApiErrorKind.CLIENT_ERROR
                }
                throw BalanceApiException(kind = kind, httpCode = response.code)
            }

            val body = response.body?.string().orEmpty()
            if (body.isBlank()) {
                throw BalanceApiException(ApiErrorKind.INVALID_RESPONSE, response.code)
            }
            return try {
                AppJson.decodeFromString<BalanceResponse>(body)
            } catch (_: SerializationException) {
                throw BalanceApiException(ApiErrorKind.INVALID_RESPONSE, response.code)
            } catch (_: IllegalArgumentException) {
                throw BalanceApiException(ApiErrorKind.INVALID_RESPONSE, response.code)
            }
        }
    }

    companion object {
        val DEFAULT_BASE_URL: HttpUrl = "https://api.deepseek.com/".toHttpUrl()
        private const val USER_AGENT = "DSBalance-Android/1.0.0"

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
