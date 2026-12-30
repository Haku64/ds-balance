package io.github.haku64.dsbalance.data

import io.github.haku64.dsbalance.data.remote.BalanceResponseDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceResponseParsingTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    @Test
    fun parsesOfficialSample_withCny() {
        val raw = """
            {
              "is_available": true,
              "balance_infos": [
                {
                  "currency": "CNY",
                  "total_balance": "110.00",
                  "granted_balance": "10.00",
                  "topped_up_balance": "100.00"
                }
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<BalanceResponseDto>(raw)

        assertTrue(parsed.isAvailable)
        assertEquals(1, parsed.balanceInfos.size)
        val info = parsed.balanceInfos.single()
        assertEquals("CNY", info.currency)
        assertEquals("110.00", info.totalBalance)
        assertEquals("10.00", info.grantedBalance)
        assertEquals("100.00", info.toppedUpBalance)
    }

    @Test
    fun parsesMultipleCurrencies_andIgnoresUnknownFields() {
        val raw = """
            {
              "is_available": false,
              "extra_field": "ignored",
              "balance_infos": [
                { "currency": "CNY", "total_balance": "0.00", "granted_balance": "0.00", "topped_up_balance": "0.00", "future": 1 },
                { "currency": "USD", "total_balance": "1.20", "granted_balance": "0.20", "topped_up_balance": "1.00" }
              ]
            }
        """.trimIndent()

        val parsed = json.decodeFromString<BalanceResponseDto>(raw)

        assertFalse(parsed.isAvailable)
        assertEquals(listOf("CNY", "USD"), parsed.balanceInfos.map { it.currency })
        assertEquals("1.20", parsed.balanceInfos[1].totalBalance)
    }

    @Test
    fun missingOptionalFields_fallBackToDefaults() {
        val parsed = json.decodeFromString<BalanceResponseDto>(
            """{ "is_available": true, "balance_infos": [ { "currency": "CNY", "total_balance": "5.00" } ] }""",
        )
        val info = parsed.balanceInfos.single()
        assertEquals("0", info.grantedBalance)
        assertEquals("0", info.toppedUpBalance)
    }
}
