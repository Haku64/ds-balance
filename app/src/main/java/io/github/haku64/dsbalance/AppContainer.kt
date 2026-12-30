package io.github.haku64.dsbalance

import android.content.Context
import io.github.haku64.dsbalance.data.local.AndroidKeyStoreCipher
import io.github.haku64.dsbalance.data.local.AppDatabase
import io.github.haku64.dsbalance.data.local.DataStoreKeySelectionStore
import io.github.haku64.dsbalance.data.local.DataStoreUpdatePreferences
import io.github.haku64.dsbalance.data.local.KeySelectionStore
import io.github.haku64.dsbalance.data.local.SecretCipher
import io.github.haku64.dsbalance.data.local.UpdatePreferences
import io.github.haku64.dsbalance.data.remote.DeepSeekApi
import io.github.haku64.dsbalance.data.remote.GitHubApi
import io.github.haku64.dsbalance.data.repository.BalanceRepository
import io.github.haku64.dsbalance.data.repository.UpdateRepository
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AppContainer(context: Context) {
    private val database = AppDatabase.getInstance(context)
    private val selectionStore: KeySelectionStore = DataStoreKeySelectionStore(context)
    private val cipher: SecretCipher = AndroidKeyStoreCipher()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                        redactHeader("Authorization")
                    },
                )
            }
        }
        .build()

    private val api: DeepSeekApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(DeepSeekApi::class.java)

    private val githubApi: GitHubApi = Retrofit.Builder()
        .baseUrl(GITHUB_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GitHubApi::class.java)

    private val updatePreferences: UpdatePreferences = DataStoreUpdatePreferences(context)

    val balanceRepository: BalanceRepository = BalanceRepository(
        api = api,
        apiKeyDao = database.apiKeyDao(),
        snapshotDao = database.snapshotDao(),
        cipher = cipher,
        selectionStore = selectionStore,
    )

    val updateRepository: UpdateRepository = UpdateRepository(
        api = githubApi,
        preferences = updatePreferences,
        currentVersion = BuildConfig.VERSION_NAME,
    )

    private companion object {
        const val BASE_URL = "https://api.deepseek.com/"
        const val GITHUB_API_BASE_URL = "https://api.github.com/"
    }
}
