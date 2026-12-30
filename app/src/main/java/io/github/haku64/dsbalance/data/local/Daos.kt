package io.github.haku64.dsbalance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ApiKeyDao {
    @Query("SELECT * FROM api_keys ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<ApiKeyEntity>>

    @Query("SELECT * FROM api_keys ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<ApiKeyEntity>

    @Query("SELECT * FROM api_keys WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ApiKeyEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM api_keys")
    suspend fun nextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ApiKeyEntity)

    @Query("UPDATE api_keys SET alias = :alias WHERE id = :id")
    suspend fun rename(id: String, alias: String)

    @Query("DELETE FROM api_keys WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT COUNT(*) FROM api_keys")
    suspend fun count(): Int
}

@Dao
interface BalanceSnapshotDao {
    @Insert
    suspend fun insertAll(snapshots: List<BalanceSnapshotEntity>)

    @Query(
        "SELECT * FROM balance_snapshots WHERE keyId = :keyId AND fetchedAt = " +
            "(SELECT MAX(fetchedAt) FROM balance_snapshots WHERE keyId = :keyId) ORDER BY currency ASC",
    )
    suspend fun latestFetch(keyId: String): List<BalanceSnapshotEntity>

    @Query("SELECT * FROM balance_snapshots WHERE keyId = :keyId ORDER BY fetchedAt ASC, id ASC")
    fun observeByKey(keyId: String): Flow<List<BalanceSnapshotEntity>>

    @Query("DELETE FROM balance_snapshots WHERE keyId = :keyId")
    suspend fun deleteByKey(keyId: String)

    @Query("DELETE FROM balance_snapshots")
    suspend fun deleteAll()
}
