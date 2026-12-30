package io.github.haku64.dsbalance.data

import io.github.haku64.dsbalance.data.local.ApiKeyDao
import io.github.haku64.dsbalance.data.local.ApiKeyEntity
import io.github.haku64.dsbalance.data.local.BalanceSnapshotDao
import io.github.haku64.dsbalance.data.local.BalanceSnapshotEntity
import io.github.haku64.dsbalance.data.local.EncryptedSecret
import io.github.haku64.dsbalance.data.local.KeySelectionStore
import io.github.haku64.dsbalance.data.local.SecretCipher
import io.github.haku64.dsbalance.data.remote.BalanceInfoDto
import io.github.haku64.dsbalance.data.remote.BalanceResponseDto
import io.github.haku64.dsbalance.data.remote.DeepSeekApi
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class InMemoryStore {
    val keys = MutableStateFlow<List<ApiKeyEntity>>(emptyList())
    val snapshots = MutableStateFlow<List<BalanceSnapshotEntity>>(emptyList())
    private var nextSnapshotId = 1L
    private var nextSortOrder = 0

    fun newSortOrder(): Int = nextSortOrder++
    fun newSnapshotId(): Long = nextSnapshotId++
}

class FakeApiKeyDao(private val store: InMemoryStore) : ApiKeyDao {
    override fun observeAll(): Flow<List<ApiKeyEntity>> =
        store.keys.map { list -> list.sortedWith(compareBy({ it.sortOrder }, { it.createdAt })) }

    override suspend fun getAll(): List<ApiKeyEntity> =
        store.keys.value.sortedWith(compareBy({ it.sortOrder }, { it.createdAt }))

    override suspend fun getById(id: String): ApiKeyEntity? = store.keys.value.firstOrNull { it.id == id }

    override suspend fun nextSortOrder(): Int = store.newSortOrder()

    override suspend fun insert(entity: ApiKeyEntity) {
        store.keys.value = store.keys.value + entity
    }

    override suspend fun rename(id: String, alias: String) {
        store.keys.value = store.keys.value.map { if (it.id == id) it.copy(alias = alias) else it }
    }

    override suspend fun delete(id: String) {
        store.keys.value = store.keys.value.filterNot { it.id == id }
        // 模拟 Room 外键级联删除
        store.snapshots.value = store.snapshots.value.filterNot { it.keyId == id }
    }

    override suspend fun count(): Int = store.keys.value.size
}

class FakeSnapshotDao(private val store: InMemoryStore) : BalanceSnapshotDao {
    override suspend fun insertAll(snapshots: List<BalanceSnapshotEntity>) {
        store.snapshots.value = store.snapshots.value + snapshots.map { it.copy(id = store.newSnapshotId()) }
    }

    override suspend fun latestFetch(keyId: String): List<BalanceSnapshotEntity> {
        val own = store.snapshots.value.filter { it.keyId == keyId }
        val latest = own.maxOfOrNull { it.fetchedAt } ?: return emptyList()
        return own.filter { it.fetchedAt == latest }
    }

    override fun observeByKey(keyId: String): Flow<List<BalanceSnapshotEntity>> =
        store.snapshots.map { list ->
            list.filter { it.keyId == keyId }.sortedWith(compareBy({ it.fetchedAt }, { it.id }))
        }

    override suspend fun deleteByKey(keyId: String) {
        store.snapshots.value = store.snapshots.value.filterNot { it.keyId == keyId }
    }

    override suspend fun deleteAll() {
        store.snapshots.value = emptyList()
    }
}

class FakeCipher : SecretCipher {
    override fun encrypt(plainText: String, associatedData: String): EncryptedSecret {
        val encoder = Base64.getEncoder()
        return EncryptedSecret(
            cipherText = encoder.encodeToString((associatedData + "|" + plainText).toByteArray()),
            iv = encoder.encodeToString(associatedData.toByteArray()),
        )
    }

    override fun decrypt(cipherText: String, iv: String, associatedData: String): String {
        val decoded = String(Base64.getDecoder().decode(cipherText))
        val prefix = associatedData + "|"
        require(decoded.startsWith(prefix)) { "AAD mismatch" }
        return decoded.removePrefix(prefix)
    }
}

class FakeSelectionStore : KeySelectionStore {
    val selected = MutableStateFlow<String?>(null)
    override val selectedKeyId: Flow<String?> = selected
    override suspend fun setSelectedKeyId(id: String?) {
        selected.value = id
    }
}

class FakeDeepSeekApi : DeepSeekApi {
    var handler: suspend (authorization: String) -> BalanceResponseDto = { defaultResponse() }
    var calls: Int = 0
        private set

    override suspend fun getBalance(authorization: String): BalanceResponseDto {
        calls++
        return handler(authorization)
    }

    companion object {
        fun defaultResponse(
            available: Boolean = true,
            currency: String = "CNY",
            total: String = "110.00",
            granted: String = "10.00",
            toppedUp: String = "100.00",
        ) = BalanceResponseDto(
            isAvailable = available,
            balanceInfos = listOf(BalanceInfoDto(currency, total, granted, toppedUp)),
        )
    }
}
