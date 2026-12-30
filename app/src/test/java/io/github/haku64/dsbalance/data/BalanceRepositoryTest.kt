package io.github.haku64.dsbalance.data

import io.github.haku64.dsbalance.data.repository.AddKeyResult
import io.github.haku64.dsbalance.data.repository.BalanceRepository
import io.github.haku64.dsbalance.data.repository.RefreshResult
import io.github.haku64.dsbalance.domain.model.BalanceError
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class BalanceRepositoryTest {

    private class Fixture(now: Long = 1_000_000L) {
        var now = now
        val store = InMemoryStore()
        val api = FakeDeepSeekApi()
        val selection = FakeSelectionStore()
        val repository = BalanceRepository(
            api = api,
            apiKeyDao = FakeApiKeyDao(store),
            snapshotDao = FakeSnapshotDao(store),
            cipher = FakeCipher(),
            selectionStore = selection,
            clock = { now },
        )
    }

    @Test
    fun addKey_encryptsKey_storesMaskedAlias_andRecordsFirstSnapshot() = runTest {
        val fixture = Fixture()
        val result = fixture.repository.addKey("sk-test-abcd1234", "")

        assertTrue(result is AddKeyResult.Success)
        val entity = fixture.store.keys.value.single()
        assertFalse("明文 Key 不应落库", entity.cipherText.contains("sk-test-abcd1234"))
        assertEquals("Key ••••1234", entity.alias)
        assertEquals("sk-••••1234", entity.maskedKey)
        assertEquals(entity.id, fixture.selection.selected.value)
        assertEquals(1, fixture.store.snapshots.value.size)
        assertEquals("110.00", fixture.store.snapshots.value.single().totalBalance)
    }

    @Test
    fun addKey_withInvalidKey_doesNotPersistAnything() = runTest {
        val fixture = Fixture()
        fixture.api.handler = { throw HttpException(Response.error<Any>(401, "{}".toResponseBody("application/json".toMediaType()))) }

        val result = fixture.repository.addKey("sk-bad-key", "主力号")

        assertTrue(result is AddKeyResult.Failure)
        assertEquals(BalanceError.INVALID_KEY, (result as AddKeyResult.Failure).error)
        assertTrue(fixture.store.keys.value.isEmpty())
        assertTrue(fixture.store.snapshots.value.isEmpty())
        assertEquals(null, fixture.selection.selected.value)
    }

    @Test
    fun refresh_appendsSnapshot_eachSuccess() = runTest {
        val fixture = Fixture()
        val keyId = (fixture.repository.addKey("sk-test-abcd1234", null) as AddKeyResult.Success).key.id
        fixture.now += 10 * 60 * 1000L
        fixture.api.handler = { FakeDeepSeekApi.defaultResponse(total = "105.50") }

        val result = fixture.repository.refresh(keyId)

        assertEquals(RefreshResult.Success, result)
        assertEquals(2, fixture.store.snapshots.value.size)
        assertEquals(listOf("110.00", "105.50"), fixture.store.snapshots.value.map { it.totalBalance })
    }

    @Test
    fun refresh_whenNetworkFails_returnsNetworkError_andKeepsOldSnapshots() = runTest {
        val fixture = Fixture()
        val keyId = (fixture.repository.addKey("sk-test-abcd1234", null) as AddKeyResult.Success).key.id
        fixture.api.handler = { throw IOException("no network") }

        val result = fixture.repository.refresh(keyId)

        assertTrue(result is RefreshResult.Failure)
        assertEquals(BalanceError.NETWORK, (result as RefreshResult.Failure).error)
        assertEquals(1, fixture.store.snapshots.value.size)
    }

    @Test
    fun refresh_whenRateLimited_returnsRateLimited() = runTest {
        val fixture = Fixture()
        val keyId = (fixture.repository.addKey("sk-test-abcd1234", null) as AddKeyResult.Success).key.id
        fixture.api.handler = { throw HttpException(Response.error<Any>(429, "{}".toResponseBody("application/json".toMediaType()))) }

        val result = fixture.repository.refresh(keyId)

        assertEquals(BalanceError.RATE_LIMITED, (result as RefreshResult.Failure).error)
    }

    @Test
    fun multipleKeys_keepBalancesAndSnapshotsIsolated() = runTest {
        val fixture = Fixture()
        val first = (fixture.repository.addKey("sk-first-1111", "A") as AddKeyResult.Success).key
        fixture.api.handler = { FakeDeepSeekApi.defaultResponse(total = "55.00") }
        val second = (fixture.repository.addKey("sk-second-2222", "B") as AddKeyResult.Success).key

        fixture.now += 60_000L
        fixture.api.handler = { FakeDeepSeekApi.defaultResponse(total = "30.00") }
        fixture.repository.refresh(first.id)

        val firstSnapshots = fixture.store.snapshots.value.filter { it.keyId == first.id }
        val secondSnapshots = fixture.store.snapshots.value.filter { it.keyId == second.id }
        assertEquals(listOf("110.00", "30.00"), firstSnapshots.map { it.totalBalance })
        assertEquals(listOf("55.00"), secondSnapshots.map { it.totalBalance })
    }

    @Test
    fun deleteKey_removesItsSnapshots_andSelectsRemainingKey() = runTest {
        val fixture = Fixture()
        val first = (fixture.repository.addKey("sk-first-1111", "A") as AddKeyResult.Success).key
        val second = (fixture.repository.addKey("sk-second-2222", "B") as AddKeyResult.Success).key
        assertEquals(second.id, fixture.selection.selected.value)

        fixture.repository.deleteKey(second.id)

        assertEquals(listOf(first.id), fixture.store.keys.value.map { it.id })
        assertTrue(fixture.store.snapshots.value.all { it.keyId == first.id })
        assertEquals(first.id, fixture.selection.selected.value)
    }

    @Test
    fun renameKey_trimsAndLimitsLength() = runTest {
        val fixture = Fixture()
        val key = (fixture.repository.addKey("sk-test-abcd1234", null) as AddKeyResult.Success).key
        fixture.repository.renameKey(key.id, "   " + "x".repeat(50) + "  ")
        val renamed = fixture.store.keys.value.single().alias
        assertEquals(BalanceRepository.ALIAS_MAX_LENGTH, renamed.length)
        assertEquals("x".repeat(BalanceRepository.ALIAS_MAX_LENGTH), renamed)
    }

    @Test
    fun clearHistory_removesAllSnapshots_butKeepsKeys() = runTest {
        val fixture = Fixture()
        fixture.repository.addKey("sk-test-abcd1234", null)
        fixture.repository.clearHistory()
        assertTrue(fixture.store.snapshots.value.isEmpty())
        assertNotNull(fixture.store.keys.value.firstOrNull())
    }

    @Test
    fun maskKey_andDefaultAlias() {
        assertEquals("sk-••••9f2a", BalanceRepository.maskKey("sk-1234567890abcdef9f2a"))
        assertEquals("Key ••••9f2a", BalanceRepository.defaultAlias("sk-1234567890abcdef9f2a"))
        assertEquals("••••abcd", BalanceRepository.maskKey("abcd"))
    }
}
