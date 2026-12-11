package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.JarvisUserPreferences
import com.example.model.SpeechLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_privacy_prefs"
)

class JarvisPreferencesRepository(private val context: Context) {

    private object Keys {
        val BACKGROUND_WAKE_ENABLED = booleanPreferencesKey("background_wake_enabled")
        val VOICE_REPLY_ENABLED = booleanPreferencesKey("voice_reply_enabled")
        val SPEECH_LANGUAGE = stringPreferencesKey("speech_language")
        val INSTAGRAM_ACCESS_TOKEN = stringPreferencesKey("instagram_access_token")
        val USE_LIVE_INSTAGRAM_MODE = booleanPreferencesKey("use_live_instagram_mode")
    }

    val preferencesFlow: Flow<JarvisUserPreferences> = context.jarvisPrefsDataStore.data.map { prefs ->
        JarvisUserPreferences(
            backgroundWakeEnabled = prefs[Keys.BACKGROUND_WAKE_ENABLED] ?: true,
            voiceReplyEnabled = prefs[Keys.VOICE_REPLY_ENABLED] ?: true,
            speechLanguage = SpeechLanguage.fromCode(prefs[Keys.SPEECH_LANGUAGE]),
            instagramAccessToken = prefs[Keys.INSTAGRAM_ACCESS_TOKEN].orEmpty(),
            useLiveInstagramMode = prefs[Keys.USE_LIVE_INSTAGRAM_MODE] ?: false
        )
    }

    suspend fun setBackgroundWakeEnabled(enabled: Boolean) {
        context.jarvisPrefsDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_WAKE_ENABLED] = enabled
        }
    }

    suspend fun setVoiceReplyEnabled(enabled: Boolean) {
        context.jarvisPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_REPLY_ENABLED] = enabled
        }
    }

    suspend fun setSpeechLanguage(language: SpeechLanguage) {
        context.jarvisPrefsDataStore.edit { prefs ->
            prefs[Keys.SPEECH_LANGUAGE] = language.code
        }
    }

    suspend fun saveInstagramToken(token: String) {
        val clean = token.trim()
        context.jarvisPrefsDataStore.edit { prefs ->
            prefs[Keys.INSTAGRAM_ACCESS_TOKEN] = clean
            prefs[Keys.USE_LIVE_INSTAGRAM_MODE] = clean.isNotEmpty()
        }
    }

    suspend fun setUseLiveInstagramMode(enabled: Boolean) {
        context.jarvisPrefsDataStore.edit { prefs ->
            prefs[Keys.USE_LIVE_INSTAGRAM_MODE] = enabled
        }
    }

    suspend fun clearInstagramToken() {
        context.jarvisPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.INSTAGRAM_ACCESS_TOKEN)
            prefs[Keys.USE_LIVE_INSTAGRAM_MODE] = false
        }
    }
}
