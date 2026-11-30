package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.playerDataStore by preferencesDataStore(name = "uno_family_prefs")

data class PlayerProfile(
    val playerId: String,
    val name: String,
    val avatarId: Int,
    val soundEnabled: Boolean
)

class PlayerPrefsRepository(private val context: Context) {

    private object Keys {
        val PLAYER_ID = stringPreferencesKey("player_id")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val AVATAR_ID = intPreferencesKey("avatar_id")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }

    private val fallbackId = "p_${UUID.randomUUID().toString().take(8)}"

    val profileFlow: Flow<PlayerProfile> = context.playerDataStore.data.map { prefs ->
        PlayerProfile(
            playerId = prefs[Keys.PLAYER_ID] ?: fallbackId,
            name = prefs[Keys.PLAYER_NAME] ?: "Player",
            avatarId = prefs[Keys.AVATAR_ID] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        )
    }

    suspend fun ensurePlayerIdInitialized() {
        context.playerDataStore.edit { prefs ->
            if (prefs[Keys.PLAYER_ID] == null) {
                prefs[Keys.PLAYER_ID] = fallbackId
            }
            if (prefs[Keys.PLAYER_NAME] == null) {
                prefs[Keys.PLAYER_NAME] = "Player"
            }
        }
    }

    suspend fun updateProfile(name: String, avatarId: Int) {
        val clean = name.trim().take(16).ifBlank { "Player" }
        context.playerDataStore.edit { prefs ->
            prefs[Keys.PLAYER_NAME] = clean
            prefs[Keys.AVATAR_ID] = avatarId.coerceIn(0, 7)
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.playerDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }
}
