package com.lmy.dsbalance.data

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DeepSeekApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: DeepSeekApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = DeepSeekApi(baseUrl = server.url("/"))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun fetchBalanceSendsBearerTokenAndParsesResponse() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "is_available": true,
                      "balance_infos": [
                        {
                          "currency": "CNY",
                          "total_balance": "88.50",
                          "granted_balance": "8.50",
                          "topped_up_balance": "80.00"
                        },
                        {
                          "currency": "USD",
                          "total_balance": "3.00",
                          "granted_balance": "0.00",
                          "topped_up_balance": "3.00"
                        }
                      ]
                    }
                    """.trimIndent(),
                ),
        )

        val result = api.fetchBalance("sk-unit-test-key")

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/user/balance", request.path)
        assertEquals("Bearer sk-unit-test-key", request.getHeader("Authorization"))
        assertEquals("application/json", request.getHeader("Accept"))
        assertTrue(result.isAvailable)
        assertEquals(listOf("CNY", "USD"), result.balanceInfos.map { it.currency })
        assertEquals("88.50", result.balanceInfos.first().totalBalance)
    }

    @Test
    fun unauthorizedMapsToInvalidKey() {
        server.enqueue(MockResponse().setResponseCode(401))

        val error = expectApiError { api.fetchBalance("bad-key") }

        assertEquals(ApiErrorKind.INVALID_KEY, error.kind)
        assertEquals(401, error.httpCode)
    }

    @Test
    fun forbiddenAlsoMapsToInvalidKey() {
        server.enqueue(MockResponse().setResponseCode(403))

        val error = expectApiError { api.fetchBalance("bad-key") }

        assertEquals(ApiErrorKind.INVALID_KEY, error.kind)
        assertEquals(403, error.httpCode)
    }

    @Test
    fun rateLimitMapsToRateLimited() {
        server.enqueue(MockResponse().setResponseCode(429))

        val error = expectApiError { api.fetchBalance("sk-key") }

        assertEquals(ApiErrorKind.RATE_LIMITED, error.kind)
    }

    @Test
    fun serverFailureMapsToServerError() {
        server.enqueue(MockResponse().setResponseCode(503))

        val error = expectApiError { api.fetchBalance("sk-key") }

        assertEquals(ApiErrorKind.SERVER_ERROR, error.kind)
        assertEquals(503, error.httpCode)
    }

    @Test
    fun badRequestMapsToClientError() {
        server.enqueue(MockResponse().setResponseCode(400))

        val error = expectApiError { api.fetchBalance("sk-key") }

        assertEquals(ApiErrorKind.CLIENT_ERROR, error.kind)
        assertEquals(400, error.httpCode)
    }

    @Test
    fun malformedJsonMapsToInvalidResponse() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{not-json"),
        )

        val error = expectApiError { api.fetchBalance("sk-key") }

        assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        assertEquals(200, error.httpCode)
    }

    @Test
    fun blankSuccessBodyMapsToInvalidResponse() {
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))

        val error = expectApiError { api.fetchBalance("sk-key") }

        assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
    }

    @Test
    fun unavailableAccountCanStillReturnBalances() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "is_available": false,
                      "balance_infos": [
                        {"currency": "CNY", "total_balance": "0.00", "granted_balance": "0.00", "topped_up_balance": "0.00"}
                      ]
                    }
                    """.trimIndent(),
                ),
        )

        val result = api.fetchBalance("sk-key")

        assertFalse(result.isAvailable)
        assertEquals("0.00", result.balanceInfos.single().totalBalance)
    }

    private fun expectApiError(block: () -> Unit): BalanceApiException {
        try {
            block()
        } catch (error: BalanceApiException) {
            return error
        }
        throw AssertionError("Expected BalanceApiException")
    }
}
