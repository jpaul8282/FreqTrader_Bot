package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BotProfile
import com.example.data.model.ThemeMode
import com.example.data.network.FreqtradeClientFactory
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.freqtradeDataStore by preferencesDataStore(name = "freqtrade_connection_prefs")

data class SavedBotConnection(
    val serverUrl: String = "http://10.0.2.2:8080",
    val username: String = "freqtrader",
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val pollIntervalSeconds: Int = 10,
    val maxRetries: Int = 2,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val compactCards: Boolean = false,
    val savedProfiles: List<BotProfile> = emptyList(),
    val activeProfileId: String? = null,
)

class ConnectionPreferences(private val context: Context) {

    private val profileListAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, BotProfile::class.java)
        FreqtradeClientFactory.moshi.adapter<List<BotProfile>>(type)
    }

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val USERNAME = stringPreferencesKey("username")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val POLL_INTERVAL = intPreferencesKey("poll_interval_seconds")
        val MAX_RETRIES = intPreferencesKey("max_retries")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")
        val SAVED_PROFILES = stringPreferencesKey("saved_profiles_json")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    }

    val connectionFlow: Flow<SavedBotConnection> = context.freqtradeDataStore.data.map { prefs ->
        val profilesJson = prefs[Keys.SAVED_PROFILES]
        val parsedProfiles = if (!profilesJson.isNullOrBlank()) {
            runCatching { profileListAdapter.fromJson(profilesJson) }.getOrNull().orEmpty()
        } else {
            emptyList()
        }
        SavedBotConnection(
            serverUrl = prefs[Keys.SERVER_URL] ?: "http://10.0.2.2:8080",
            username = prefs[Keys.USERNAME] ?: "freqtrader",
            accessToken = prefs[Keys.ACCESS_TOKEN],
            refreshToken = prefs[Keys.REFRESH_TOKEN],
            pollIntervalSeconds = prefs[Keys.POLL_INTERVAL] ?: 10,
            maxRetries = (prefs[Keys.MAX_RETRIES] ?: 2).coerceIn(0, 3),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
            savedProfiles = parsedProfiles,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID],
        )
    }

    suspend fun saveSession(
        serverUrl: String,
        username: String,
        accessToken: String,
        refreshToken: String?,
        botName: String? = null,
    ): List<BotProfile> {
        var updatedList: List<BotProfile> = emptyList()
        context.freqtradeDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = serverUrl
            prefs[Keys.USERNAME] = username
            prefs[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken != null) {
                prefs[Keys.REFRESH_TOKEN] = refreshToken
            } else {
                prefs.remove(Keys.REFRESH_TOKEN)
            }

            val existing = prefs[Keys.SAVED_PROFILES]?.let {
                runCatching { profileListAdapter.fromJson(it) }.getOrNull()
            }.orEmpty().toMutableList()

            val normalizedUrl = serverUrl.trim().trimEnd('/')
            val profileId = "${normalizedUrl}|${username.trim()}"
            val newProfile = BotProfile(
                id = profileId,
                name = botName?.takeIf { it.isNotBlank() } ?: normalizedUrl.removePrefix("http://").removePrefix("https://"),
                serverUrl = serverUrl.trim(),
                username = username.trim(),
                accessToken = accessToken,
                refreshToken = refreshToken,
                isDemo = false,
            )
            val idx = existing.indexOfFirst { it.id == profileId }
            if (idx >= 0) existing[idx] = newProfile else existing.add(0, newProfile)
            updatedList = existing.toList()
            prefs[Keys.SAVED_PROFILES] = profileListAdapter.toJson(updatedList)
            prefs[Keys.ACTIVE_PROFILE_ID] = profileId
        }
        return updatedList
    }

    suspend fun removeProfile(profileId: String): List<BotProfile> {
        var updatedList: List<BotProfile> = emptyList()
        context.freqtradeDataStore.edit { prefs ->
            val existing = prefs[Keys.SAVED_PROFILES]?.let {
                runCatching { profileListAdapter.fromJson(it) }.getOrNull()
            }.orEmpty().filterNot { it.id == profileId }
            updatedList = existing
            prefs[Keys.SAVED_PROFILES] = profileListAdapter.toJson(updatedList)
            if (prefs[Keys.ACTIVE_PROFILE_ID] == profileId) {
                prefs.remove(Keys.ACTIVE_PROFILE_ID)
            }
        }
        return updatedList
    }

    suspend fun updateAccessToken(accessToken: String) {
        context.freqtradeDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
        }
    }

    suspend fun setPollInterval(seconds: Int) {
        context.freqtradeDataStore.edit { prefs ->
            prefs[Keys.POLL_INTERVAL] = seconds.coerceIn(5, 60)
        }
    }

    suspend fun setMaxRetries(retries: Int) {
        context.freqtradeDataStore.edit { prefs ->
            prefs[Keys.MAX_RETRIES] = retries.coerceIn(0, 3)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.freqtradeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setCompactCards(compact: Boolean) {
        context.freqtradeDataStore.edit { prefs ->
            prefs[Keys.COMPACT_CARDS] = compact
        }
    }

    suspend fun clearTokens() {
        context.freqtradeDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.ACTIVE_PROFILE_ID)
        }
    }
}
