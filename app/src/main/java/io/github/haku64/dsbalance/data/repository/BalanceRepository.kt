package io.github.haku64.dsbalance.data.repository

import io.github.haku64.dsbalance.BuildConfig
import io.github.haku64.dsbalance.data.local.ApiKeyDao
import io.github.haku64.dsbalance.data.local.ApiKeyEntity
import io.github.haku64.dsbalance.data.local.BalanceSnapshotDao
import io.github.haku64.dsbalance.data.local.BalanceSnapshotEntity
import io.github.haku64.dsbalance.data.local.KeySelectionStore
import io.github.haku64.dsbalance.data.local.SecretCipher
import io.github.haku64.dsbalance.data.remote.BalanceResponseDto
import io.github.haku64.dsbalance.data.remote.DeepSeekApi
import io.github.haku64.dsbalance.domain.model.ApiKey
import io.github.haku64.dsbalance.domain.model.BalanceError
import io.github.haku64.dsbalance.domain.model.KeySummary
import io.github.haku64.dsbalance.domain.model.latestOverview
import io.github.haku64.dsbalance.domain.model.userMessage
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

sealed interface AddKeyResult {
    data class Success(val key: ApiKey) : AddKeyResult
    data class Failure(val error: BalanceError, val message: String) : AddKeyResult
}

sealed interface RefreshResult {
    data object Success : RefreshResult
    data class Failure(val error: BalanceError, val message: String) : RefreshResult
}

class BalanceRepository(
    private val api: DeepSeekApi,
    private val apiKeyDao: ApiKeyDao,
    private val snapshotDao: BalanceSnapshotDao,
    private val cipher: SecretCipher,
    private val selectionStore: KeySelectionStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val keys: Flow<List<ApiKey>> = apiKeyDao.observeAll().map { list -> list.map { it.toDomain() } }

    val selectedKeyId: Flow<String?> = selectionStore.selectedKeyId

    fun observeSnapshots(keyId: String): Flow<List<BalanceSnapshotEntity>> =
        snapshotDao.observeByKey(keyId)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeKeySummaries(): Flow<List<KeySummary>> = apiKeyDao.observeAll().flatMapLatest { entities ->
        if (entities.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(
                entities.map { entity ->
                    snapshotDao.observeByKey(entity.id).map { snapshots -> entity to snapshots }
                },
            ) { pairs ->
                pairs.map { (entity, snapshots) ->
                    KeySummary(
                        key = entity.toDomain(),
                        latest = latestOverview(entity.id, snapshots),
                        snapshotCount = snapshots.size,
                    )
                }
            }
        }
    }

    suspend fun readApiKey(keyId: String): String? {
        val entity = apiKeyDao.getById(keyId) ?: return null
        return runCatching { cipher.decrypt(entity.cipherText, entity.iv, keyId) }.getOrNull()
    }

    /** 先调用官方接口验证 Key 是否可用，通过后才加密入库，并记录首次余额快照。 */
    suspend fun addKey(rawKey: String, alias: String?): AddKeyResult {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty() || cleaned.any { it.isWhitespace() }) {
            return AddKeyResult.Failure(BalanceError.INVALID_KEY, "请输入有效的 API Key")
        }
        val response = try {
            api.getBalance(bearer(cleaned))
        } catch (e: Exception) {
            val error = mapError(e)
            return AddKeyResult.Failure(error, error.userMessage())
        }

        val id = UUID.randomUUID().toString()
        val secret = cipher.encrypt(cleaned, id)
        val entity = ApiKeyEntity(
            id = id,
            alias = alias?.trim()?.takeIf { it.isNotEmpty() }?.take(ALIAS_MAX_LENGTH)
                ?: defaultAlias(cleaned),
            cipherText = secret.cipherText,
            iv = secret.iv,
            maskedKey = maskKey(cleaned),
            createdAt = clock(),
            sortOrder = apiKeyDao.nextSortOrder(),
        )
        apiKeyDao.insert(entity)
        snapshotDao.insertAll(response.toSnapshots(id, clock()))
        selectionStore.setSelectedKeyId(id)
        return AddKeyResult.Success(entity.toDomain())
    }

    suspend fun renameKey(id: String, alias: String) {
        val trimmed = alias.trim().take(ALIAS_MAX_LENGTH)
        if (trimmed.isNotEmpty()) apiKeyDao.rename(id, trimmed)
    }

    /** 删除 Key 时，外键级联会一并删除它的全部历史快照。 */
    suspend fun deleteKey(id: String) {
        val wasSelected = selectionStore.selectedKeyId.first() == id
        apiKeyDao.delete(id)
        if (wasSelected) {
            val remaining = apiKeyDao.getAll()
            selectionStore.setSelectedKeyId(remaining.firstOrNull()?.id)
        }
    }

    suspend fun selectKey(id: String) {
        selectionStore.setSelectedKeyId(id)
    }

    suspend fun clearHistory() {
        snapshotDao.deleteAll()
    }

    suspend fun refresh(keyId: String): RefreshResult {
        val rawKey = readApiKey(keyId)
            ?: return RefreshResult.Failure(BalanceError.INVALID_KEY, "API Key 读取失败，请重新添加")
        val response = try {
            api.getBalance(bearer(rawKey))
        } catch (e: Exception) {
            val error = mapError(e)
            return RefreshResult.Failure(error, error.userMessage())
        }
        snapshotDao.insertAll(response.toSnapshots(keyId, clock()))
        return RefreshResult.Success
    }

    private fun BalanceResponseDto.toSnapshots(keyId: String, now: Long): List<BalanceSnapshotEntity> =
        balanceInfos.map { info ->
            BalanceSnapshotEntity(
                keyId = keyId,
                fetchedAt = now,
                currency = info.currency,
                totalBalance = info.totalBalance,
                grantedBalance = info.grantedBalance,
                toppedUpBalance = info.toppedUpBalance,
                isAvailable = isAvailable,
            )
        }

    private fun mapError(e: Throwable): BalanceError {
        if (BuildConfig.DEBUG) {
            android.util.Log.w("DSBalance", "balance request failed: ${e.javaClass.name}: ${e.message}", e)
        }
        return when (e) {
            is HttpException -> when (e.code()) {
                401, 403 -> BalanceError.INVALID_KEY
                429 -> BalanceError.RATE_LIMITED
                in 500..599 -> BalanceError.SERVER_ERROR
                else -> BalanceError.UNKNOWN
            }
            is SerializationException -> BalanceError.PARSE
            is IOException -> BalanceError.NETWORK
            else -> BalanceError.UNKNOWN
        }
    }

    private fun ApiKeyEntity.toDomain(): ApiKey = ApiKey(
        id = id,
        alias = alias,
        maskedKey = maskedKey,
        createdAt = createdAt,
    )

    companion object {
        const val ALIAS_MAX_LENGTH = 24

        fun bearer(rawKey: String): String = "Bearer ${rawKey.trim()}"

        fun maskKey(rawKey: String): String {
            val prefix = if (rawKey.startsWith("sk-")) "sk-" else ""
            return prefix + "••••" + rawKey.takeLast(4)
        }

        fun defaultAlias(rawKey: String): String = "Key ••••" + rawKey.takeLast(4)
    }
}
